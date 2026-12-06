package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * @brief Represents a single booking occurrence belonging to a recurring `BookingGroup` (ED1.4, FI3.4-FI3.5).
 *
 * Delegates professor email, activity type, and activity description to its
 * owning `BookingGroup`, keeping shared series metadata consistent across all
 * occurrences while allowing each occurrence to have its own date, time slot,
 * and classroom (e.g., when an alternative classroom or slot is accepted in UC15).
 *
 * @par Invariant
 * Inherits `Booking` invariants; `group` is non-null and immutable.
 *
 * @author Francesco
 * @see Booking
 * @see BookingGroup
 */
public class GroupedBooking extends Booking {

    /**
     * @brief Recurring booking series that owns this occurrence.
     */
    private final BookingGroup group;

    /**
     * @brief Creates a booking occurrence belonging to the specified `BookingGroup`.
     *
     * @param group       Owning recurring booking group.
     * @param classroomId Identifier of the classroom booked for this occurrence.
     * @param date        Calendar date of this occurrence (Monday-Friday, FI3.9).
     * @param start       Start hour of this occurrence (FI3.8).
     * @param end         End hour of this occurrence, strictly after `start` (FI3.6, FI3.8).
     *
     * @pre `group != null`; `classroomId` is non-null and non-blank; `date`,
     *      `start`, and `end` define a valid `BookingTimeInterval`.
     * @post `getGroup()` returns `group` and the occurrence stores its own
     *       `classroomId` and time interval.
     *
     * @throws IllegalArgumentException If `classroomId` is blank or the time
     *                                  interval is invalid (FI3.6, FI3.9).
     */
    public GroupedBooking(
            @NotNull BookingGroup group,
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        super(classroomId, date, start, end);
        this.group = group;
    }

    /**
     * @brief Returns the recurring series to which this occurrence belongs.
     *
     * @return Non-null owning `BookingGroup`.
     */
    public @NotNull BookingGroup getGroup() {
        return group;
    }

    /**
     * @brief Returns the professor's email inherited from the owning group.
     *
     * @return Non-null institutional email.
     */
    @Override
    public @NotNull String getProfessorEmail() {
        return group.getProfessorEmail();
    }

    /**
     * @brief Returns the activity type inherited from the owning group.
     *
     * @return Non-null `ActivityType`.
     */
    @Override
    public @NotNull ActivityType getActivityType() {
        return group.getActivityType();
    }

    /**
     * @brief Returns the activity description inherited from the owning group.
     *
     * @return Non-null activity description.
     */
    @Override
    public @NotNull String getDescription() {
        return group.getDescription();
    }
}
