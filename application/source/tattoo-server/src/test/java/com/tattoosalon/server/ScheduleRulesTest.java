package com.tattoosalon.server;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tattoosalon.server.service.ScheduleRules;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

class ScheduleRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    private LocalDateTime time(String value) {
        return LocalDateTime.parse("2026-12-02T" + value);
    }

    @Test
    void adjacentIntervalsAreNotAnOverlap() {
        assertFalse(
                ScheduleRules.overlaps(time("10:00"), time("11:00"), time("11:00"), time("12:00")));
    }

    @Test
    void overlapIncludesTheWholeServiceDuration() {
        assertTrue(
                ScheduleRules.overlaps(time("10:00"), time("12:00"), time("11:30"), time("12:30")));
    }

    @Test
    void containedIntervalIsAnOverlap() {
        assertTrue(
                ScheduleRules.overlaps(time("11:00"), time("11:30"), time("10:00"), time("12:00")));
    }

    @Test
    void closingBoundaryIsAllowed() {
        assertDoesNotThrow(() -> ScheduleRules.validate(time("19:00"), 60, TODAY));
    }

    @ParameterizedTest
    @CsvSource({"09:30,60", "19:30,60", "10:15,60", "10:00,45", "10:00,0", "10:00,510"})
    void rejectsInvalidSlots(String start, int duration) {
        assertThrows(
                ResponseStatusException.class,
                () -> ScheduleRules.validate(time(start), duration, TODAY));
    }

    @Test
    void todayCannotBeBooked() {
        assertThrows(
                ResponseStatusException.class,
                () -> ScheduleRules.validate(TODAY.atTime(10, 0), 60, TODAY));
    }

    @Test
    void secondsMustNotBeHiddenInTheInterval() {
        assertThrows(
                ResponseStatusException.class,
                () -> ScheduleRules.validate(time("10:00:15"), 60, TODAY));
    }
}
