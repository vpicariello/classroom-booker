package com.github.vpicariello.model.time;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class BookingTimeIntervalTest {

    // Valid intervals on weekdays
    @Test
    void testValidIntervalAndGetters() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        LocalDate friday = LocalDate.of(2026, 12, 11);

        BookingTime start = new BookingTime(monday, BookingHour.fromTime(9, 0));
        BookingTime end = new BookingTime(monday, BookingHour.fromTime(11, 0));

        BookingTimeInterval interval = new BookingTimeInterval(start, end);
        assertEquals(start, interval.getStart());
        assertEquals(end, interval.getEnd());

        // Friday is also a valid weekday
        BookingTime friStart = new BookingTime(friday, BookingHour.fromTime(8, 0));
        BookingTime friEnd = new BookingTime(friday, BookingHour.fromTime(20, 0));
        assertDoesNotThrow(() -> new BookingTimeInterval(friStart, friEnd));
    }

    // Invalid constructor arguments
    @Test
    void testInvalidConstructorArguments() {
        LocalDate thursday = LocalDate.of(2026, 12, 10);
        LocalDate friday = LocalDate.of(2026, 12, 11);
        LocalDate saturday = LocalDate.of(2026, 12, 12);
        LocalDate sunday = LocalDate.of(2026, 12, 13);

        BookingTime t9 = new BookingTime(thursday, BookingHour.fromTime(9, 0));
        BookingTime t11 = new BookingTime(thursday, BookingHour.fromTime(11, 0));

        // Null
        assertThrows(NullPointerException.class, () -> new BookingTimeInterval(null, t11));
        assertThrows(NullPointerException.class, () -> new BookingTimeInterval(t9, null));

        // start == end or start > end
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t9, t9));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t11, t9));

        // Different dates
        BookingTime fri10 = new BookingTime(friday, BookingHour.fromTime(10, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(t9, fri10));

        // Weekends are not allowed
        BookingTime sat9 = new BookingTime(saturday, BookingHour.fromTime(9, 0));
        BookingTime sat11 = new BookingTime(saturday, BookingHour.fromTime(11, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(sat9, sat11));

        BookingTime sun9 = new BookingTime(sunday, BookingHour.fromTime(9, 0));
        BookingTime sun11 = new BookingTime(sunday, BookingHour.fromTime(11, 0));
        assertThrows(IllegalArgumentException.class, () -> new BookingTimeInterval(sun9, sun11));
    }

    // Interval overlap cases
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

        // Partial overlap
        assertTrue(i8to10.overlaps(i9to11));
        assertTrue(i9to11.overlaps(i8to10));

        // Contained interval
        assertTrue(i8to12.overlaps(i9to11));
        assertTrue(i9to11.overlaps(i8to12));

        // Identical intervals
        assertTrue(i8to10.overlaps(interval(thursday, 8, 0, 10, 0)));

        // Adjacent intervals do not overlap
        assertFalse(i8to10.overlaps(i10to12));
        assertFalse(i10to12.overlaps(i8to10));

        // Disjoint intervals on the same day
        assertFalse(i8to10.overlaps(i14to16));

        // Same hours on different days
        assertFalse(i8to10.overlaps(fri8to10));

        // Null
        assertThrows(IllegalArgumentException.class, () -> i8to10.overlaps(null));
    }

    // equals, hashCode and toString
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