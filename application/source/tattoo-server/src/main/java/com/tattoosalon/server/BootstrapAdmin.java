package com.tattoosalon.server;

import com.tattoosalon.server.db.DatabaseManager;
import com.tattoosalon.server.security.AuthService;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@Order(1)
public class BootstrapAdmin implements ApplicationRunner {
    private final DatabaseManager db;
    private final AuthService auth;

    public BootstrapAdmin(DatabaseManager db, AuthService auth) {
        this.db = db;
        this.auth = auth;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (db.id("SELECT COUNT(*) FROM users") != 0) return;
        String username = System.getenv("SALON_BOOTSTRAP_USER");
        String password = System.getenv("SALON_BOOTSTRAP_PASSWORD");
        if (username == null
                || !username.matches("[a-zA-Z0-9_]{3,30}")
                || password == null
                || password.length() < 12)
            throw new IllegalStateException(
                    "An empty database requires SALON_BOOTSTRAP_USER and a password of at least 12"
                            + " characters");
        db.update(
                "INSERT INTO users(username,password_hash,role) VALUES(?,?,'ADMIN')",
                username.toLowerCase(Locale.ROOT),
                auth.encode(password));
    }
}
