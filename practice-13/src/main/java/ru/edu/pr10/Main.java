package ru.edu.pr10;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) throws IOException {
        Path file = Path.of(args.length > 0 ? args[0] : "data/sample.csv");
        LocalDateTime now = args.length > 1 ? LocalDateTime.parse(args[1]) : LocalDateTime.now();
        BookingService service = new BookingService(new BookingRepository());
        new CsvBookingLoader(service).load(file, now).forEach(System.out::println);
    }
}
