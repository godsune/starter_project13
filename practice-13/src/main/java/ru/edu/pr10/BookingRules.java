package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;

public class BookingRules {
    public static final Duration MIN_DURATION = Duration.ofMinutes(15);
    public static final Duration MAX_DURATION = Duration.ofMinutes(40);
    public static final Duration BUFFER = Duration.ZERO;

    public static final BookingRules DEFAULT = new BookingRules(MIN_DURATION, MAX_DURATION, BUFFER);

    private final Duration min;
    private final Duration max;
    private final Duration buffer;

    public BookingRules(Duration min, Duration max, Duration buffer) {
        this.min = min;
        this.max = max;
        this.buffer = buffer;
    }

    public Duration buffer() {
        return buffer;
    }

    public void requireOrdered(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Время начала и окончания должно быть задано");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Окончание должно быть строго позже начала");
        }
    }

    public void requireAllowedDuration(LocalDateTime start, LocalDateTime end) {
        Duration d = Duration.between(start, end);
        if (d.compareTo(min) < 0 || d.compareTo(max) > 0) {
            throw new IllegalArgumentException("Длительность должна быть от " + min.toMinutes()
                    + " до " + max.toMinutes() + " минут, получено " + d.toMinutes());
        }
    }

    public void requireNotInPast(LocalDateTime start, LocalDateTime now) {
        if (now == null) {
            throw new IllegalArgumentException("Текущее время (now) должно быть задано");
        }
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("Нельзя бронировать время в прошлом");
        }
    }

    public boolean conflicts(Booking existing, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(existing.end().plus(buffer))
                && existing.start().minus(buffer).isBefore(end);
    }
}
