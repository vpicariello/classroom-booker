package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class GroupBookingRequestTest {

    private static Booking sampleBooking(String classroomId, String professorEmail) {
        LocalDate monday = LocalDate.of(2026, 12, 14);
        BookingHour start = BookingHour.HOURS.isEmpty() ? null : BookingHour.HOURS.get(0);
        BookingHour end = BookingHour.HOURS.size() > 4 ? BookingHour.HOURS.get(4) : null;
        return new SingleBooking(
                classroomId,
                professorEmail,
                monday,
                start,
                end,
                "Ingegneria del Software",
                ActivityType.LESSON
        );
    }

    private static BookingGroup sampleGroup() {
        return new BookingGroup(
                "mario.rossi@unisa.it",
                "Ingegneria del Software",
                ActivityType.LESSON
        );
    }

    private static BookingRequest sampleFailedRequest(String classroomId) {
        Booking requested = sampleBooking(classroomId, "mario.rossi@unisa.it");
        Booking existing = sampleBooking(classroomId, "anna.verdi@unisa.it");
        return BookingRequest.failure(requested, new Collision(existing, null), null);
    }

    @Test
    void testSuccessFactoryAndContract() {
        BookingGroup group = sampleGroup();
        GroupBookingRequest request = GroupBookingRequest.success(group, () -> { });

        assertTrue(request.success());
        Collection<Booking> added = request.getAddedBookings();
        assertNotNull(added);
        assertTrue(added.isEmpty());
        assertThrows(UnsupportedOperationException.class, added::clear);
        assertThrows(UnsupportedOperationException.class, request::getFailedRequests);
    }

    @Test
    void testSuccessApplyExecutesTask() throws IOException {
        BookingGroup group = sampleGroup();
        AtomicInteger calls = new AtomicInteger(0);
        GroupBookingRequest request = GroupBookingRequest.success(group, calls::incrementAndGet);

        assertEquals(0, calls.get());
        request.apply();
        assertEquals(1, calls.get());
    }

    @Test
    void testSuccessApplyPropagatesIOException() {
        BookingGroup group = sampleGroup();
        IOException failure = new IOException("disk write error");
        GroupBookingRequest request = GroupBookingRequest.success(group, () -> {
            throw failure;
        });

        IOException thrown = assertThrows(IOException.class, request::apply);
        assertSame(failure, thrown);
    }

    @Test
    void testSuccessRejectsNullArguments() {
        BookingGroup group = sampleGroup();
        ApplyTask noop = () -> { };

        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.success(null, noop));
        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.success(group, null));
    }

    @Test
    void testFailureAggregatesAllFailedRequests() {
        BookingRequest f1 = sampleFailedRequest("F-01");
        BookingRequest f2 = sampleFailedRequest("E-14");
        GroupBookingRequest request = GroupBookingRequest.failure(Arrays.asList(f1, f2));

        assertFalse(request.success());
        List<BookingRequest> failed = request.getFailedRequests();
        assertEquals(2, failed.size());
        assertSame(f1, failed.get(0));
        assertSame(f2, failed.get(1));
        assertThrows(UnsupportedOperationException.class, request::apply);
        assertThrows(UnsupportedOperationException.class, request::getAddedBookings);
    }

    @Test
    void testFailureReturnsUnmodifiableDefensiveCopy() {
        BookingRequest f1 = sampleFailedRequest("F-01");
        BookingRequest f2 = sampleFailedRequest("E-14");
        List<BookingRequest> mutable = new ArrayList<>();
        mutable.add(f1);

        GroupBookingRequest request = GroupBookingRequest.failure(mutable);
        mutable.add(f2);

        List<BookingRequest> failed = request.getFailedRequests();
        assertEquals(1, failed.size());
        assertSame(f1, failed.get(0));
        assertThrows(UnsupportedOperationException.class, () -> failed.add(f2));
        assertThrows(UnsupportedOperationException.class, failed::clear);
    }

    @Test
    void testFailureRejectsInvalidArguments() {
        BookingRequest failedReq = sampleFailedRequest("F-01");
        BookingRequest okReq = BookingRequest.success(sampleBooking("F-01", "mario.rossi@unisa.it"), () -> { });

        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.failure(null));
        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.failure(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.failure(Arrays.asList(failedReq, null)));
        assertThrows(IllegalArgumentException.class, () -> GroupBookingRequest.failure(Arrays.asList(failedReq, okReq)));
    }
}
