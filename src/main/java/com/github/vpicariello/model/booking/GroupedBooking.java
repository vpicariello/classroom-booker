package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents a single booking occurrence belonging to a recurring {@code BookingGroup} (ED1.4, FI3.4-FI3.5).
 *
 * Delegates professor email, activity type, and activity description to its
 * owning {@code BookingGroup}, keeping shared series metadata consistent across all
 * occurrences while allowing each occurrence to have its own date, time slot,
 * and classroom (e.g., when an alternative classroom or slot is accepted in UC15).
 *
 * @par Invariant
 * Inherits {@code Booking} invariants; {@code group} is non-null and immutable.
 *
 * @author Francesco
 * @see Booking
 * @see BookingGroup
 */
public class GroupedBooking extends Booking {

    /**
     * Recurring booking series that owns this occurrence.
     */
    private final BookingGroup group;

    /**
     * Creates a booking occurrence belonging to the specified {@code BookingGroup}.
     *
     * @param group       Owning recurring booking group.
     * @param classroomId Identifier of the classroom booked for this occurrence.
     * @param date        Calendar date of this occurrence (Monday-Friday, FI3.9).
     * @param start       Start hour of this occurrence (FI3.8).
     * @param end         End hour of this occurrence, strictly after {@code start} (FI3.6, FI3.8).
     *
     * @pre {@code group != null}; {@code classroomId} is non-null and non-blank; {@code date},
     *      {@code start}, and {@code end} define a valid {@code BookingTimeInterval}.
     * @post {@code getGroup()} returns {@code group} and the occurrence stores its own
     *       {@code classroomId} and time interval.
     *
     * @throws IllegalArgumentException If {@code group} is null, {@code classroomId} is blank,
     *                                  or the time interval is invalid (FI3.6, FI3.9).
     */
    public GroupedBooking(
            @NotNull BookingGroup group,
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        super(classroomId, date, start, end);

        if (group == null) {
            throw new IllegalArgumentException("group must not be null.");
        }

        this.group = group;
    }

    /**
     * Returns the recurring series to which this occurrence belongs.
     *
     * @return Non-null owning {@code BookingGroup}.
     */
    public @NotNull BookingGroup getGroup() {
        return group;
    }

    /**
     * Returns the professor's email inherited from the owning group.
     *
     * @return Non-null institutional email.
     */
    @Override
    public @NotNull String getProfessorEmail() {
        return group.getProfessorEmail();
    }

    /**
     * Returns the activity type inherited from the owning group.
     *
     * @return Non-null {@code ActivityType}.
     */
    @Override
    public @NotNull ActivityType getActivityType() {
        return group.getActivityType();
    }

    /**
     * Returns the activity description inherited from the owning group.
     *
     * @return Non-null activity description.
     */
    @Override
    public @NotNull String getDescription() {
        return group.getDescription();
    }

    /**
     * Checks value equality between this grouped booking occurrence and another object.
     *
     * @param o Object to compare against.
     * @return {@code true} if {@code o} is a {@code GroupedBooking} with identical
     *         classroom, period, professor email, description, and activity type.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GroupedBooking)) {
            return false;
        }

        GroupedBooking that = (GroupedBooking) o;
        return getClassroomId().equals(that.getClassroomId())
                && getPeriod().equals(that.getPeriod())
                && getProfessorEmail().equals(that.getProfessorEmail())
                && getDescription().equals(that.getDescription())
                && getActivityType() == that.getActivityType();
    }

    /**
     * Returns a hash code consistent with {@code equals(Object)}.
     *
     * @return Hash code computed from this occurrence's immutable booking fields.
     */
    @Override
    public int hashCode() {
        return Objects.hash(
                getClassroomId(),
                getPeriod(),
                getProfessorEmail(),
                getDescription(),
                getActivityType()
        );
    }
}
