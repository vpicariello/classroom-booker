package com.github.vpicariello.model.time;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class BookingTimeTest {

    // Constructor and getters
    @Test
    void testConstructorAndGetters() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        BookingHour hour = BookingHour.fromTime(9, 30);

        BookingTime bt = new BookingTime(date, hour);
        assertEquals(date, bt.getDate());
        assertSame(hour, bt.getHour());

        assertThrows(NullPointerException.class, () -> new BookingTime(null, hour));
        assertThrows(NullPointerException.class, () -> new BookingTime(date, null));
    }

    // Date takes priority over hour when comparing
    @Test
    void testCompareToIsBeforeIsAfter() {
        LocalDate dec10 = LocalDate.of(2026, 12, 10);
        LocalDate dec11 = LocalDate.of(2026, 12, 11);

        BookingTime dec10Morning = new BookingTime(dec10, BookingHour.fromTime(9, 0));
        BookingTime dec10Evening = new BookingTime(dec10, BookingHour.fromTime(18, 0));
        BookingTime dec11Morning = new BookingTime(dec11, BookingHour.fromTime(8, 0));

        // Same date, different hours
        assertTrue(dec10Morning.isBefore(dec10Evening));
        assertTrue(dec10Evening.isAfter(dec10Morning));

        // Different dates
        assertTrue(dec10Evening.isBefore(dec11Morning));
        assertTrue(dec11Morning.isAfter(dec10Evening));
        assertTrue(dec10Evening.compareTo(dec11Morning) < 0);

        // Equal times
        BookingTime same = new BookingTime(dec10, BookingHour.fromTime(9, 0));
        assertEquals(0, dec10Morning.compareTo(same));
        assertFalse(dec10Morning.isBefore(same));
        assertFalse(dec10Morning.isAfter(same));

        // Null
        assertThrows(IllegalArgumentException.class, () -> dec10Morning.compareTo(null));
        assertThrows(IllegalArgumentException.class, () -> dec10Morning.isBefore(null));
        assertThrows(IllegalArgumentException.class, () -> dec10Morning.isAfter(null));
    }

    // Both isBetween overloads
    @Test
    void testIsBetween() {
        LocalDate dec10 = LocalDate.of(2026, 12, 10);
        LocalDate dec11 = LocalDate.of(2026, 12, 11);

        BookingHour h800 = BookingHour.fromTime(8, 0);
        BookingHour h1000 = BookingHour.fromTime(10, 0);
        BookingHour h1200 = BookingHour.fromTime(12, 0);

        BookingTime tStart = new BookingTime(dec10, h800);
        BookingTime tMid = new BookingTime(dec10, h1000);
        BookingTime tEnd = new BookingTime(dec10, h1200);

        // isBetween(BookingTime, BookingTime)
        assertTrue(tStart.isBetween(tStart, tEnd));
        assertTrue(tMid.isBetween(tStart, tEnd));
        assertTrue(tEnd.isBetween(tStart, tEnd));
        assertFalse(tStart.isBetween(tMid, tEnd));
        assertThrows(IllegalArgumentException.class, () -> tMid.isBetween(null, tEnd));
        assertThrows(IllegalArgumentException.class, () -> tMid.isBetween(tStart, null));

        // isBetween(LocalDate, BookingHour, BookingHour)
        assertTrue(tMid.isBetween(dec10, h800, h1200));
        assertTrue(tStart.isBetween(dec10, h800, h1200));
        assertFalse(tStart.isBetween(dec10, h1000, h1200));
        assertFalse(tMid.isBetween(dec11, h800, h1200)); // different date

        assertThrows(IllegalArgumentException.class, () -> tMid.isBetween(null, h800, h1200));
        assertThrows(IllegalArgumentException.class, () -> tMid.isBetween(dec10, null, h1200));
        assertThrows(IllegalArgumentException.class, () -> tMid.isBetween(dec10, h800, null));
    }

    // equals, hashCode and toString
    @Test
    void testEqualsHashCodeToString() {
        LocalDate dec10 = LocalDate.of(2026, 12, 10);
        LocalDate dec11 = LocalDate.of(2026, 12, 11);

        BookingTime t1 = new BookingTime(dec10, BookingHour.fromTime(9, 30));
        BookingTime t2 = new BookingTime(dec10, BookingHour.fromTime(9, 30));
        BookingTime diffHour = new BookingTime(dec10, BookingHour.fromTime(10, 0));
        BookingTime diffDate = new BookingTime(dec11, BookingHour.fromTime(9, 30));

        assertEquals(t1, t2);
        assertEquals(t1.hashCode(), t2.hashCode());
        assertNotEquals(t1, diffHour);
        assertNotEquals(t1, diffDate);
        assertEquals("2026-12-10 9:30", t1.toString());
    }
}