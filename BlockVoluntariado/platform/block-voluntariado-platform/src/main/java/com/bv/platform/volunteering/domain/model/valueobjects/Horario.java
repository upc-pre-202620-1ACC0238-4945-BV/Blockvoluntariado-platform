package com.bv.platform.volunteering.domain.model.valueobjects;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

public record Horario(
        LocalDate startDate,
        LocalDate endDate,
        String startTime,
        String endTime
) {
    public Horario {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
    }

    public static Horario of(LocalDate startDate, LocalDate endDate, String startTime, String endTime) {
        return new Horario(startDate, endDate, startTime, endTime);
    }

    /**
     * Calcula la duración total estimada en horas multiplicando las horas diarias (endTime - startTime)
     * por los días entre startDate y endDate (inclusive), con un mínimo de 1 hora.
     */
    public int calculateDurationHours() {
        LocalTime start = parseFlexibleTime(startTime);
        LocalTime end = parseFlexibleTime(endTime);
        if (start == null || end == null || !end.isAfter(start)) {
            return 4;
        }
        long dailyMinutes = Duration.between(start, end).toMinutes();
        if (dailyMinutes <= 0) {
            return 4;
        }
        long days = 1;
        if (startDate != null && endDate != null && !endDate.isBefore(startDate)) {
            days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        }
        return Math.max(1, (int) Math.round((dailyMinutes * days) / 60.0));
    }

    private static LocalTime parseFlexibleTime(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String trimmed = raw.trim();
        if (trimmed.length() == 4 && trimmed.charAt(1) == ':') {
            trimmed = "0" + trimmed;
        }
        try {
            return LocalTime.parse(trimmed);
        } catch (Exception ignored) {
            if (trimmed.length() >= 5) {
                try {
                    return LocalTime.parse(trimmed.substring(0, 5));
                } catch (Exception ignoredAgain) {
                    return null;
                }
            }
            return null;
        }
    }
}
