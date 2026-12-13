package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingGroup;
import com.github.vpicariello.model.booking.BookingHandler;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.Collision;
import com.github.vpicariello.model.booking.GroupedBooking;
import com.github.vpicariello.model.booking.SingleBooking;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.classroom.ClassroomRegistry;
import com.github.vpicariello.model.time.BookingHour;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `StandardAlternativeFinder` (UC15, FI3.15-FI3.17,
 * FI3.7, FI3.20).
 * @author Flavia
 */
public class StandardAlternativeFinderTest {

    //Valid weekday date (Monday) for test bookings (FI3.9).
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final ZoneId ZONE = ZoneId.systemDefault();
    //Fixed morning clock (07:30 on MONDAY) so all [08:00, 20:00] slots are in the future.
    private static final Clock MORNING_CLOCK = fixedClock(7, 30);

    private static final String PROF_ROSSI = "m.rossi@unisa.it";
    private static final String PROF_BIANCHI = "l.bianchi@unisa.it";
    private static final String PROF_VERDI = "g.verdi@unisa.it";

    private static Clock fixedClock(int hour, int minute) {
        return Clock.fixed(LocalDateTime.of(MONDAY, LocalTime.of(hour, minute)).atZone(ZONE).toInstant(), ZONE);
    }

    //Picks a Building different from target without assuming specific enum constant names.
    private static Building otherBuildingThan(Building target) {
        for (Building b : Building.values()) {
            if (b != target) {
                return b;
            }
        }
        throw new IllegalStateException("At least two Building values are required for this test.");
    }

    private static BookingGroup createGroup(String professorEmail) {
        return new BookingGroup(professorEmail, "Ingegneria del Software", ActivityType.LESSON);
    }

    private static void registerSingle(BookingHandler handler, String roomId, String profEmail, int startH, int endH) throws Exception {
        Booking booking = new SingleBooking(roomId, profEmail, MONDAY, BookingHour.fromTime(startH, 0), BookingHour.fromTime(endH, 0), "Lezione esistente", ActivityType.LESSON);
        BookingRequest req = handler.requestBooking(booking);
        assertTrue(req.success());
        req.apply();
    }

    @Test
    public void testConstructorRejectsNullArguments() {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();

        try {
            new StandardAlternativeFinder(null, registry, MORNING_CLOCK);
            fail("Expected IllegalArgumentException for null bookingHandler");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new StandardAlternativeFinder(handler, null, MORNING_CLOCK);
            fail("Expected IllegalArgumentException for null classroomRegistry");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new StandardAlternativeFinder(handler, registry, null);
            fail("Expected IllegalArgumentException for null clock");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testFindAlternativeRejectsNullOrSuccessfulRequest() {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);

        try {
            finder.findAlternative(null);
            fail("Expected IllegalArgumentException for null request");
        } catch (IllegalArgumentException expected) {
        }

        BookingGroup group = createGroup(PROF_ROSSI);
        BookingRequest okRequest = handler.requestBooking(new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0)));
        assertTrue(okRequest.success());

        try {
            finder.findAlternative(okRequest);
            fail("Expected IllegalArgumentException for successful request");
        } catch (IllegalArgumentException expected) {
        }
    }

    //UC15 applies only to recurring series occurrences (GroupedBooking), never to SingleBooking.
    @Test
    public void testSingleBookingConflictReturnsEmpty() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));
        registerSingle(handler, "F3", PROF_BIANCHI, 9, 11);

        Booking single = new SingleBooking("F3", PROF_ROSSI, MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0), "Esame", ActivityType.EXAM);
        BookingRequest failed = handler.requestBooking(single);
        assertFalse(failed.success());

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        assertFalse(finder.findAlternative(failed).isPresent());
    }

    //FI3.15 level 1 + FI3.17 criteria 3-5: active room with capacity >= requested, closest capacity, same building, code order.
    @Test
    public void testClassroomConflictLevel1AppliesFI317RoomTieBreakers() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        Building otherBuilding = otherBuildingThan(Building.F);

        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        //Excluded: smaller capacity (< 100).
        registry.addClassroom(new Classroom("F1", "Aula F1", Building.F, 1, 80));
        //Excluded: logically deleted classroom.
        registry.addClassroom(new Classroom("F2", "Aula F2", Building.F, 1, 100));
        registry.removeClassroom("F2", false);
        //Valid candidates with different capacities, buildings, and codes.
        registry.addClassroom(new Classroom("B1", "Aula B1", otherBuilding, 0, 150));
        registry.addClassroom(new Classroom("F5", "Aula F5", Building.F, 1, 120));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 120));
        registry.addClassroom(new Classroom("A1", "Aula A1", otherBuilding, 0, 120));

        registerSingle(handler, "F3", PROF_BIANCHI, 9, 11);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0));
        BookingRequest failed = handler.requestBooking(requested);
        assertFalse(failed.success());

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        Booking proposed = alt.get().getProposal().getAddedBooking();
        //120 beats 150; same building (F4/F5) beats A1; code F4 beats F5.
        assertEquals("F4", proposed.getClassroomId());
        assertEquals(BookingHour.fromTime(9, 0), proposed.getStart().getHour());
        assertEquals(BookingHour.fromTime(11, 0), proposed.getEnd().getHour());

        //Adding a closer-capacity room (110) in another building must beat F4 (120, same building) per FI3.17 order.
        registry.addClassroom(new Classroom("A2", "Aula A2", otherBuilding, 0, 110));
        Optional<Alternative> altCloserCap = finder.findAlternative(failed);
        assertTrue(altCloserCap.isPresent());
        assertEquals("A2", altCloserCap.get().getProposal().getAddedBooking().getClassroomId());
    }

    //FI3.15 level 2 + FI3.17 criteria 1 and 2: closest start time, and earlier start time on tie.
    @Test
    public void testClassroomConflictLevel2AppliesFI317TimeTieBreakers() throws Exception {
        //Case A: equidistant slots (08:00-10:00 vs 12:00-14:00, both 120 min from 10:00) -> earlier slot 08:00 wins.
        BookingHandler handlerA = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registerSingle(handlerA, "F3", PROF_BIANCHI, 10, 12);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failedA = handlerA.requestBooking(requested);

        StandardAlternativeFinder finderA = new StandardAlternativeFinder(handlerA, registry, MORNING_CLOCK);
        Optional<Alternative> altA = finderA.findAlternative(failedA);
        assertTrue(altA.isPresent());
        Booking proposedA = altA.get().getProposal().getAddedBooking();
        assertEquals("F3", proposedA.getClassroomId());
        assertEquals(BookingHour.fromTime(8, 0), proposedA.getStart().getHour());
        assertEquals(BookingHour.fromTime(10, 0), proposedA.getEnd().getHour());

        //Case B: blocking only 10:00-11:00 leaves 11:00-13:00 (60 min away) closer than 08:00-10:00 (120 min away) -> 11:00 wins.
        BookingHandler handlerB = new BookingHandler(MORNING_CLOCK);
        registerSingle(handlerB, "F3", PROF_BIANCHI, 10, 11);
        BookingRequest failedB = handlerB.requestBooking(requested);

        StandardAlternativeFinder finderB = new StandardAlternativeFinder(handlerB, registry, MORNING_CLOCK);
        Optional<Alternative> altB = finderB.findAlternative(failedB);
        assertTrue(altB.isPresent());
        Booking proposedB = altB.get().getProposal().getAddedBooking();
        assertEquals("F3", proposedB.getClassroomId());
        assertEquals(BookingHour.fromTime(11, 0), proposedB.getStart().getHour());
        assertEquals(BookingHour.fromTime(13, 0), proposedB.getEnd().getHour());
    }

    //FI3.15 level 3: requested room busy all day and other room busy at requested slot -> other room + other slot.
    @Test
    public void testClassroomConflictLevel3FallsBackToOtherClassroomAndOtherSlot() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));

        registerSingle(handler, "F3", PROF_BIANCHI, 8, 20);
        registerSingle(handler, "F4", PROF_VERDI, 10, 11);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failed = handler.requestBooking(requested);

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        Booking proposed = alt.get().getProposal().getAddedBooking();
        assertEquals("F4", proposed.getClassroomId());
        assertEquals(BookingHour.fromTime(11, 0), proposed.getStart().getHour());
        assertEquals(BookingHour.fromTime(13, 0), proposed.getEnd().getHour());
    }

    //FI3.16 level 1: professor-only conflict skips same-slot other room and moves time in requested room.
    @Test
    public void testProfessorConflictSkipsSameSlotAndPicksSameClassroomOtherSlot() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F5", "Aula F5", Building.F, 1, 100));

        //Prof. Rossi is busy in F5 at 10:00-11:00; F3 and F4 are both free at 10:00-12:00.
        registerSingle(handler, "F5", PROF_ROSSI, 10, 11);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failed = handler.requestBooking(requested);
        assertNull(failed.getClassroomCollision());
        assertNotNull(failed.getProfessorCollision());

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        Booking proposed = alt.get().getProposal().getAddedBooking();
        assertEquals("F3", proposed.getClassroomId());
        assertEquals(BookingHour.fromTime(11, 0), proposed.getStart().getHour());
        assertEquals(BookingHour.fromTime(13, 0), proposed.getEnd().getHour());
    }

    //FI3.16 simultaneous classroom+professor conflict: tries same room other slot first, then other room other slot.
    @Test
    public void testSimultaneousConflictFollowsFI316Precedence() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));

        //Prof. Rossi occupies F3 at 10:00-11:00 -> simultaneous classroom and professor conflict.
        registerSingle(handler, "F3", PROF_ROSSI, 10, 11);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failed = handler.requestBooking(requested);
        assertNotNull(failed.getClassroomCollision());
        assertNotNull(failed.getProfessorCollision());

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        //Level 1: F3 at 11:00-13:00.
        Optional<Alternative> altLevel1 = finder.findAlternative(failed);
        assertTrue(altLevel1.isPresent());
        assertEquals("F3", altLevel1.get().getProposal().getAddedBooking().getClassroomId());
        assertEquals(BookingHour.fromTime(11, 0), altLevel1.get().getProposal().getAddedBooking().getStart().getHour());

        //Now occupy the rest of F3 so level 1 fails -> level 2 picks F4 at 11:00-13:00.
        registerSingle(handler, "F3", PROF_BIANCHI, 8, 10);
        registerSingle(handler, "F3", PROF_BIANCHI, 11, 20);
        Optional<Alternative> altLevel2 = finder.findAlternative(failed);
        assertTrue(altLevel2.isPresent());
        assertEquals("F4", altLevel2.get().getProposal().getAddedBooking().getClassroomId());
        assertEquals(BookingHour.fromTime(11, 0), altLevel2.get().getProposal().getAddedBooking().getStart().getHour());
        assertEquals(BookingHour.fromTime(13, 0), altLevel2.get().getProposal().getAddedBooking().getEnd().getHour());
    }

    //FI3.7: alternative time slots starting at or before current clock instant must be skipped.
    @Test
    public void testRejectsPastAlternativeSlotsPerFI37() throws Exception {
        Clock clockAt0930 = fixedClock(9, 30);
        BookingHandler handler = new BookingHandler(clockAt0930);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registerSingle(handler, "F3", PROF_BIANCHI, 10, 12);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failed = handler.requestBooking(requested);

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, clockAt0930);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        Booking proposed = alt.get().getProposal().getAddedBooking();
        //08:00-10:00 is before 09:30 and must be skipped -> 12:00-14:00 is chosen instead.
        assertEquals(BookingHour.fromTime(12, 0), proposed.getStart().getHour());
        assertEquals(BookingHour.fromTime(14, 0), proposed.getEnd().getHour());
    }

    //Edge case: candidate matching an already-registered identical GroupedBooking must not throw and must keep searching.
    @Test
    public void testDuplicateExistingGroupedBookingDoesNotThrow() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));

        //Register an existing GroupedBooking for Prof. Rossi in F3 at 11:00-13:00 with identical description/type.
        BookingGroup existingGroup = createGroup(PROF_ROSSI);
        existingGroup.add("F3", MONDAY, BookingHour.fromTime(11, 0), BookingHour.fromTime(13, 0)).apply();
        handler.requestBooking(existingGroup).apply();
        //Block 10:00-11:00 in F3 by another professor.
        registerSingle(handler, "F3", PROF_BIANCHI, 10, 11);

        BookingGroup newGroup = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(newGroup, "F3", MONDAY, BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0));
        BookingRequest failed = handler.requestBooking(requested);

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        Booking proposed = alt.get().getProposal().getAddedBooking();
        //11:00-13:00 is skipped without throwing; 08:00-10:00 (120 min) beats 13:00-15:00 (180 min).
        assertEquals("F3", proposed.getClassroomId());
        assertEquals(BookingHour.fromTime(8, 0), proposed.getStart().getHour());
        assertEquals(BookingHour.fromTime(10, 0), proposed.getEnd().getHour());
    }

    //FI3.20: returns Optional.empty() when all slots/rooms are full or requested classroom is missing/deleted.
    @Test
    public void testReturnsEmptyWhenNoValidAlternativeExists() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registerSingle(handler, "F3", PROF_BIANCHI, 8, 20);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0));
        BookingRequest failed = handler.requestBooking(requested);

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        assertFalse(finder.findAlternative(failed).isPresent());

        //Unknown/unregistered requested classroom also yields Optional.empty().
        GroupedBooking unknownRoom = new GroupedBooking(group, "Z99", MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0));
        BookingRequest fakeFailed = BookingRequest.failure(unknownRoom, new Collision(requested, null), null);
        assertFalse(finder.findAlternative(fakeFailed).isPresent());
        
        //Logically deleted requested classroom also yields Optional.empty() (allowDeleted = false).
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));
        registry.removeClassroom("F3", false);
        assertFalse(finder.findAlternative(failed).isPresent());
    }

    //@post contract: calling findAlternative must leave BookingHandler and BookingGroup completely unmodified.
    @Test
    public void testFindAlternativeDoesNotMutateHandlerOrGroup() throws Exception {
        BookingHandler handler = new BookingHandler(MORNING_CLOCK);
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F3", "Aula F3", Building.F, 1, 100));
        registry.addClassroom(new Classroom("F4", "Aula F4", Building.F, 1, 100));
        registerSingle(handler, "F3", PROF_BIANCHI, 9, 11);

        BookingGroup group = createGroup(PROF_ROSSI);
        GroupedBooking requested = new GroupedBooking(group, "F3", MONDAY, BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0));
        BookingRequest failed = handler.requestBooking(requested);

        int bookingsBefore = handler.findBookings(null, null, null, null).size();
        int groupSizeBefore = group.getBookings().size();

        StandardAlternativeFinder finder = new StandardAlternativeFinder(handler, registry, MORNING_CLOCK);
        Optional<Alternative> alt = finder.findAlternative(failed);
        assertTrue(alt.isPresent());
        //Verify returned Alternative contract (Alternative's constructor already enforces proposal.success() == true).
        assertTrue(alt.get().getProposal().success());
        assertEquals(requested, alt.get().getOriginal());

        assertEquals(bookingsBefore, handler.findBookings(null, null, null, null).size());
        assertEquals(groupSizeBefore, group.getBookings().size());
    }
}
