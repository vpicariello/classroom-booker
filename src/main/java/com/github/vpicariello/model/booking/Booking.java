package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * Abstract base class representing a classroom booking (ED1.3, FI3.3-FI3.4).
 *
 * Holds the data common to every booking: the identifier of the booked classroom
 * and the time interval {@code period}. References to classroom and professor are
 * stored exclusively by key ({@code classroomId} and {@code professorEmail}) to avoid
 * coupling {@code model.booking} to {@code model.classroom} and {@code model.professor}.
 *
 * @par Invariant
 * {@code classroomId} is non-null and non-blank; {@code period} is non-null and represents
 * a valid single-weekday interval within {@code [08:00, 20:00]} (FI3.6, FI3.8, FI3.9).
 * All attributes of a {@code Booking} are immutable after construction.
 *
 * @author Francesco
 * @see SingleBooking
 * @see GroupedBooking
 * @see BookingTimeInterval
 */
public abstract class Booking {

    /**
     * Identifier of the booked classroom.
     */
    private final String classroomId;

    /**
     * Valid single-day time interval during which the booking takes place.
     */
    private final BookingTimeInterval period;

    /**
     * Creates a booking for the specified classroom, date, and hour bounds.
     *
     * @param classroomId Identifier of the booked classroom.
     * @param date        Calendar date of the booking (Monday-Friday, FI3.9).
     * @param start       Start hour of the booking (FI3.8).
     * @param end         End hour of the booking, strictly after {@code start} (FI3.6, FI3.8).
     *
     * @pre {@code classroomId} is non-null and non-blank; {@code date}, {@code start}, and {@code end}
     *      are non-null and define a valid {@code BookingTimeInterval}.
     * @post {@code getClassroomId()} equals {@code classroomId} and {@code getPeriod()} spans
     *       {@code [BookingTime(date, start), BookingTime(date, end))}.
     *
     * @throws IllegalArgumentException If {@code classroomId} is blank or the resulting
     *                                  time interval is invalid (FI3.6, FI3.9).
     */
    public Booking(
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be null or blank.");
        }

        this.classroomId = classroomId;
        this.period = new BookingTimeInterval(new BookingTime(date, start), new BookingTime(date, end));
    }

    /**
     * Checks whether this booking's time interval overlaps with {@code interval}.
     *
     * Adjacent intervals sharing only an endpoint do not overlap.
     *
     * @param interval Time interval to test for overlap.
     * @return {@code true} if {@code period} strictly overlaps with {@code interval}, {@code false} otherwise.
     *
     * @pre {@code interval != null}.
     * @post The booking state is unchanged.
     */
    public boolean overlaps(@NotNull BookingTimeInterval interval) {
        if (interval == null) {
            throw new IllegalArgumentException("interval must not be null.");
        }

        return period.overlaps(interval);
    }

    /**
     * Checks whether this booking conflicts with another booking (FI3.11, FI3.12).
     *
     * Two bookings conflict if their time intervals strictly overlap and they
     * share either the same classroom (case-insensitive) or the same professor
     * (case-insensitive).
     *
     * @param booking Other booking to test for conflict.
     * @return {@code true} if the two bookings overlap in time and share classroom or
     *         professor, {@code false} otherwise.
     *
     * @pre {@code booking != null}.
     * @post The booking state is unchanged.
     */
    public boolean overlaps(@NotNull Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        if (!overlaps(booking.getPeriod())) {
            return false;
        }

        return classroomId.equalsIgnoreCase(booking.getClassroomId())
                || getProfessorEmail().equalsIgnoreCase(booking.getProfessorEmail());
    }

    /**
     * Returns the email identifying the professor responsible for this booking (ED1.3).
     *
     * @return Non-null institutional email of the professor.
     */
    public abstract @NotNull String getProfessorEmail();

    /**
     * Returns the type of activity scheduled in this booking (ED1.3, ED1.5).
     *
     * @return Non-null {@code ActivityType}.
     */
    public abstract @NotNull ActivityType getActivityType();

    /**
     * Returns the descriptive title of the activity (ED1.3).
     *
     * @return Non-null activity description (e.g., course or seminar title).
     */
    public abstract @NotNull String getDescription();

    /**
     * Returns the time interval of this booking.
     *
     * @return Non-null {@code BookingTimeInterval}.
     */
    public @NotNull BookingTimeInterval getPeriod() {
        return period;
    }

    /**
     * Returns the calendar date of this booking.
     *
     * @return Non-null {@code LocalDate} on which the booking occurs.
     */
    public @NotNull LocalDate getDate() {
        return period.getStart().getDate();
    }

    /**
     * Returns the start timestamp of this booking.
     *
     * @return Non-null start {@code BookingTime}.
     */
    public @NotNull BookingTime getStart() {
        return period.getStart();
    }

    /**
     * Returns the end timestamp of this booking.
     *
     * @return Non-null end {@code BookingTime}.
     */
    public @NotNull BookingTime getEnd() {
        return period.getEnd();
    }

    /**
     * Returns the identifier of the booked classroom (ED1.3).
     *
     * @return Non-null classroom identifier.
     */
    public @NotNull String getClassroomId() {
        return classroomId;
    }
}
