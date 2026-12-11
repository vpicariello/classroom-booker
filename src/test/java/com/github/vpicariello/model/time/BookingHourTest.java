package com.github.vpicariello.model.time;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookingHourTest {
    @Test
    void testHoursInitialization() {
        assertEquals(49, BookingHour.HOURS.size());
        assertEquals("8:00", BookingHour.HOURS.get(0).getDisplay());
        assertEquals("20:00", BookingHour.HOURS.get(48).getDisplay());

        for (int i = 0; i < BookingHour.HOURS.size(); i++) {
            assertEquals(i, BookingHour.HOURS.get(i).getIndex());
        }

        assertThrows(UnsupportedOperationException.class, () -> BookingHour.HOURS.remove(0));
    }

    @Test
    void testIndexFromTimeAndFromTime() {
        assertEquals(0, BookingHour.indexFromTime(8, 0));
        assertEquals(6, BookingHour.indexFromTime(9, 30));
        assertEquals(48, BookingHour.indexFromTime(20, 0));

        assertSame(BookingHour.HOURS.get(0), BookingHour.fromTime(8, 0));
        assertSame(BookingHour.HOURS.get(48), BookingHour.fromTime(20, 0));

        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromTime(7, 45));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromTime(20, 15));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromTime(10, 10));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromTime(10, -15));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromTime(10, 60));
    }

    @Test
    void testFromString() {
        assertSame(BookingHour.fromTime(8, 15), BookingHour.fromString("8:15"));
        assertSame(BookingHour.fromTime(20, 0), BookingHour.fromString("20:00"));

        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromString(""));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromString("08:00"));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromString("20:15"));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromString("abc"));
        assertThrows(IllegalArgumentException.class, () -> BookingHour.fromString(null));
    }

    private List<BookingHour> collect(Iterator<BookingHour> it) {
        List<BookingHour> list = new ArrayList<>();
        while (it.hasNext()) {
            list.add(it.next());
        }
        return list;
    }

    @Test
    void testAllMatching() {
        assertEquals(49, collect(BookingHour.allMatching("")).size());
        assertEquals(4, collect(BookingHour.allMatching("8")).size());
        assertEquals(4, collect(BookingHour.allMatching("8:")).size());

        List<BookingHour> noColon = collect(BookingHour.allMatching("815"));
        assertEquals(1, noColon.size());
        assertSame(BookingHour.fromTime(8, 15), noColon.get(0));

        assertTrue(collect(BookingHour.allMatching("99")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> BookingHour.allMatching(null));
    }

    @Test
    void testComparisonsAndToString() {
        BookingHour h800 = BookingHour.fromTime(8, 0);
        BookingHour h930 = BookingHour.fromTime(9, 30);
        BookingHour h1200 = BookingHour.fromTime(12, 0);

        assertTrue(h800.isBefore(h930));
        assertFalse(h930.isBefore(h930));

        assertTrue(h1200.isAfter(h930));
        assertFalse(h930.isAfter(h930));

        // isBetween include gli estremi
        assertTrue(h800.isBetween(h800, h1200));
        assertTrue(h930.isBetween(h800, h1200));
        assertTrue(h1200.isBetween(h800, h1200));
        assertFalse(h800.isBetween(h930, h1200));

        assertTrue(h800.compareTo(h930) < 0);
        assertEquals(0, h930.compareTo(BookingHour.fromTime(9, 30)));
        assertTrue(h1200.compareTo(h930) > 0);

        assertThrows(IllegalArgumentException.class, () -> h800.compareTo(null));
        assertThrows(IllegalArgumentException.class, () -> h800.isBetween(h800, null));

        assertEquals("9:30", h930.toString());
    }
}