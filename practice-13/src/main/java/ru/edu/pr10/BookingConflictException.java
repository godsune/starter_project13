package ru.edu.pr10;

public class BookingConflictException extends RuntimeException {
    private final String conflictingId;

    public BookingConflictException(String conflictingId) {
        super("Конфликт с бронированием " + conflictingId);
        this.conflictingId = conflictingId;
    }

    public String getConflictingId() {
        return conflictingId;
    }
}
