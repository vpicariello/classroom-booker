package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.ApplyTask;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.Collision;
import com.github.vpicariello.model.booking.SingleBooking;
import com.github.vpicariello.model.time.BookingHour;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `NoOpAlternativeFinder`.
 * @author Flavia
 */
public class NoOpAlternativeFinderTest {

    //Valid weekday date (Monday) for test bookings (FI3.9).
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    private static final ApplyTask NO_OP_TASK = new ApplyTask() {
        @Override
        public void apply() {
        }
    };

    private static Booking createBooking(String classroomId, int startHour, int endHour) {
        return new SingleBooking(classroomId, "m.rossi@unisa.it", MONDAY, BookingHour.fromTime(startHour, 0), BookingHour.fromTime(endHour, 0), "Ingegneria del Software", ActivityType.LESSON);
    }

    //Classroom-only conflict case (FI3.15): NoOpAlternativeFinder always returns Optional.empty() (FI3.14).
    @Test
    public void testFindAlternativeReturnsEmptyForClassroomCollision() {
        NoOpAlternativeFinder finder = new NoOpAlternativeFinder();
        Booking requested = createBooking("F1", 9, 11);
        Booking existing = createBooking("F1", 9, 11);
        BookingRequest failed = BookingRequest.failure(requested, new Collision(existing, null), null);

        Optional<Alternative> result = finder.findAlternative(failed);
        //Verify that the returned Optional is non-null and empty (no alternative proposed, FI3.14).
        assertNotNull(result);
        assertFalse(result.isPresent());
    }

    //Professor-only and both-resource conflict cases (FI3.16): NoOpAlternativeFinder always returns Optional.empty() (FI3.14).
    @Test
    public void testFindAlternativeReturnsEmptyForProfessorAndBothCollisions() {
        NoOpAlternativeFinder finder = new NoOpAlternativeFinder();
        Booking requested = createBooking("F1", 9, 11);
        Booking existing = createBooking("F2", 9, 11);
        Collision collision = new Collision(existing, null);

        BookingRequest professorFailed = BookingRequest.failure(requested, null, collision);
        BookingRequest bothFailed = BookingRequest.failure(requested, collision, collision);

        assertFalse(finder.findAlternative(professorFailed).isPresent());
        assertFalse(finder.findAlternative(bothFailed).isPresent());
    }

    @Test
    public void testFindAlternativeRejectsNullOrSuccessfulRequest() {
        NoOpAlternativeFinder finder = new NoOpAlternativeFinder();

        try {
            finder.findAlternative(null);
            fail("Expected IllegalArgumentException for null request");
        } catch (IllegalArgumentException expected) {
        }

        BookingRequest successful = BookingRequest.success(createBooking("F1", 9, 11), NO_OP_TASK);
        try {
            finder.findAlternative(successful);
            fail("Expected IllegalArgumentException for successful request");
        } catch (IllegalArgumentException expected) {
        }
    }
}