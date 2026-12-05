package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * @brief Abstract base class representing a classroom booking (ED1.3, FI3.3-FI3.4).
 *
 * Holds the data common to every booking: the identifier of the booked classroom
 * and the time interval `period`. References to classroom and professor are
 * stored exclusively by key (`classroomId` and `professorEmail`) to avoid
 * coupling `model.booking` to `model.classroom` and `model.professor`.
 *
 * @par Invariant
 * `classroomId` is non-null and non-blank; `period` is non-null and represents
 * a valid single-weekday interval within `[08:00, 20:00]` (FI3.6, FI3.8, FI3.9).
 * All attributes of a `Booking` are immutable after construction.
 *
 * @author Francesco
 * @see SingleBooking
 * @see GroupedBooking
 * @see BookingTimeInterval
 */
public abstract class Booking {

    /**
     * @brief Identifier of the booked classroom.
     */
    private final String classroomId;

    /**
     * @brief Valid single-day time interval during which the booking takes place.
     */
    private final BookingTimeInterval period;

    /**
     * @brief Creates a booking for the specified classroom, date, and hour bounds.
     *
     * @param classroomId Identifier of the booked classroom.
     * @param date        Calendar date of the booking (Monday-Friday, FI3.9).
     * @param start       Start hour of the booking (FI3.8).
     * @param end         End hour of the booking, strictly after `start` (FI3.6, FI3.8).
     *
     * @pre `classroomId` is non-null and non-blank; `date`, `start`, and `end`
     *      are non-null and define a valid `BookingTimeInterval`.
     * @post `getClassroomId()` equals `classroomId` and `getPeriod()` spans
     *       `[BookingTime(date, start), BookingTime(date, end))`.
     *
     * @throws IllegalArgumentException If `classroomId` is blank or the resulting
     *                                  time interval is invalid (FI3.6, FI3.9).
     */
    public Booking(
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        this.classroomId = classroomId;
        this.period = new BookingTimeInterval(new BookingTime(date, start), new BookingTime(date, end));
    }

    /**
     * @brief Checks whether this booking's time interval overlaps with `interval`.
     *
     * Adjacent intervals sharing only an endpoint do not overlap.
     *
     * @param interval Time interval to test for overlap.
     * @return `true` if `period` strictly overlaps with `interval`, `false` otherwise.
     *
     * @pre `interval != null`.
     * @post The booking state is unchanged.
     */
    public boolean overlaps(@NotNull BookingTimeInterval interval) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this booking conflicts with another booking (FI3.11, FI3.12).
     *
     * Two bookings conflict if their time intervals strictly overlap and they
     * share either the same classroom (case-insensitive) or the same professor
     * (case-insensitive).
     *
     * @param booking Other booking to test for conflict.
     * @return `true` if the two bookings overlap in time and share classroom or
     *         professor, `false` otherwise.
     *
     * @pre `booking != null`.
     * @post The booking state is unchanged.
     */
    public boolean overlaps(@NotNull Booking booking) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the email identifying the professor responsible for this booking (ED1.3).
     *
     * @return Non-null institutional email of the professor.
     */
    public abstract @NotNull String getProfessorEmail();

    /**
     * @brief Returns the type of activity scheduled in this booking (ED1.3, ED1.5).
     *
     * @return Non-null `ActivityType`.
     */
    public abstract @NotNull ActivityType getActivityType();

    /**
     * @brief Returns the descriptive title of the activity (ED1.3).
     *
     * @return Non-null activity description (e.g., course or seminar title).
     */
    public abstract @NotNull String getDescription();

    /**
     * @brief Returns the time interval of this booking.
     *
     * @return Non-null `BookingTimeInterval`.
     */
    public @NotNull BookingTimeInterval getPeriod() {
        return period;
    }

    /**
     * @brief Returns the calendar date of this booking.
     *
     * @return Non-null `LocalDate` on which the booking occurs.
     */
    public @NotNull LocalDate getDate() {
        return period.getStart().getDate();
    }

    /**
     * @brief Returns the start timestamp of this booking.
     *
     * @return Non-null start `BookingTime`.
     */
    public @NotNull BookingTime getStart() {
        return period.getStart();
    }

    /**
     * @brief Returns the end timestamp of this booking.
     *
     * @return Non-null end `BookingTime`.
     */
    public @NotNull BookingTime getEnd() {
        return period.getEnd();
    }

    /**
     * @brief Returns the identifier of the booked classroom (ED1.3).
     *
     * @return Non-null classroom identifier.
     */
    public @NotNull String getClassroomId() {
        return classroomId;
    }
}
