package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.Nullable;

/**
 * Represents a collision that happened when creating a booking request.
 * This class holds a reference to the bookings before and after the booking that conflicted.
 * A collision check which one conflicted, check for overlaps with {@code Booking.overlaps(Booking)}.
 */
public class Collision {

    private final Booking before;
    private final Booking after;

    /**
     * Creates a new collision.
     *
     * @pre either {@code before} or {@code after} are not null
     *
     * @param before the booking before
     * @param after the booking after
     */
    public Collision(@Nullable Booking before, @Nullable Booking after) {
        if (before == null && after == null) {
            throw new IllegalArgumentException("At least one between before and after must be not null.");
        }

        this.before = before;
        this.after = after;
    }

    /**
     * Returns the booking before the one that collided.
     *
     * @return the booking before
     */
    @Nullable
    public Booking getBefore() {
        return before;
    }


    /**
     * Returns the booking after the one that collided.
     *
     * @return the booking after
     */
    @Nullable
    public Booking getAfter() {
        return after;
    }
}
