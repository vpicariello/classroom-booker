package com.github.vpicariello.model.booking.list;

import com.github.vpicariello.model.booking.CollisionType;
import org.jetbrains.annotations.NotNull;

/**
 * @brief Concrete `BookingList` tracking bookings assigned to a single professor (FI3.12).
 *
 * Specializes `BookingList` so that any detected time overlap is reported with
 * `CollisionType.PROFESSOR`.
 *
 * @author Francesco
 * @see BookingList
 * @see CollisionType
 */
public class ProfessorBookingList extends BookingList {

    /**
     * @brief Creates an empty booking list for a professor.
     *
     * @post `size() == 0`.
     */
    public ProfessorBookingList() {
        super();
    }

    /**
     * @brief Returns `CollisionType.PROFESSOR` for conflicts detected in this list.
     *
     * @return Always `CollisionType.PROFESSOR`.
     */
    @Override
    protected @NotNull CollisionType getCollisionType() {
        return CollisionType.PROFESSOR;
    }
}
