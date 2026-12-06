package com.tattoosalon.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import javax.sql.DataSource;

@SpringBootTest(
        properties = {
            "spring.datasource.hikari.maximum-pool-size=2",
            "spring.datasource.hikari.connection-timeout=500"
        })
@AutoConfigureMockMvc
class DatabaseResilienceTest {
    @Autowired private DataSource source;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;

    @Test
    void exhaustedPoolReturns503AndRecovers() throws Exception {
        try (Connection first = source.getConnection();
                Connection second = source.getConnection()) {
            mvc.perform(get("/api/health")).andExpect(status().isServiceUnavailable());
        }
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void rollbackDoesNotLeavePartialData() throws Exception {
        String name = "rollback_" + UUID.randomUUID();
        try (Connection connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement =
                    connection.prepareStatement("INSERT INTO service_categories(name) VALUES(?)")) {
                statement.setString(1, name);
                statement.executeUpdate();
            }
            connection.rollback();
        }
        assertEquals(
                0,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM service_categories WHERE name=?",
                        Integer.class,
                        name));
    }

    @Test
    void concurrentUpdateHitsLockTimeoutWithoutLosingData() throws Exception {
        String name = "lock_" + UUID.randomUUID();
        Long id =
                jdbc.queryForObject(
                        "INSERT INTO service_categories(name) VALUES(?) RETURNING id",
                        Long.class,
                        name);
        try (Connection first = source.getConnection();
                Connection second = source.getConnection()) {
            first.setAutoCommit(false);
            second.setAutoCommit(false);
            try (var update =
                    first.prepareStatement("UPDATE service_categories SET name=? WHERE id=?")) {
                update.setString(1, name + "_pending");
                update.setLong(2, id);
                update.executeUpdate();
            }
            second.createStatement().execute("SET LOCAL lock_timeout='200ms'");
            SQLException conflict =
                    assertThrows(
                            SQLException.class,
                            () -> {
                                try (var update =
                                        second.prepareStatement(
                                                "UPDATE service_categories SET name=? WHERE"
                                                        + " id=?")) {
                                    update.setString(1, name + "_other");
                                    update.setLong(2, id);
                                    update.executeUpdate();
                                }
                            });
            assertEquals("55P03", conflict.getSQLState());
            first.rollback();
            second.rollback();
        } finally {
            jdbc.update("DELETE FROM service_categories WHERE id=?", id);
        }
    }

    @Test
    void canceledSqlStatementLeavesConnectionUsable() throws Exception {
        try (Connection connection = source.getConnection();
                var statement = connection.createStatement()) {
            statement.execute("SET statement_timeout='100ms'");
            SQLException timeout =
                    assertThrows(
                            SQLException.class, () -> statement.execute("SELECT pg_sleep(0.5)"));
            assertEquals("57014", timeout.getSQLState());
            statement.execute("SET statement_timeout=0");
            try (var result = statement.executeQuery("SELECT 1")) {
                result.next();
                assertEquals(1, result.getInt(1));
            }
        }
    }

    @Test
    void terminatedOwnConnectionIsReplaced() throws Exception {
        String pendingName = "interrupted_" + UUID.randomUUID();
        try (Connection victim = source.getConnection();
                Connection control = source.getConnection()) {
            victim.setAutoCommit(false);
            try (var insert =
                    victim.prepareStatement("INSERT INTO service_categories(name) VALUES(?)")) {
                insert.setString(1, pendingName);
                insert.executeUpdate();
            }
            int pid;
            try (var result = victim.createStatement().executeQuery("SELECT pg_backend_pid()")) {
                result.next();
                pid = result.getInt(1);
            }
            control.createStatement().execute("SELECT pg_terminate_backend(" + pid + ")");
            assertThrows(
                    SQLException.class, () -> victim.createStatement().executeQuery("SELECT 1"));
        }
        assertEquals(1, jdbc.queryForObject("SELECT 1", Integer.class));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM service_categories WHERE name=?",
                        Integer.class,
                        pendingName));
    }
}
