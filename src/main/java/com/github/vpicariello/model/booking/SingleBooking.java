package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * @brief Represents an isolated, non-recurring classroom booking (ED1.3, FI3.3).
 *
 * Stores its own professor email, activity type, and activity description
 * directly, independently from any `BookingGroup`.
 *
 * @par Invariant
 * Inherits `Booking` invariants; `professorEmail` and `description` are
 * non-null and non-blank; `activityType` is non-null. All fields are immutable.
 *
 * @author Francesco
 * @see Booking
 * @see GroupedBooking
 * @see ActivityType
 */
public class SingleBooking extends Booking {

    /**
     * @brief Institutional email of the professor responsible for the booking.
     */
    private final String professorEmail;

    /**
     * @brief Descriptive title of the booked activity.
     */
    private final String description;

    /**
     * @brief Category of the booked activity.
     */
    private final ActivityType activityType;

    /**
     * @brief Creates a single, standalone classroom booking.
     *
     * @param classroomId    Identifier of the booked classroom.
     * @param professorEmail Institutional email of the responsible professor.
     * @param date           Calendar date of the booking (Monday-Friday, FI3.9).
     * @param start          Start hour of the booking (FI3.8).
     * @param end            End hour of the booking, strictly after `start` (FI3.6, FI3.8).
     * @param description    Descriptive title of the activity (ED1.3).
     * @param activityType   Type of activity (ED1.5).
     *
     * @pre `classroomId`, `professorEmail`, and `description` are non-null and
     *      non-blank; `date`, `start`, `end`, and `activityType` are non-null;
     *      `start` precedes `end` on a weekday.
     * @post A valid immutable `SingleBooking` is initialized with the given data.
     *
     * @throws IllegalArgumentException If any text field is blank or the time
     *                                  interval is invalid (FI3.6, FI3.9).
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
        this.professorEmail = professorEmail;
        this.description = description;
        this.activityType = activityType;
    }

    /**
     * @brief Returns the email of the professor responsible for this booking.
     *
     * @return Non-null institutional email.
     */
    @Override
    public @NotNull String getProfessorEmail() {
        return professorEmail;
    }

    /**
     * @brief Returns the type of activity scheduled in this booking.
     *
     * @return Non-null `ActivityType`.
     */
    @Override
    public @NotNull ActivityType getActivityType() {
        return activityType;
    }

    /**
     * @brief Returns the description of the booked activity.
     *
     * @return Non-null activity description.
     */
    @Override
    public @NotNull String getDescription() {
        return description;
    }
}
