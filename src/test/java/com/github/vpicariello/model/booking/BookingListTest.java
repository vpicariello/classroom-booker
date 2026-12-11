package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BookingListTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final BookingHour H08 = BookingHour.fromTime(8, 0);
    private static final BookingHour H09 = BookingHour.fromTime(9, 0);
    private static final BookingHour H10 = BookingHour.fromTime(10, 0);
    private static final BookingHour H11 = BookingHour.fromTime(11, 0);
    private static final BookingHour H12 = BookingHour.fromTime(12, 0);
    private static final BookingHour H13 = BookingHour.fromTime(13, 0);

    private static Booking booking(BookingHour start, BookingHour end, String desc) {
        return new SingleBooking("F-01", "mario.rossi@unisa.it", MONDAY, start, end, desc, ActivityType.LESSON);
    }

    @Test
    void testDeferredInsertionAndChronologicalOrder() throws IOException {
        BookingList list = new BookingList();
        Booking late = booking(H11, H12, "Terza");
        Booking early = booking(H08, H09, "Prima");
        Booking middle = booking(H09, H11, "Seconda");

        BookingRequest r1 = list.requestBooking(late);
        assertTrue(r1.success());
        assertEquals(0, list.size());

        r1.apply();
        list.requestBooking(early).apply();
        list.requestBooking(middle).apply();

        assertEquals(3, list.size());
        List<Booking> ordered = new ArrayList<>();
        for (Booking b : list) {
            ordered.add(b);
        }
        assertEquals(early, ordered.get(0));
        assertEquals(middle, ordered.get(1));
        assertEquals(late, ordered.get(2));
    }

    @Test
    void testOverlapWithBeforeOnlyAndAfterOnly() throws IOException {
        BookingList list = new BookingList();
        Booking first = booking(H08, H10, "Prima");
        Booking second = booking(H11, H13, "Seconda");
        list.requestBooking(first).apply();
        list.requestBooking(second).apply();

        Booking overlapBefore = booking(H09, H11, "Sovrappone prima");
        BookingRequest reqBefore = list.requestBooking(overlapBefore);
        assertFalse(reqBefore.success());
        assertSame(first, reqBefore.getClassroomCollision().getBefore());
        assertNull(reqBefore.getClassroomCollision().getAfter());
        assertNull(reqBefore.getProfessorCollision());

        Booking overlapAfter = booking(H10, H12, "Sovrappone seconda");
        BookingRequest reqAfter = list.requestBooking(overlapAfter);
        assertFalse(reqAfter.success());
        assertNull(reqAfter.getClassroomCollision().getBefore());
        assertSame(second, reqAfter.getClassroomCollision().getAfter());
        assertNull(reqAfter.getProfessorCollision());
    }

    @Test
    void testOverlapWithBothNeighborsAndExactSameStartTime() throws IOException {
        BookingList list = new BookingList();
        Booking first = booking(H08, H10, "Prima");
        Booking second = booking(H11, H13, "Seconda");
        list.requestBooking(first).apply();
        list.requestBooking(second).apply();

        Booking spansBoth = booking(H09, H12, "Sovrappone entrambe");
        BookingRequest reqBoth = list.requestBooking(spansBoth);
        assertFalse(reqBoth.success());
        assertSame(first, reqBoth.getClassroomCollision().getBefore());
        assertSame(second, reqBoth.getClassroomCollision().getAfter());

        Booking sameStartSpansBoth = booking(H08, H12, "Stesso inizio");
        BookingRequest reqSameStart = list.requestBooking(sameStartSpansBoth);
        assertFalse(reqSameStart.success());
        assertSame(first, reqSameStart.getClassroomCollision().getBefore());
        assertSame(second, reqSameStart.getClassroomCollision().getAfter());
    }

    @Test
    void testProfessorListReportsProfessorCollision() throws IOException {
        BookingList professorList = new BookingList(true);
        Booking existing = booking(H09, H11, "Esistente");
        professorList.requestBooking(existing).apply();

        Booking conflicting = booking(H10, H12, "Conflitto");
        BookingRequest req = professorList.requestBooking(conflicting);

        assertFalse(req.success());
        assertNull(req.getClassroomCollision());
        assertNotNull(req.getProfessorCollision());
        assertSame(existing, req.getProfessorCollision().getBefore());
    }

    @Test
    void testRemoveVerifiesEqualityOnSameStartTime() throws IOException {
        BookingList list = new BookingList();
        Booking stored = booking(H09, H11, "Salvata");
        Booking differentSameStart = booking(H09, H10, "Diversa");
        list.requestBooking(stored).apply();

        assertFalse(list.remove(differentSameStart));
        assertEquals(1, list.size());

        assertTrue(list.remove(stored));
        assertEquals(0, list.size());
        assertFalse(list.remove(stored));
    }

    @Test
    void testViewsAreUnmodifiableAndNullArgumentsRejected() throws IOException {
        BookingList list = new BookingList();
        Booking stored = booking(H09, H10, "Lezione");
        list.requestBooking(stored).apply();

        assertThrows(UnsupportedOperationException.class, () -> list.getValues().clear());
        Iterator<Booking> it = list.iterator();
        assertTrue(it.hasNext());
        it.next();
        assertThrows(UnsupportedOperationException.class, () -> it.remove());

        assertThrows(IllegalArgumentException.class, () -> list.requestBooking(null));
        assertThrows(IllegalArgumentException.class, () -> list.remove(null));
    }
}
