package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BookingHandlerTest {

    // Fixed instant: Wednesday 2026-12-16 at 10:00 UTC (V4 deterministic clock)
    private static final LocalDate MON_PAST = LocalDate.of(2026, 12, 14);
    private static final LocalDate WED_NOW = LocalDate.of(2026, 12, 16);
    private static final LocalDate THU_FUTURE = LocalDate.of(2026, 12, 17);
    private static final LocalDate MON_NEXT = LocalDate.of(2026, 12, 21);

    private static final BookingHour H08 = BookingHour.fromTime(8, 0);
    private static final BookingHour H09 = BookingHour.fromTime(9, 0);
    private static final BookingHour H10 = BookingHour.fromTime(10, 0);
    private static final BookingHour H11 = BookingHour.fromTime(11, 0);
    private static final BookingHour H12 = BookingHour.fromTime(12, 0);
    private static final BookingHour H14 = BookingHour.fromTime(14, 0);
    private static final BookingHour H16 = BookingHour.fromTime(16, 0);

    private BookingHandler handler;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(
                LocalDateTime.of(2026, 12, 16, 10, 0).toInstant(ZoneOffset.UTC),
                ZoneOffset.UTC
        );
        handler = new BookingHandler(fixedClock);
    }

    private static SingleBooking single(
            String classroomId,
            String professorEmail,
            LocalDate date,
            BookingHour start,
            BookingHour end
    ) {
        return new SingleBooking(classroomId, professorEmail, date, start, end, "Lezione", ActivityType.LESSON);
    }

    @Test
    void testConstructorRejectsNullClock() {
        assertThrows(IllegalArgumentException.class, () -> new BookingHandler(null));
    }

    @Test
    void testSingleRequestDeferredRegistrationAndConflictTypes() throws IOException {
        Booking b1 = single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H09, H11);
        BookingRequest r1 = handler.requestBooking(b1);

        assertTrue(r1.success());
        assertTrue(handler.getBookings().isEmpty());

        r1.apply();
        assertEquals(1, handler.getBookings().size());
        assertTrue(handler.getBookings().contains(b1));

        // Classroom conflict only (case-insensitive)
        Booking sameRoom = single("f-01", "anna.verdi@unisa.it", THU_FUTURE, H10, H12);
        BookingRequest roomConflict = handler.requestBooking(sameRoom);
        assertFalse(roomConflict.success());
        assertNotNull(roomConflict.getClassroomCollision());
        assertSame(b1, roomConflict.getClassroomCollision().getBefore());
        assertNull(roomConflict.getProfessorCollision());

        // Professor conflict only (case-insensitive)
        Booking sameProf = single("E-14", "MARIO.ROSSI@UNISA.IT", THU_FUTURE, H08, H10);
        BookingRequest profConflict = handler.requestBooking(sameProf);
        assertFalse(profConflict.success());
        assertNull(profConflict.getClassroomCollision());
        assertNotNull(profConflict.getProfessorCollision());
        assertSame(b1, profConflict.getProfessorCollision().getAfter());

        // Simultaneous classroom and professor conflict
        Booking b2 = single("E-14", "anna.verdi@unisa.it", THU_FUTURE, H10, H12);
        handler.requestBooking(b2).apply();

        Booking bothConflictBooking = single("F-01", "anna.verdi@unisa.it", THU_FUTURE, H10, H11);
        BookingRequest bothConflict = handler.requestBooking(bothConflictBooking);
        assertFalse(bothConflict.success());
        assertNotNull(bothConflict.getClassroomCollision());
        assertNotNull(bothConflict.getProfessorCollision());
        assertSame(b1, bothConflict.getClassroomCollision().getBefore());
        assertSame(b2, bothConflict.getProfessorCollision().getBefore());

        // Adjacent booking succeeds
        Booking adjacent = single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H11, H12);
        BookingRequest adjReq = handler.requestBooking(adjacent);
        assertTrue(adjReq.success());
        adjReq.apply();
        assertEquals(3, handler.getBookings().size());

        // Duplicate and null rejected
        assertThrows(IllegalArgumentException.class, () -> handler.requestBooking(b1));
        assertThrows(IllegalArgumentException.class, () -> handler.requestBooking((Booking) null));
    }

    @Test
    void testHistoricalBookingsCanBeRegisteredForPersistenceReload() throws IOException {
        Booking historical = single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10);
        BookingRequest req = handler.requestBooking(historical);

        assertTrue(req.success());
        req.apply();
        assertTrue(handler.getBookings().contains(historical));
    }

    @Test
    void testGroupRequestAtomicSuccessAndAllConflictsCollected() throws IOException {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        schedule.put(DayOfWeek.MONDAY, new BookingTimeInterval(
                new BookingTime(MON_NEXT, H09),
                new BookingTime(MON_NEXT, H11)
        ));

        // Two Mondays: 2026-12-21 and 2026-12-28
        BookingGroup group = new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 28))
                .setRecurrence(schedule)
                .build();

        // Block BOTH Mondays with existing bookings -> FI3.13 collects all 2 failures, FI3.14 inserts nothing
        handler.requestBooking(single("F-01", "anna.verdi@unisa.it", LocalDate.of(2026, 12, 21), H10, H12)).apply();
        handler.requestBooking(single("E-14", "mario.rossi@unisa.it", LocalDate.of(2026, 12, 28), H08, H10)).apply();

        GroupBookingRequest failedGroupReq = handler.requestBooking(group);
        assertFalse(failedGroupReq.success());
        assertEquals(2, failedGroupReq.getFailedRequests().size());
        assertTrue(handler.getBookingGroups().isEmpty());
        assertEquals(2, handler.getBookings().size());

        // Clear conflicts -> group succeeds atomically
        handler.clearBookings();
        GroupBookingRequest okGroupReq = handler.requestBooking(group);
        assertTrue(okGroupReq.success());
        assertTrue(handler.getBookingGroups().isEmpty());

        okGroupReq.apply();
        assertEquals(1, handler.getBookingGroups().size());
        assertEquals(2, handler.getBookings().size());

        // Duplicate, null, and empty group rejected
        assertThrows(IllegalArgumentException.class, () -> handler.requestBooking(group));
        assertThrows(IllegalArgumentException.class, () -> handler.requestBooking((BookingGroup) null));
        BookingGroup empty = new BookingGroup("mario.rossi@unisa.it", "Empty", ActivityType.OTHER);
        assertThrows(IllegalArgumentException.class, () -> handler.requestBooking(empty));
    }

    @Test
    void testFindBookingsFiltersChronologicalOrderAndValidation() throws IOException {
        Booking b1 = single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10);
        Booking b2 = single("E-14", "anna.verdi@unisa.it", WED_NOW, H11, H12);
        Booking b3 = single("F-01", "anna.verdi@unisa.it", THU_FUTURE, H14, H16);
        handler.requestBooking(b3).apply();
        handler.requestBooking(b1).apply();
        handler.requestBooking(b2).apply();

        List<Booking> all = handler.findBookings(null, null, null, null);
        assertEquals(3, all.size());
        assertEquals(b1, all.get(0));
        assertEquals(b2, all.get(1));
        assertEquals(b3, all.get(2));
        assertThrows(UnsupportedOperationException.class, () -> all.clear());

        List<Booking> byRoom = handler.findBookings("f-01", null, null, null);
        assertEquals(2, byRoom.size());
        assertEquals(b1, byRoom.get(0));
        assertEquals(b3, byRoom.get(1));

        List<Booking> byProf = handler.findBookings(null, "ANNA.VERDI@UNISA.IT", null, null);
        assertEquals(2, byProf.size());
        assertEquals(b2, byProf.get(0));
        assertEquals(b3, byProf.get(1));

        List<Booking> byRange = handler.findBookings(null, null, WED_NOW, WED_NOW);
        assertEquals(1, byRange.size());
        assertEquals(b2, byRange.get(0));

        List<Booking> combined = handler.findBookings("F-01", "anna.verdi@unisa.it", WED_NOW, THU_FUTURE);
        assertEquals(1, combined.size());
        assertEquals(b3, combined.get(0));

        assertTrue(handler.findBookings("UNKNOWN", null, null, null).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> handler.findBookings(null, null, THU_FUTURE, MON_PAST));
    }

    @Test
    void testIsClassroomAvailable() throws IOException {
        handler.requestBooking(single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H09, H11)).apply();

        BookingTimeInterval overlapping = new BookingTimeInterval(
                new BookingTime(THU_FUTURE, H10),
                new BookingTime(THU_FUTURE, H12)
        );
        BookingTimeInterval adjacent = new BookingTimeInterval(
                new BookingTime(THU_FUTURE, H11),
                new BookingTime(THU_FUTURE, H12)
        );

        assertFalse(handler.isClassroomAvailable("f-01", overlapping));
        assertTrue(handler.isClassroomAvailable("F-01", adjacent));
        assertTrue(handler.isClassroomAvailable("E-14", overlapping));

        assertThrows(IllegalArgumentException.class, () -> handler.isClassroomAvailable(" ", overlapping));
        assertThrows(IllegalArgumentException.class, () -> handler.isClassroomAvailable("F-01", null));
    }

    @Test
    void testCountFutureAndHasPastBookingsBoundaryAtClockInstant() throws IOException {
        // Clock is 2026-12-16 10:00:
        // - MON_PAST 08:00-10:00 -> past
        // - WED_NOW 10:00-11:00  -> started at exact clock instant (past/ongoing, NOT strictly future)
        // - WED_NOW 11:00-12:00  -> strictly future
        // - THU_FUTURE 09:00-10:00 -> strictly future
        handler.requestBooking(single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10)).apply();
        handler.requestBooking(single("F-01", "mario.rossi@unisa.it", WED_NOW, H10, H11)).apply();
        handler.requestBooking(single("F-01", "mario.rossi@unisa.it", WED_NOW, H11, H12)).apply();
        handler.requestBooking(single("F-01", "anna.verdi@unisa.it", THU_FUTURE, H09, H10)).apply();

        assertEquals(2, handler.countFutureBookings("f-01"));
        assertTrue(handler.hasPastBookings("F-01"));

        // Classroom with only future booking
        handler.requestBooking(single("E-14", "anna.verdi@unisa.it", THU_FUTURE, H14, H16)).apply();
        assertEquals(1, handler.countFutureBookings("E-14"));
        assertFalse(handler.hasPastBookings("E-14"));

        // Empty classroom
        assertEquals(0, handler.countFutureBookings("Z-99"));
        assertFalse(handler.hasPastBookings("Z-99"));

        assertThrows(IllegalArgumentException.class, () -> handler.countFutureBookings("  "));
        assertThrows(IllegalArgumentException.class, () -> handler.hasPastBookings(null));
    }

    @Test
    void testRemoveBookingSingleGroupedAndPastRejectionFI410() throws IOException {
        Booking past = single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10);
        Booking ongoingBoundary = single("F-01", "mario.rossi@unisa.it", WED_NOW, H10, H11);
        Booking future = single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H09, H11);
        handler.requestBooking(past).apply();
        handler.requestBooking(ongoingBoundary).apply();
        handler.requestBooking(future).apply();

        // FI4.10: past and ongoing bookings cannot be cancelled
        assertThrows(IllegalStateException.class, () -> handler.removeBooking(past));
        assertThrows(IllegalStateException.class, () -> handler.removeBooking(ongoingBoundary));

        // Removing future single booking succeeds and frees slot
        assertTrue(handler.removeBooking(future));
        assertFalse(handler.removeBooking(future));
        assertTrue(handler.isClassroomAvailable("F-01", future.getPeriod()));

        // Grouped booking: removing one occurrence preserves sibling (FI4.6), removing last cleans up group
        BookingGroup group = new BookingGroup("anna.verdi@unisa.it", "Seminario", ActivityType.SEMINAR);
        BookingRequest occ1Req = group.add("E-14", THU_FUTURE, H09, H11);
        BookingRequest occ2Req = group.add("E-14", MON_NEXT, H09, H11);
        occ1Req.apply();
        occ2Req.apply();
        handler.requestBooking(group).apply();

        assertTrue(handler.removeBooking(occ1Req.getAddedBooking()));
        assertEquals(1, group.getBookings().size());
        assertEquals(1, handler.getBookingGroups().size());

        assertTrue(handler.removeBooking(occ2Req.getAddedBooking()));
        assertEquals(0, group.getBookings().size());
        assertTrue(handler.getBookingGroups().isEmpty());

        assertThrows(IllegalArgumentException.class, () -> handler.removeBooking(null));
    }

    @Test
    void testRemoveBookingGroup() throws IOException {
        BookingGroup group = new BookingGroup("mario.rossi@unisa.it", "IdS", ActivityType.LESSON);
        group.add("F-01", THU_FUTURE, H09, H11).apply();
        group.add("F-01", MON_NEXT, H09, H11).apply();
        handler.requestBooking(group).apply();

        assertTrue(handler.removeBookingGroup(group));
        assertTrue(handler.getBookingGroups().isEmpty());
        assertTrue(handler.getBookings().isEmpty());
        assertFalse(handler.removeBookingGroup(group));
        assertThrows(IllegalArgumentException.class, () -> handler.removeBookingGroup(null));
    }

    @Test
    void testRemoveFutureBookingsByClassroomAndProfessorPreservePastFI411() throws IOException {
        Booking pastF01 = single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10);
        Booking futureF01 = single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H09, H11);
        Booking pastE14 = single("E-14", "anna.verdi@unisa.it", WED_NOW, H10, H11);
        Booking futureE14 = single("E-14", "anna.verdi@unisa.it", MON_NEXT, H14, H16);

        handler.requestBooking(pastF01).apply();
        handler.requestBooking(futureF01).apply();
        handler.requestBooking(pastE14).apply();
        handler.requestBooking(futureE14).apply();

        // Classroom deletion removes future F-01 bookings only
        int removedClassroom = handler.removeFutureBookings("f-01");
        assertEquals(1, removedClassroom);
        assertTrue(handler.getBookings().contains(pastF01));
        assertFalse(handler.getBookings().contains(futureF01));
        assertEquals(0, handler.countFutureBookings("F-01"));
        assertTrue(handler.hasPastBookings("F-01"));

        // Professor deletion removes future Anna bookings only
        int removedProf = handler.removeFutureBookingsByProfessor("ANNA.VERDI@UNISA.IT");
        assertEquals(1, removedProf);
        assertTrue(handler.getBookings().contains(pastE14));
        assertFalse(handler.getBookings().contains(futureE14));

        assertThrows(IllegalArgumentException.class, () -> handler.removeFutureBookings(" "));
        assertThrows(IllegalArgumentException.class, () -> handler.removeFutureBookingsByProfessor(""));
    }

    @Test
    void testClearBookingsAndUnmodifiableViews() throws IOException {
        Booking b = single("F-01", "mario.rossi@unisa.it", THU_FUTURE, H09, H11);
        handler.requestBooking(b).apply();

        assertThrows(UnsupportedOperationException.class, () -> handler.getBookings().clear());
        assertThrows(UnsupportedOperationException.class, () -> handler.getBookingGroups().clear());

        handler.clearBookings();
        assertTrue(handler.getBookings().isEmpty());
        assertTrue(handler.getBookingGroups().isEmpty());
    }

    @Test
    void testDiscardBookingsIfRemovesPastFutureAndGroupsFI56() throws IOException {
        Booking past = single("F-01", "mario.rossi@unisa.it", MON_PAST, H08, H10);
        Booking futureKeep = single("E-14", "mario.rossi@unisa.it", THU_FUTURE, H09, H11);
        handler.requestBooking(past).apply();
        handler.requestBooking(futureKeep).apply();

        BookingGroup group = new BookingGroup("anna.verdi@unisa.it", "Corso", ActivityType.LESSON);
        group.add("F-01", MON_PAST, H14, H16).apply();
        group.add("E-14", MON_NEXT, H14, H16).apply();
        handler.requestBooking(group).apply();

        int discarded = handler.discardBookingsIf(b -> "F-01".equalsIgnoreCase(b.getClassroomId()));
        assertEquals(2, discarded);
        assertFalse(handler.getBookings().contains(past));
        assertTrue(handler.getBookings().contains(futureKeep));
        assertEquals(1, group.getBookings().size());
        assertEquals(1, handler.getBookingGroups().size());

        // Discarding remaining occurrence removes the empty group as well
        int discardedRemainingGroup = handler.discardBookingsIf(b -> "anna.verdi@unisa.it".equalsIgnoreCase(b.getProfessorEmail()));
        assertEquals(1, discardedRemainingGroup);
        assertEquals(0, group.getBookings().size());
        assertTrue(handler.getBookingGroups().isEmpty());
        assertEquals(1, handler.getBookings().size());

        assertThrows(IllegalArgumentException.class, () -> handler.discardBookingsIf(null));
    }
}
