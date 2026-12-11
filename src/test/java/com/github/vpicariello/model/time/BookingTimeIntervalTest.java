package com.github.vpicariello.model.time;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class BookingTimeIntervalTest {

    // 1. Intervalli validi su giorni feriali (lunedì..venerdì) e getter
    @Test
    void testValidIntervalAndGetters() {
        LocalDate monday = LocalDate.of(2026, 12, 7);    // lunedì
        LocalDate friday = LocalDate.of(2026, 12, 11);   // venerdì

        BookingTime start = new BookingTime(monday, BookingHour.fromTime(9, 0));
        BookingTime end = new BookingTime(monday, BookingHour.fromTime(11, 0));

        BookingTimeInterval interval = new BookingTimeInterval(start, end);
        assertEquals(start, interval.getStart());
        assertEquals(end, interval.getEnd());

        // Verifica anche venerdì (estremo feriale FI3.9)
        BookingTime friStart = new BookingTime(friday, BookingHour.fromTime(8, 0));
        BookingTime friEnd = new BookingTime(friday, BookingHour.fromTime(20, 0));
        assertDoesNotThrow(() -> new BookingTimeInterval(friStart, friEnd));
    }

    // 2. Costruttore con casi di errore (null, FI3.8, giorni diversi, weekend FI3.9)
    @Test
    void testInvalidConstructorArguments() {
        LocalDate thursday = LocalDate.of(2026, 12, 10); // giovedì
        LocalDate friday = LocalDate.of(2026, 12, 11);   // venerdì
        LocalDate saturday = LocalDate.of(2026, 12, 12); // sabato
        LocalDate sunday = LocalDate.of(2026, 12, 13);   // domenica

        BookingTime t9 = new BookingTime(thursday, BookingHour.fromTime(9, 0));
        BookingTime t11 = new BookingTime(thursday, BookingHour.fromTime(11, 0));

        // Null
        assertThrows(NullPointerException.class, () -> new BookingTimeInterval(null, t11));
        assertThrows(NullPointerException.class, () -> new BookingTimeInterval(t9, null));

        // FI3.8: start == end o start > end
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t9, t9));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t11, t9));

        // Date diverse
        BookingTime fri10 = new BookingTime(friday, BookingHour.fromTime(10, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t9, fri10));

        // FI3.9: sabato e domenica vietati
        BookingTime sat9 = new BookingTime(saturday, BookingHour.fromTime(9, 0));
        BookingTime sat11 = new BookingTime(saturday, BookingHour.fromTime(11, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(sat9, sat11));

        BookingTime sun9 = new BookingTime(sunday, BookingHour.fromTime(9, 0));
        BookingTime sun11 = new BookingTime(sunday, BookingHour.fromTime(11, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(sun9, sun11));
    }

    // 3. Sovrapposizioni (parziale, contenuta, identica, adiacente, disgiunta, giorni diversi, null)
    @Test
    void testOverlaps() {
        LocalDate thursday = LocalDate.of(2026, 12, 10);
        LocalDate friday = LocalDate.of(2026, 12, 11);

        BookingTimeInterval i8to10 = interval(thursday, 8, 0, 10, 0);
        BookingTimeInterval i9to11 = interval(thursday, 9, 0, 11, 0);
        BookingTimeInterval i10to12 = interval(thursday, 10, 0, 12, 0);
        BookingTimeInterval i8to12 = interval(thursday, 8, 0, 12, 0);
        BookingTimeInterval i14to16 = interval(thursday, 14, 0, 16, 0);
        BookingTimeInterval fri8to10 = interval(friday, 8, 0, 10, 0);

        // Sovrapposizione parziale (simmetrica)
        assertTrue(i8to10.overlaps(i9to11));
        assertTrue(i9to11.overlaps(i8to10));

        // Contenimento (uno dentro l'altro)
        assertTrue(i8to12.overlaps(i9to11));
        assertTrue(i9to11.overlaps(i8to12));

        // Identici
        assertTrue(i8to10.overlaps(interval(thursday, 8, 0, 10, 0)));

        // Adiacenti (8:00-10:00 e 10:00-12:00): NON si sovrappongono!
        assertFalse(i8to10.overlaps(i10to12));
        assertFalse(i10to12.overlaps(i8to10));

        // Disgiunti nello stesso giorno
        assertFalse(i8to10.overlaps(i14to16));

        // Stessa fascia ma giorno diverso
        assertFalse(i8to10.overlaps(fri8to10));

        // Null
        assertThrows(IllegalArgumentException.class, () -> i8to10.overlaps(null));
    }

    // 4. equals, hashCode e toString
    @Test
    void testEqualsHashCodeToString() {
        LocalDate thursday = LocalDate.of(2026, 12, 10);

        BookingTimeInterval a = interval(thursday, 9, 0, 11, 0);
        BookingTimeInterval b = interval(thursday, 9, 0, 11, 0);
        BookingTimeInterval c = interval(thursday, 9, 0, 12, 0);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertEquals("2026-12-10 9:00-11:00", a.toString());
    }

    private BookingTimeInterval interval(LocalDate date, int h1, int m1, int h2, int m2) {
        return new BookingTimeInterval(
                new BookingTime(date, BookingHour.fromTime(h1, m1)),
                new BookingTime(date, BookingHour.fromTime(h2, m2))
        );
    }
}