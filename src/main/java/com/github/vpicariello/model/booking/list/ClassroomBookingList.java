package com.github.vpicariello.model.booking.list;

import com.github.vpicariello.model.booking.CollisionType;
import org.jetbrains.annotations.NotNull;

/**
 * @brief Concrete `BookingList` tracking bookings assigned to a single classroom (FI3.11).
 *
 * Specializes `BookingList` so that any detected time overlap is reported with
 * `CollisionType.CLASSROOM`.
 *
 * @author Francesco
 * @see BookingList
 * @see CollisionType
 */
public class ClassroomBookingList extends BookingList {

    /**
     * @brief Creates an empty booking list for a classroom.
     *
     * @post `size() == 0`.
     */
    public ClassroomBookingList() {
        super();
    }

    /**
     * @brief Returns `CollisionType.CLASSROOM` for conflicts detected in this list.
     *
     * @return Always `CollisionType.CLASSROOM`.
     */
    @Override
    protected @NotNull CollisionType getCollisionType() {
        return CollisionType.CLASSROOM;
    }
}
