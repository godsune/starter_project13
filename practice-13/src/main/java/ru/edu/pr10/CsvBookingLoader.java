package ru.edu.pr10;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class CsvBookingLoader {
    private final BookingService service;

    public CsvBookingLoader(BookingService service) {
        this.service = service;
    }

    public List<String> load(Path file, LocalDateTime now) throws IOException {
        List<String> lines = Files.readAllLines(file);
        List<String> report = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String prefix = "line " + (i + 1) + ": ";
            try {
                report.add(prefix + "OK " + bookLine(line, "B" + i, now));
            } catch (BookingConflictException e) {
                report.add(prefix + "CONFLICT with " + e.getConflictingId());
            } catch (IllegalArgumentException | DateTimeParseException e) {
                report.add(prefix + "ERROR " + e.getMessage());
            }
        }
        return report;
    }

    private Booking bookLine(String line, String id, LocalDateTime now) {
        String[] p = line.split(";", -1);
        if (p.length != 3 || p[0].isBlank() || p[1].isBlank() || p[2].isBlank()) {
            throw new IllegalArgumentException("ожидается формат room;start;end");
        }
        return service.book(id, p[0].trim(), LocalDateTime.parse(p[1].trim()),
                LocalDateTime.parse(p[2].trim()), now);
    }
}
