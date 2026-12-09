package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class BookingRequestTest {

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

    @Test
    void testSuccessFactoryAndContract() {
        Booking booking = sampleBooking("F-01", "mario.rossi@unisa.it");
        BookingRequest request = BookingRequest.success(booking, () -> { });

        assertTrue(request.success());
        assertSame(booking, request.getAddedBooking());
        assertThrows(UnsupportedOperationException.class, request::getClassroomCollision);
        assertThrows(UnsupportedOperationException.class, request::getProfessorCollision);
    }

    @Test
    void testSuccessApplyExecutesTask() throws IOException {
        Booking booking = sampleBooking("F-01", "mario.rossi@unisa.it");
        AtomicInteger calls = new AtomicInteger(0);
        BookingRequest request = BookingRequest.success(booking, calls::incrementAndGet);

        assertEquals(0, calls.get());
        request.apply();
        assertEquals(1, calls.get());
    }

    @Test
    void testSuccessApplyPropagatesIOException() {
        Booking booking = sampleBooking("F-01", "mario.rossi@unisa.it");
        IOException failure = new IOException("disk write error");
        BookingRequest request = BookingRequest.success(booking, () -> {
            throw failure;
        });

        IOException thrown = assertThrows(IOException.class, request::apply);
        assertSame(failure, thrown);
    }

    @Test
    void testSuccessRejectsNullArguments() {
        Booking booking = sampleBooking("F-01", "mario.rossi@unisa.it");
        ApplyTask noop = () -> { };

        assertThrows(IllegalArgumentException.class, () -> BookingRequest.success(null, noop));
        assertThrows(IllegalArgumentException.class, () -> BookingRequest.success(booking, null));
    }

    @Test
    void testFailureClassroomCollisionOnly() {
        Booking requested = sampleBooking("F-01", "mario.rossi@unisa.it");
        Booking existing = sampleBooking("F-01", "anna.verdi@unisa.it");
        Collision classroomCollision = new Collision(existing, null);

        BookingRequest request = BookingRequest.failure(requested, classroomCollision, null);

        assertFalse(request.success());
        assertSame(requested, request.getAddedBooking());
        assertSame(classroomCollision, request.getClassroomCollision());
        assertNull(request.getProfessorCollision());
        assertThrows(UnsupportedOperationException.class, request::apply);
    }

    @Test
    void testFailureProfessorCollisionOnly() {
        Booking requested = sampleBooking("F-01", "mario.rossi@unisa.it");
        Booking existing = sampleBooking("E-14", "mario.rossi@unisa.it");
        Collision professorCollision = new Collision(null, existing);

        BookingRequest request = BookingRequest.failure(requested, null, professorCollision);

        assertFalse(request.success());
        assertSame(requested, request.getAddedBooking());
        assertNull(request.getClassroomCollision());
        assertSame(professorCollision, request.getProfessorCollision());
        assertThrows(UnsupportedOperationException.class, request::apply);
    }

    @Test
    void testFailureBothCollisions() {
        Booking requested = sampleBooking("F-01", "mario.rossi@unisa.it");
        Booking otherClassBooking = sampleBooking("F-01", "anna.verdi@unisa.it");
        Booking otherProfBooking = sampleBooking("E-14", "mario.rossi@unisa.it");
        Collision classroomCollision = new Collision(otherClassBooking, null);
        Collision professorCollision = new Collision(null, otherProfBooking);

        BookingRequest request = BookingRequest.failure(requested, classroomCollision, professorCollision);

        assertFalse(request.success());
        assertSame(requested, request.getAddedBooking());
        assertSame(classroomCollision, request.getClassroomCollision());
        assertSame(professorCollision, request.getProfessorCollision());
        assertThrows(UnsupportedOperationException.class, request::apply);
    }

    @Test
    void testFailureRejectsInvalidArguments() {
        Booking requested = sampleBooking("F-01", "mario.rossi@unisa.it");
        Booking existing = sampleBooking("F-01", "anna.verdi@unisa.it");
        Collision collision = new Collision(existing, null);

        assertThrows(IllegalArgumentException.class, () -> BookingRequest.failure(null, collision, null));
        assertThrows(IllegalArgumentException.class, () -> BookingRequest.failure(requested, null, null));
    }
}
