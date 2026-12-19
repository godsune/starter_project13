package ru.edu.pr10;

import java.time.LocalDateTime;
import java.util.Optional;

public class BookingService {
    private final BookingRepository repo;
    private final BookingRules rules;

    public BookingService(BookingRepository r) {
        this(r, BookingRules.DEFAULT);
    }

    public BookingService(BookingRepository r, BookingRules rules) {
        this.repo = r;
        this.rules = rules;
    }

    public Booking book(String id, String room, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (id == null || id.isBlank() || room == null || room.isBlank()) {
            throw new IllegalArgumentException("id и комната должны быть заданы");
        }
        rules.requireOrdered(start, end);
        rules.requireAllowedDuration(start, end);
        rules.requireNotInPast(start, now);
        findConflict(room, start, end).ifPresent(c -> {
            throw new BookingConflictException(c.id());
        });
        Booking b = new Booking(id, room, start, end);
        repo.save(b);
        return b;
    }

    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        rules.requireOrdered(start, end);
        return findConflict(room, start, end).isEmpty();
    }

    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return rules.conflicts(b, start, end);
    }

    private Optional<Booking> findConflict(String room, LocalDateTime start, LocalDateTime end) {
        return repo.findByRoom(room).stream().filter(b -> overlaps(b, start, end)).findFirst();
    }
}
