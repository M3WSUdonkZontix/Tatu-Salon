package com.tattoosalon.server.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Pure rules are called directly from the booking service, without another HTTP request. */
public final class ScheduleRules {
    private ScheduleRules() {}

    public static boolean overlaps(
            LocalDateTime start,
            LocalDateTime end,
            LocalDateTime otherStart,
            LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && end.isAfter(otherStart);
    }

    public static void validate(LocalDateTime start, int minutes, LocalDate today) {
        LocalDateTime end = start.plusMinutes(minutes);
        if (!start.toLocalDate().isAfter(today)
                || start.toLocalTime().isBefore(LocalTime.of(10, 0))
                || end.toLocalTime().isAfter(LocalTime.of(20, 0))
                || !start.toLocalDate().equals(end.toLocalDate())
                || start.getMinute() % 30 != 0
                || start.getSecond() != 0
                || start.getNano() != 0
                || minutes < 30
                || minutes > 480
                || minutes % 30 != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Выберите будущую дату и интервал по 30 минут с 10:00 до 20:00");
        }
    }
}
