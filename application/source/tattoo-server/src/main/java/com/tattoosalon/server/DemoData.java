package com.tattoosalon.server;

import com.tattoosalon.server.db.DatabaseManager;
import com.tattoosalon.server.security.AuthService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;

/** Synthetic initial data; never runs on an already populated instance. */
@Component
@Order(2)
public class DemoData implements ApplicationRunner {
    private final DatabaseManager db;
    private final AuthService auth;
    private final TransactionTemplate tx;
    private final Path home;

    public DemoData(
            DatabaseManager db,
            AuthService auth,
            TransactionTemplate tx,
            @Value("${salon.data-dir}") String home) {
        this.db = db;
        this.auth = auth;
        this.tx = tx;
        this.home = Path.of(home);
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!"true".equalsIgnoreCase(System.getenv("SALON_LOAD_DEMO"))
                || db.id("SELECT COUNT(*) FROM users") != 1
                || db.id("SELECT COUNT(*) FROM masters") != 0) return;
        StringBuilder accounts =
                new StringBuilder(
                        "Демонстрационные учётные записи учебного проекта. Пароли созданы для"
                                + " вашего экземпляра.\n\n");
        tx.executeWithoutResult(
                status -> {
                    long[] masters = new long[2];
                    for (int i = 1; i <= 2; i++) {
                        String username = "demo_master_" + i;
                        String password = password();
                        long user =
                                db.id(
                                        "INSERT INTO users(username,password_hash,role)"
                                                + " VALUES(?,?,'MASTER') RETURNING id",
                                        username,
                                        auth.encode(password));
                        masters[i - 1] =
                                db.id(
                                        "INSERT INTO"
                                            + " masters(user_id,salon_id,full_name,specialization,experience,phone)"
                                            + " VALUES(?,?,?,?,?,?) RETURNING id",
                                        user,
                                        i,
                                        i == 1
                                                ? "Учебный мастер — Энгельс"
                                                : "Учебный мастер — Саратов",
                                        i == 1 ? "Графика и минимализм" : "Контур и орнамент",
                                        i + 2,
                                        "+7000000100" + i);
                        accounts.append(username).append(" : ").append(password).append('\n');
                    }
                    for (int i = 1; i <= 2; i++) {
                        String username = "demo_client_" + i;
                        String password = password();
                        long user =
                                db.id(
                                        "INSERT INTO users(username,password_hash,role)"
                                                + " VALUES(?,?,'CLIENT') RETURNING id",
                                        username,
                                        auth.encode(password));
                        db.update(
                                "INSERT INTO clients(user_id,full_name,phone,email)"
                                        + " VALUES(?,?,?,'')",
                                user,
                                "Демонстрационный клиент " + i,
                                "+7000000200" + i);
                        accounts.append(username).append(" : ").append(password).append('\n');
                        LocalDate day = LocalDate.now(ZoneId.of("Europe/Saratov")).plusDays(i + 1);
                        db.id(
                                "SELECT book_appointment(?,?,?,?)",
                                user,
                                masters[i - 1],
                                1,
                                java.sql.Timestamp.valueOf(day.atTime(12, 0)));
                    }
                });
        Files.createDirectories(home);
        Files.writeString(
                home.resolve("DEMO_ACCOUNTS.txt"), accounts.toString(), StandardCharsets.UTF_8);
    }

    private String password() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
