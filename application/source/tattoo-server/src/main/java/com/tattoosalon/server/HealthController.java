package com.tattoosalon.server;

import com.tattoosalon.server.db.DatabaseManager;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class HealthController {
    private final DatabaseManager db;
    private volatile boolean ready;

    public HealthController(DatabaseManager db) {
        this.db = db;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void applicationReady() {
        ready = true;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        if (!ready) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Сервер завершает подготовку");
        }
        db.id("SELECT 1::bigint");
        return Map.of(
                "status",
                "UP",
                "databaseReady",
                true,
                "businessFeaturesReady",
                true,
                "version",
                "1.0.0");
    }
}
