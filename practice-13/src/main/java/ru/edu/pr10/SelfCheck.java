package ru.edu.pr10;

import java.time.LocalDateTime;
import java.util.function.Supplier;

public class SelfCheck {
    private static int failed = 0;

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 9, 1, 8, 0);
    private static final LocalDateTime T10 = LocalDateTime.of(2026, 9, 1, 10, 0);

    public static void main(String[] args) {
        boolean ok = false;
        try {
            run();
            ok = failed == 0;
        } catch (Exception e) {
            System.out.println("FAIL exception " + e.getMessage());
        }
        System.out.println(ok ? "PASS" : "FAIL  complete TODO methods");
        if (!ok) {
            System.exit(1);
        }
    }

    private static void run() {
        check("типовое бронирование 30 мин", () -> newService().book("1", "R1", T10, T10.plusMinutes(30), NOW) != null);

        check("нижняя граница: 15 мин допустимо", () -> newService().book("1", "R1", T10, T10.plusMinutes(15), NOW) != null);
        check("нижняя граница: 14 мин отклонено", () -> rejects(() -> newService().book("1", "R1", T10, T10.plusMinutes(14), NOW)));

        check("верхняя граница: 40 мин допустимо", () -> newService().book("1", "R1", T10, T10.plusMinutes(40), NOW) != null);
        check("верхняя граница: 41 мин отклонено", () -> rejects(() -> newService().book("1", "R1", T10, T10.plusMinutes(41), NOW)));

        check("null в start/end", () -> rejects(() -> newService().book("1", "R1", null, T10, NOW)));
        check("null в now", () -> rejects(() -> newService().book("1", "R1", T10, T10.plusMinutes(30), null)));
        check("пустая комната", () -> rejects(() -> newService().book("1", " ", T10, T10.plusMinutes(30), NOW)));
        check("end == start", () -> rejects(() -> newService().book("1", "R1", T10, T10, NOW)));
        check("end раньше start", () -> rejects(() -> newService().book("1", "R1", T10, T10.minusMinutes(30), NOW)));

        check("начало ровно в now допустимо", () -> newService().book("1", "R1", NOW, NOW.plusMinutes(30), NOW) != null);
        check("начало в прошлом отклонено", () -> rejects(() -> newService().book("1", "R1", NOW.minusMinutes(1), NOW.plusMinutes(29), NOW)));

        check("пересечение даёт конфликт с id", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            try {
                s.book("B", "R1", T10.plusMinutes(15), T10.plusMinutes(45), NOW);
                return false;
            } catch (BookingConflictException e) {
                return e.getConflictingId().equals("A");
            }
        });
        check("соприкосновение границ не конфликт (старое до нового)", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return s.book("B", "R1", T10.plusMinutes(30), T10.plusMinutes(60), NOW) != null;
        });
        check("соприкосновение границ не конфликт (новое до старого)", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return s.book("B", "R1", T10.minusMinutes(30), T10, NOW) != null;
        });
        check("новое внутри старого — конфликт", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(40), NOW);
            return !s.isAvailable("R1", T10.plusMinutes(10), T10.plusMinutes(25));
        });
        check("другая комната не конфликтует", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return s.book("B", "R2", T10, T10.plusMinutes(30), NOW) != null;
        });
        check("повтор того же интервала — конфликт", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return rejects(() -> s.book("B", "R1", T10, T10.plusMinutes(30), NOW));
        });

        check("isAvailable не сохраняет бронирование", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService s = new BookingService(repo);
            boolean free = s.isAvailable("R1", T10, T10.plusMinutes(30));
            return free && repo.findByRoom("R1").isEmpty() && s.isAvailable("R1", T10, T10.plusMinutes(30));
        });

        LocalDateTime late = LocalDateTime.of(2026, 9, 1, 23, 40);
        check("через полночь 23:40–00:10 допустимо", () -> newService().book("1", "R1", late, late.plusMinutes(30), NOW) != null);
        check("через полночь: 00:00–00:30 следующих суток конфликтует", () -> {
            BookingService s = newService();
            s.book("A", "R1", late, late.plusMinutes(30), NOW);
            return !s.isAvailable("R1", late.plusMinutes(20), late.plusMinutes(50));
        });
        check("те же часы в другой день не конфликтуют", () -> {
            BookingService s = newService();
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return s.isAvailable("R1", T10.plusDays(1), T10.plusDays(1).plusMinutes(30));
        });

        check("буфер 10 мин: вплотную — конфликт, через 10 мин — нет", () -> {
            BookingRules r = new BookingRules(BookingRules.MIN_DURATION, BookingRules.MAX_DURATION,
                    java.time.Duration.ofMinutes(10));
            BookingService s = new BookingService(new BookingRepository(), r);
            s.book("A", "R1", T10, T10.plusMinutes(30), NOW);
            return !s.isAvailable("R1", T10.plusMinutes(30), T10.plusMinutes(60))
                    && s.isAvailable("R1", T10.plusMinutes(40), T10.plusMinutes(70));
        });
    }

    private static BookingService newService() {
        return new BookingService(new BookingRepository());
    }

    private static boolean rejects(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException | BookingConflictException e) {
            return true;
        }
    }

    private static void check(String name, Supplier<Boolean> test) {
        boolean res;
        try {
            res = test.get();
        } catch (RuntimeException e) {
            res = false;
        }
        System.out.println((res ? "ok   " : "FAIL ") + name);
        if (!res) {
            failed++;
        }
    }
}
