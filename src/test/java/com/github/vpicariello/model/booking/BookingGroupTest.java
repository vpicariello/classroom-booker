package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class BookingGroupTest {

    private static final LocalDate MON_1 = LocalDate.of(2026, 12, 14);
    private static final LocalDate WED_1 = LocalDate.of(2026, 12, 16);
    private static final LocalDate MON_2 = LocalDate.of(2026, 12, 21);
    private static final BookingHour H08 = BookingHour.fromTime(8, 0);
    private static final BookingHour H09 = BookingHour.fromTime(9, 0);
    private static final BookingHour H10 = BookingHour.fromTime(10, 0);
    private static final BookingHour H11 = BookingHour.fromTime(11, 0);

    @Test
    void testConstructorValidationAndDefaults() {
        BookingGroup group = new BookingGroup("mario.rossi@unisa.it", "Ingegneria del Software", ActivityType.LESSON);

        assertEquals("mario.rossi@unisa.it", group.getProfessorEmail());
        assertEquals("Ingegneria del Software", group.getDescription());
        assertEquals(ActivityType.LESSON, group.getActivityType());
        assertEquals(0, group.getBookings().size());
        assertNull(group.getStartDate());
        assertNull(group.getEndDate());
        assertTrue(group.getWeeklySchedule().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> new BookingGroup(null, "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () -> new BookingGroup("  ", "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () -> new BookingGroup("a@unisa.it", null, ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () -> new BookingGroup("a@unisa.it", " ", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () -> new BookingGroup("a@unisa.it", "Desc", null));
    }

    @Test
    void testAddOccurrenceIsDeferredAndDetectsInternalOverlap() throws IOException {
        BookingGroup group = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);

        BookingRequest first = group.add("F-01", MON_1, H08, H10);
        assertTrue(first.success());
        assertEquals(0, group.getBookings().size());
        assertTrue(first.getAddedBooking() instanceof GroupedBooking);
        assertSame(group, ((GroupedBooking) first.getAddedBooking()).getGroup());

        first.apply();
        assertEquals(1, group.getBookings().size());

        BookingRequest overlapping = group.add("E-14", MON_1, H09, H11);
        assertFalse(overlapping.success());
        assertEquals(1, group.getBookings().size());

        BookingRequest adjacent = group.add("F-01", MON_1, H10, H11);
        assertTrue(adjacent.success());
        adjacent.apply();
        assertEquals(2, group.getBookings().size());
    }

    @Test
    void testRemoveOccurrenceChecksOwnership() throws IOException {
        BookingGroup groupA = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);
        BookingGroup groupB = new BookingGroup("anna.verdi@unisa.it", "SO", ActivityType.LESSON);

        BookingRequest reqA1 = groupA.add("F-01", MON_1, H08, H10);
        BookingRequest reqA2 = groupA.add("F-01", WED_1, H08, H10);
        BookingRequest reqB = groupB.add("F-01", MON_1, H08, H10);
        reqA1.apply();
        reqA2.apply();
        reqB.apply();

        GroupedBooking occA1 = (GroupedBooking) reqA1.getAddedBooking();
        GroupedBooking occB = (GroupedBooking) reqB.getAddedBooking();

        assertFalse(groupA.removeOccurrence(occB));
        assertEquals(2, groupA.getBookings().size());

        assertTrue(groupA.removeOccurrence(occA1));
        assertEquals(1, groupA.getBookings().size());
        assertFalse(groupA.removeOccurrence(occA1));

        assertThrows(IllegalArgumentException.class, () -> groupA.removeOccurrence(null));
    }

    @Test
    void testRemoveFutureOccurrencesPreservesPastAndBoundary() throws IOException {
        BookingGroup group = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);
        group.add("F-01", MON_1, H08, H10).apply();
        group.add("F-01", WED_1, H09, H11).apply();
        group.add("F-01", MON_2, H08, H10).apply();

        BookingTime boundary = new BookingTime(WED_1, H09);
        int removed = group.removeFutureOccurrences(boundary);

        assertEquals(1, removed);
        assertEquals(2, group.getBookings().size());
        assertThrows(IllegalArgumentException.class, () -> group.removeFutureOccurrences(null));
    }
}
