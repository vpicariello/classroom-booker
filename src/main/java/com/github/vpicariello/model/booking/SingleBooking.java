package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents an isolated, non-recurring classroom booking (ED1.3, FI3.3).
 *
 * Stores its own professor email, activity type, and activity description
 * directly, independently from any {@code BookingGroup}.
 *
 * @par Invariant
 * Inherits {@code Booking} invariants; {@code professorEmail} and {@code description} are
 * non-null and non-blank; {@code activityType} is non-null. All fields are immutable.
 *
 * @author Francesco
 * @see Booking
 * @see GroupedBooking
 * @see ActivityType
 */
public class SingleBooking extends Booking {

    /**
     * Institutional email of the professor responsible for the booking.
     */
    private final String professorEmail;

    /**
     * Descriptive title of the booked activity.
     */
    private final String description;

    /**
     * Category of the booked activity.
     */
    private final ActivityType activityType;

    /**
     * Creates a single, standalone classroom booking.
     *
     * @param classroomId    Identifier of the booked classroom.
     * @param professorEmail Institutional email of the responsible professor.
     * @param date           Calendar date of the booking (Monday-Friday, FI3.9).
     * @param start          Start hour of the booking (FI3.8).
     * @param end            End hour of the booking, strictly after {@code start} (FI3.6, FI3.8).
     * @param description    Descriptive title of the activity (ED1.3).
     * @param activityType   Type of activity (ED1.5).
     *
     * @pre {@code classroomId}, {@code professorEmail}, and {@code description} are non-null and
     *      non-blank; {@code date}, {@code start}, {@code end}, and {@code activityType} are non-null;
     *      {@code start} precedes {@code end} on a weekday.
     * @post A valid immutable {@code SingleBooking} is initialized with the given data.
     *
     * @throws IllegalArgumentException If any text field is null or blank, {@code activityType}
     *                                  is null, or the time interval is invalid (FI3.6, FI3.9).
     */
    public SingleBooking(
            @NotNull String classroomId,
            @NotNull String professorEmail,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end,
            @NotNull String description,
            @NotNull ActivityType activityType
    ) {
        super(classroomId, date, start, end);

        if (professorEmail == null || professorEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("professorEmail must not be null or blank.");
        }

        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("description must not be null or blank.");
        }

        if (activityType == null) {
            throw new IllegalArgumentException("activityType must not be null.");
        }

        this.professorEmail = professorEmail;
        this.description = description;
        this.activityType = activityType;
    }

    /**
     * Returns the email of the professor responsible for this booking.
     *
     * @return Non-null institutional email.
     */
    @Override
    public @NotNull String getProfessorEmail() {
        return professorEmail;
    }

    /**
     * Returns the type of activity scheduled in this booking.
     *
     * @return Non-null {@code ActivityType}.
     */
    @Override
    public @NotNull ActivityType getActivityType() {
        return activityType;
    }

    /**
     * Returns the description of the booked activity.
     *
     * @return Non-null activity description.
     */
    @Override
    public @NotNull String getDescription() {
        return description;
    }

    /**
     * Checks value equality between this single booking and another object.
     *
     * @param o Object to compare against.
     * @return {@code true} if {@code o} is a {@code SingleBooking} with identical
     *         classroom, period, professor email, description, and activity type.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SingleBooking)) {
            return false;
        }

        SingleBooking that = (SingleBooking) o;
        return getClassroomId().equals(that.getClassroomId())
                && getPeriod().equals(that.getPeriod())
                && professorEmail.equals(that.professorEmail)
                && description.equals(that.description)
                && activityType == that.activityType;
    }

    /**
     * Returns a hash code consistent with {@code equals(Object)}.
     *
     * @return Hash code computed from all immutable booking fields.
     */
    @Override
    public int hashCode() {
        return Objects.hash(getClassroomId(), getPeriod(), professorEmail, description, activityType);
    }
}
