package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.CollisionType;

/**
 * @brief Represents a valid alternative proposed to resolve a conflicting
 * booking occurrence (FI3.15, FI3.16, FI3.18).
 *
 * Immutable value object pairing the original conflicting booking, the valid
 * replacement `BookingRequest`, and the resolved `CollisionType` (`CLASSROOM`,
 * `PROFESSOR`, or `BOTH`).
 *
 * @par Invariant 
 * `original != null`, `proposal != null`, `collisionType !=
 * null`, and `proposal.success() == true`; all fields are immutable.
 *
 * @author Flavia
 * @see AlternativeFinder
 * @see Booking
 * @see BookingRequest
 * @see CollisionType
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
     * @brief Type of collision (`CLASSROOM`, `PROFESSOR`, or `BOTH`) resolved
     * by this alternative.
     */
    private final CollisionType collisionType;

    /**
     * @brief Creates an alternative proposal for a conflicting booking.
     * @param original Original booking that caused the conflict.
     * @param proposal Valid replacement booking request (`proposal.success() ==
     * true`).
     * @param collisionType Type of collision resolved by this alternative.
     * @pre `original != null`, `proposal != null`, `collisionType != null`, and
     * `proposal.success() == true`.
     * @post `getOriginal()`, `getProposal()`, and `getCollisionType()` return
     * the given arguments.
     */
    public Alternative(Booking original, BookingRequest proposal, CollisionType collisionType) {
        this.original = original;
        this.proposal = proposal;
        this.collisionType = collisionType;
    }

    /**
     * @brief Returns the original conflicting booking.
     * @return Original booking occurrence.
     */
    public Booking getOriginal() {
        return original;
    }

    /**
     * @brief Returns the proposed replacement booking request.
     * @return Valid replacement `BookingRequest`.
     */
    public BookingRequest getProposal() {
        return proposal;
    }

    /**
     * @brief Returns the collision type resolved by this alternative.
     * @return Resolved `CollisionType` (`CLASSROOM`, `PROFESSOR`, or `BOTH`).
     */
    public CollisionType getCollisionType() {
        return collisionType;
    }
}
