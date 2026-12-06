package com.tattoosalon.server.security;

import com.tattoosalon.server.db.DatabaseManager;
import com.tattoosalon.server.model.Requests;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {
    private final DatabaseManager db;
    private final TransactionTemplate tx;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(12);
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash = passwords.encode("unavailable-account-dummy");

    public AuthService(DatabaseManager db, TransactionTemplate tx) {
        this.db = db;
        this.tx = tx;
    }

    public String encode(String raw) {
        if (raw.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Пароль должен занимать не более 72 байт UTF-8");
        return passwords.encode(raw);
    }

    public Map<String, Object> register(Requests.Register input) {
        String username = input.username().trim().toLowerCase(Locale.ROOT);
        return tx.execute(
                s -> {
                    long id =
                            db.id(
                                    "INSERT INTO users(username,password_hash,role)"
                                            + " VALUES(?,?,'CLIENT') RETURNING id",
                                    username,
                                    encode(input.password()));
                    db.update(
                            "INSERT INTO clients(user_id,full_name,phone,email) VALUES(?,?,?,?)",
                            id,
                            input.fullName().trim(),
                            input.phone().trim(),
                            input.email());
                    return Map.of(
                            "id", id, "username", username, "message", "Учётная запись создана");
                });
    }

    public Map<String, Object> login(Requests.Login input) {
        // Return an error marker from the transaction so failed-attempt counters are committed.
        Map<String, Object> outcome =
                tx.execute(
                        s -> {
                            Map<String, Object> user =
                                    db.one(
                                            "SELECT *, locked_until>CURRENT_TIMESTAMP AS locked"
                                                    + " FROM users WHERE username=? FOR UPDATE",
                                            input.username().trim().toLowerCase(Locale.ROOT));
                            if (user == null) {
                                passwords.matches(
                                        input.password().getBytes(StandardCharsets.UTF_8).length
                                                        > 72
                                                ? "invalid-password"
                                                : input.password(),
                                        dummyHash);
                                return Map.of("failure", 401);
                            }
                            long id = ((Number) user.get("id")).longValue();
                            if (Boolean.FALSE.equals(user.get("enabled")))
                                return Map.of("failure", 401);
                            if (Boolean.TRUE.equals(user.get("locked")))
                                return Map.of("failure", 429);
                            if (input.password().getBytes(StandardCharsets.UTF_8).length > 72
                                    || !passwords.matches(
                                            input.password(), (String) user.get("passwordHash"))) {
                                int attempts =
                                        user.get("lockedUntil") != null
                                                ? 1
                                                : ((Number) user.get("failedAttempts")).intValue()
                                                        + 1;
                                db.update(
                                        "UPDATE users SET failed_attempts=?,locked_until=CASE WHEN"
                                            + " ?>=5 THEN CURRENT_TIMESTAMP+INTERVAL '5 minutes'"
                                            + " ELSE NULL END WHERE id=?",
                                        attempts,
                                        attempts,
                                        id);
                                db.update(
                                        "INSERT INTO security_events(user_id,event_type)"
                                                + " VALUES(?,?)",
                                        id,
                                        attempts >= 5 ? "ACCOUNT_LOCKED" : "LOGIN_FAILED");
                                if (attempts >= 5)
                                    db.update("DELETE FROM login_sessions WHERE user_id=?", id);
                                return Map.of("failure", attempts >= 5 ? 429 : 401);
                            }
                            db.update(
                                    "UPDATE users SET failed_attempts=0,locked_until=NULL WHERE"
                                            + " id=?",
                                    id);
                            db.update(
                                    "DELETE FROM login_sessions WHERE"
                                            + " expires_at<CURRENT_TIMESTAMP");
                            byte[] tokenBytes = new byte[32];
                            random.nextBytes(tokenBytes);
                            String token =
                                    Base64.getUrlEncoder()
                                            .withoutPadding()
                                            .encodeToString(tokenBytes);
                            db.update(
                                    "INSERT INTO login_sessions(token_hash,user_id,expires_at)"
                                            + " VALUES(?,?,CURRENT_TIMESTAMP+INTERVAL '12 hours')",
                                    hash(token),
                                    id);
                            db.update(
                                    "INSERT INTO security_events(user_id,event_type)"
                                            + " VALUES(?,'LOGIN_SUCCESS')",
                                    id);
                            return Map.of("token", token, "user", view(id));
                        });
        if (outcome.containsKey("failure")) {
            int code = (Integer) outcome.get("failure");
            throw new ResponseStatusException(
                    HttpStatus.valueOf(code),
                    code == 429
                            ? "Вход временно заблокирован на 5 минут"
                            : "Неверный логин или пароль");
        }
        return outcome;
    }

    public Map<String, Object> view(long id) {
        return db.one(
                "SELECT u.id,u.username,u.role,c.id AS client_id,m.id AS"
                    + " master_id,COALESCE(c.full_name,m.full_name,u.username) AS full_name FROM"
                    + " users u LEFT JOIN clients c ON c.user_id=u.id LEFT JOIN masters m ON"
                    + " m.user_id=u.id WHERE u.id=?",
                id);
    }

    public SessionUser authenticate(String token) {
        Map<String, Object> r =
                db.one(
                        "SELECT u.id,u.username,u.role,c.id AS client_id,m.id AS master_id FROM"
                            + " login_sessions s JOIN users u ON u.id=s.user_id LEFT JOIN clients c"
                            + " ON c.user_id=u.id LEFT JOIN masters m ON m.user_id=u.id WHERE"
                            + " s.token_hash=? AND s.expires_at>CURRENT_TIMESTAMP AND u.enabled",
                        hash(token));
        if (r == null) return null;
        return new SessionUser(
                ((Number) r.get("id")).longValue(),
                (String) r.get("username"),
                (String) r.get("role"),
                number(r.get("clientId")),
                number(r.get("masterId")));
    }

    private Long number(Object n) {
        return n == null ? null : ((Number) n).longValue();
    }

    public void logout(String token) {
        db.update("DELETE FROM login_sessions WHERE token_hash=?", hash(token));
    }

    public static String hash(String token) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
