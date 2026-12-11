package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class BookingTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 15);
    private static final BookingHour H08 = BookingHour.fromTime(8, 0);
    private static final BookingHour H09 = BookingHour.fromTime(9, 0);
    private static final BookingHour H10 = BookingHour.fromTime(10, 0);
    private static final BookingHour H11 = BookingHour.fromTime(11, 0);

    @Test
    void testSingleBookingGettersAndPeriod() {
        SingleBooking booking = new SingleBooking(
                "F-01",
                "mario.rossi@unisa.it",
                MONDAY,
                H08,
                H10,
                "Ingegneria del Software",
                ActivityType.LESSON
        );

        assertEquals("F-01", booking.getClassroomId());
        assertEquals("mario.rossi@unisa.it", booking.getProfessorEmail());
        assertEquals(MONDAY, booking.getDate());
        assertEquals(new BookingTime(MONDAY, H08), booking.getStart());
        assertEquals(new BookingTime(MONDAY, H10), booking.getEnd());
        assertEquals(new BookingTimeInterval(new BookingTime(MONDAY, H08), new BookingTime(MONDAY, H10)), booking.getPeriod());
        assertEquals("Ingegneria del Software", booking.getDescription());
        assertEquals(ActivityType.LESSON, booking.getActivityType());
    }

    @Test
    void testSingleBookingConstructorValidation() {
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking(null, "mario.rossi@unisa.it", MONDAY, H08, H10, "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("   ", "mario.rossi@unisa.it", MONDAY, H08, H10, "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("F-01", null, MONDAY, H08, H10, "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("F-01", "   ", MONDAY, H08, H10, "Desc", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H08, H10, null, ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H08, H10, "  ", ActivityType.LESSON));
        assertThrows(IllegalArgumentException.class, () ->
                new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H08, H10, "Desc", null));
    }

    @Test
    void testGroupedBookingDelegationAndValidation() {
        BookingGroup group = new BookingGroup("anna.verdi@unisa.it", "Sistemi Operativi", ActivityType.SEMINAR);
        GroupedBooking booking = new GroupedBooking(group, "E-14", MONDAY, H09, H11);

        assertSame(group, booking.getGroup());
        assertEquals("E-14", booking.getClassroomId());
        assertEquals("anna.verdi@unisa.it", booking.getProfessorEmail());
        assertEquals("Sistemi Operativi", booking.getDescription());
        assertEquals(ActivityType.SEMINAR, booking.getActivityType());

        assertThrows(IllegalArgumentException.class, () ->
                new GroupedBooking(null, "E-14", MONDAY, H09, H11));
        assertThrows(IllegalArgumentException.class, () ->
                new GroupedBooking(group, " ", MONDAY, H09, H11));
    }

    @Test
    void testOverlapsWithInterval() {
        Booking booking = new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H09, H11, "Lezione", ActivityType.LESSON);
        BookingTimeInterval overlapping = new BookingTimeInterval(new BookingTime(MONDAY, H08), new BookingTime(MONDAY, H10));
        BookingTimeInterval adjacentBefore = new BookingTimeInterval(new BookingTime(MONDAY, H08), new BookingTime(MONDAY, H09));
        BookingTimeInterval differentDay = new BookingTimeInterval(new BookingTime(TUESDAY, H09), new BookingTime(TUESDAY, H11));

        assertTrue(booking.overlaps(overlapping));
        assertFalse(booking.overlaps(adjacentBefore));
        assertFalse(booking.overlaps(differentDay));
        assertThrows(IllegalArgumentException.class, () -> booking.overlaps((BookingTimeInterval) null));
    }

    @Test
    void testOverlapsWithBookingCaseInsensitiveResourceConflict() {
        Booking base = new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H09, H11, "Lezione", ActivityType.LESSON);
        Booking sameClassroomDiffProf = new SingleBooking("f-01", "anna.verdi@unisa.it", MONDAY, H10, H11, "Esame", ActivityType.EXAM);
        Booking sameProfDiffClassroom = new SingleBooking("E-14", "MARIO.ROSSI@UNISA.IT", MONDAY, H08, H10, "Seminario", ActivityType.SEMINAR);
        Booking diffClassroomAndProf = new SingleBooking("E-14", "anna.verdi@unisa.it", MONDAY, H09, H11, "Altro", ActivityType.OTHER);
        Booking sameClassroomAdjacent = new SingleBooking("F-01", "anna.verdi@unisa.it", MONDAY, H08, H09, "Lezione", ActivityType.LESSON);

        assertTrue(base.overlaps(sameClassroomDiffProf));
        assertTrue(base.overlaps(sameProfDiffClassroom));
        assertFalse(base.overlaps(diffClassroomAndProf));
        assertFalse(base.overlaps(sameClassroomAdjacent));
        assertThrows(IllegalArgumentException.class, () -> base.overlaps((Booking) null));
    }

    @Test
    void testEqualsAndHashCodeForSingleAndGroupedBookings() {
        SingleBooking s1 = new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H08, H10, "IdS", ActivityType.LESSON);
        SingleBooking s2 = new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, H08, H10, "IdS", ActivityType.LESSON);
        SingleBooking s3 = new SingleBooking("E-14", "mario.rossi@unisa.it", MONDAY, H08, H10, "IdS", ActivityType.LESSON);

        BookingGroup g1 = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);
        BookingGroup g2 = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);
        GroupedBooking gb1 = new GroupedBooking(g1, "F-01", MONDAY, H08, H10);
        GroupedBooking gb2 = new GroupedBooking(g2, "F-01", MONDAY, H08, H10);

        assertEquals(s1, s2);
        assertEquals(s1.hashCode(), s2.hashCode());
        assertNotEquals(s1, s3);

        assertEquals(gb1, gb2);
        assertEquals(gb1.hashCode(), gb2.hashCode());
        assertNotEquals(s1, gb1);
        assertNotEquals(gb1, s1);
    }
}
