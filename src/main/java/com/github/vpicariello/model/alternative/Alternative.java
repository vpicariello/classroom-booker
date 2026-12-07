package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingRequest;

/**
 * @brief Represents a valid alternative proposed to resolve a conflicting
 * booking occurrence (FI3.15, FI3.16, FI3.18).
 * 
 * Immutable value object pairing the original conflicting booking and the valid
 * replacement `BookingRequest`
 * 
 * @par Invariant
 * `original != null`, `proposal != null` and `proposal.success() == true`;
 * all fields are immutable.
 * 
 * @author Flavia
 * @see AlternativeFinder
 * @see Booking
 * @see BookingRequest
 */
public class Alternative {

    /**
     * @brief Original booking occurrence that caused the conflict.
     */
    private final Booking original;

    /**
     * @brief Valid replacement booking request resolving the conflict (FI3.15,
     * FI3.16, FI3.19).
     */
    private final BookingRequest proposal;

    /**
     * @param original Original booking that caused the conflict.
     * @param proposal Valid replacement booking request (`proposal.success() ==
     *                 true`).
     * @brief Creates an alternative proposal for a conflicting booking.
     * @pre `original != null`, `proposal != null` and
     * `proposal.success() == true`.
     * @post `getOriginal()` and `getProposal()` return
     * the given arguments.
     */
    public Alternative(Booking original, BookingRequest proposal) {
        this.original = original;
        this.proposal = proposal;
    }

    /**
     * @return Original booking occurrence.
     * @brief Returns the original conflicting booking.
     */
    public Booking getOriginal() {
        return original;
    }

    /**
     * @return Valid replacement `BookingRequest`.
     * @brief Returns the proposed replacement booking request.
     */
    public BookingRequest getProposal() {
        return proposal;
    }
}
