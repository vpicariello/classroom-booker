package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.ApplyTask;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.Collision;
import com.github.vpicariello.model.booking.SingleBooking;
import com.github.vpicariello.model.time.BookingHour;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `Alternative`.
 * @author Flavia
 */
public class AlternativeTest {

    //Valid weekday date (Monday) for test bookings (FI3.9).
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    //Empty deferred action used to build successful BookingRequest instances in tests.
    private static final ApplyTask NO_OP_TASK = new ApplyTask() {
        @Override
        public void apply() {
        }
    };

    private static Booking createBooking(String classroomId, int startHour, int endHour) {
        return new SingleBooking(classroomId, "m.rossi@unisa.it", MONDAY, BookingHour.fromTime(startHour, 0), BookingHour.fromTime(endHour, 0), "Ingegneria del Software", ActivityType.LESSON);
    }

    @Test
    public void testConstructorStoresOriginalAndProposal() {
        Booking original = createBooking("F1", 9, 11);
        Booking replacement = createBooking("F2", 9, 11);
        //Simulate a valid BookingRequest directly to test Alternative in isolation from BookingHandler.
        BookingRequest proposal = BookingRequest.success(replacement, NO_OP_TASK);

        Alternative alternative = new Alternative(original, proposal);

        assertEquals(original, alternative.getOriginal());
        assertEquals(proposal, alternative.getProposal());
        assertTrue(alternative.getProposal().success());
    }

    @Test
    public void testConstructorRejectsNullOriginal() {
        BookingRequest proposal = BookingRequest.success(createBooking("F2", 9, 11), NO_OP_TASK);

        try {
            new Alternative(null, proposal);
            fail("Expected IllegalArgumentException for null original booking");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testConstructorRejectsNullProposal() {
        Booking original = createBooking("F1", 9, 11);

        try {
            new Alternative(original, null);
            fail("Expected IllegalArgumentException for null proposal");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testConstructorRejectsFailedProposal() {
        Booking original = createBooking("F1", 9, 11);
        Booking existing = createBooking("F1", 9, 11);
        //Simulate a single-booking conflict (before = existing, after = null) directly via failure() in isolation from BookingHandler.
        BookingRequest failedProposal = BookingRequest.failure(original, new Collision(existing, null), null);

        //Alternative invariant requires proposal.success() == true (FI3.15-FI3.19).
        try {
            new Alternative(original, failedProposal);
            fail("Expected IllegalArgumentException for failed proposal");
        } catch (IllegalArgumentException expected) {
        }
    }
}