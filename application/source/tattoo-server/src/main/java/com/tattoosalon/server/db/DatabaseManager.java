package com.tattoosalon.server.db;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** PostgreSQL adapter. Query parameters are always bound by JdbcTemplate. */
@Repository
public class DatabaseManager {
    private final JdbcTemplate jdbc;

    public DatabaseManager(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list(String sql, Object... params) {
        // Only reads can be repeated automatically; writes are never retried blindly.
        try {
            return jdbc.query(sql, DatabaseManager::row, params);
        } catch (DataAccessResourceFailureException first) {
            return jdbc.query(sql, DatabaseManager::row, params);
        }
    }

    public Map<String, Object> one(String sql, Object... params) {
        List<Map<String, Object>> rows = list(sql, params);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    public long id(String sql, Object... params) {
        return jdbc.queryForObject(sql, Long.class, params);
    }

    public int update(String sql, Object... params) {
        return jdbc.update(sql, params);
    }

    public byte[] bytes(String sql, Object... params) {
        return jdbc.queryForObject(sql, byte[].class, params);
    }

    public static Map<String, Object> row(ResultSet rs, int index) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
            String raw = rs.getMetaData().getColumnLabel(i);
            StringBuilder key = new StringBuilder();
            boolean upper = false;
            for (char ch : raw.toCharArray()) {
                if (ch == '_') upper = true;
                else {
                    key.append(upper ? Character.toUpperCase(ch) : ch);
                    upper = false;
                }
            }
            Object value = rs.getObject(i);
            if (value instanceof Timestamp time) value = time.toLocalDateTime().toString();
            if (value instanceof Date date) value = date.toLocalDate().toString();
            row.put(key.toString(), value);
        }
        return row;
    }
}
