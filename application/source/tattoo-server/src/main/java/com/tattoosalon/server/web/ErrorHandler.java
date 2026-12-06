package com.tattoosalon.server.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class ErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> known(ResponseStatusException ex) {
        return reply(ex.getStatusCode().value(), ex.getReason());
    }

    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Map<String, Object>> invalid(Exception ex) {
        return reply(400, "Проверьте обязательные поля, формат и допустимые значения");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException ex) {
        String state =
                ex.getMostSpecificCause() instanceof java.sql.SQLException sql
                        ? sql.getSQLState()
                        : "";
        LOG.warn("Database operation rejected, SQLSTATE={}", state);
        return reply(
                409,
                "23P01".equals(state)
                        ? "Выбранное время уже занято. Обновите расписание"
                        : "Данные уже существуют, нарушают ограничения или связаны с другими"
                                + " записями");
    }

    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<Map<String, Object>> unavailable(DataAccessResourceFailureException ex) {
        LOG.warn("Database connection unavailable");
        return reply(503, "База данных временно недоступна. Повторите после восстановления связи");
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> data(DataAccessException ex) {
        String id = UUID.randomUUID().toString();
        LOG.error("Database failure {}", id, ex);
        return reply(500, "Ошибка данных. Номер для журнала: " + id);
    }

    private ResponseEntity<Map<String, Object>> reply(int code, String message) {
        return ResponseEntity.status(code)
                .body(
                        Map.of(
                                "message",
                                message == null ? "Ошибка запроса" : message,
                                "status",
                                code));
    }
}
