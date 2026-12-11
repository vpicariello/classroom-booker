package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;
import java.time.DayOfWeek;
import java.util.Objects;

/**
 * @brief Represents a booking time interval delimited by a start and end {@link BookingTime} (FI3.8, FI3.9).
 * <p>
 * Models a valid time span {@code [start, end)} within a single working day (Monday through Friday),
 * enforcing chronological consistency ({@code start} before {@code end}) and providing overlap detection
 * against other intervals.
 *
 * @see BookingTime
 * @see BookingHour
 */
public class BookingTimeInterval {

    /** @brief Start timestamp of the booking interval. */
    private final BookingTime start;

    /** @brief End timestamp of the booking interval. */
    private final BookingTime end;

    /**
     * @brief Creates a {@link BookingTimeInterval} delimited by {@code start} and {@code end}.
     *
     * @param start Start timestamp of the interval.
     * @param end   End timestamp of the interval.
     *
     * @pre {@code start != null} and {@code end != null}; {@code start.isBefore(end)} (FI3.8); {@code start} and {@code end}
     *      must lie on the same calendar date and correspond to a weekday (Monday–Friday, FI3.9).
     *
     * @throws IllegalArgumentException If {@code start} is not strictly before {@code end} (FI3.8), if {@code start}
     *                                  and {@code end} belong to different days, or if the date is a weekend (FI3.9).
     */
    public BookingTimeInterval(BookingTime start, BookingTime end) {
        if (start == null) {
            throw new NullPointerException("start cannot be null");
        }
        if (end == null) {
            throw new NullPointerException("end cannot be null");
        }
        if (!start.getDate().equals(end.getDate())) {
            throw new IllegalArgumentException("Start and end must be on the same date");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Start must be strictly before end");
        }
        DayOfWeek day = start.getDate().getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException("Booking interval must be on a weekday (Monday-Friday)");
        }
        this.start = start;
        this.end = end;
    }

    /**
     * @brief Checks whether this interval strictly overlaps with {@code other}.
     * <p>
     * Two intervals {@code [start, end)} and {@code [other.start, other.end)} overlap if and only if
     * {@code start.isBefore(other.end) && other.start.isBefore(end)}. Adjacent intervals that touch
     * only at a boundary (e.g., {@code 8:00-9:00} and {@code 9:00-10:00}) do not overlap.
     *
     * @param other Other {@link BookingTimeInterval} to test for overlap.
     * @return {@code true} if the two intervals share a non-empty time span, {@code false} otherwise.
     * @throws IllegalArgumentException if {@code other} is {@code null}.
     *
     * @pre {@code other != null}.
     */
    public boolean overlaps(@NotNull BookingTimeInterval other) {
        if (other == null){
            throw new IllegalArgumentException("other BookingTimeInterval cannot be null");
        }
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }

    /**
     * @brief Returns the start timestamp of this booking interval.
     *
     * @return The {@link BookingTime} at which the interval begins.
     */
    public BookingTime getStart() {
        return start;
    }

    /**
     * @brief Returns the end timestamp of this booking interval.
     *
     * @return The {@link BookingTime} at which the interval ends.
     */
    public BookingTime getEnd() {
        return end;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof BookingTimeInterval)) {
            return false;
        }

        BookingTimeInterval that = (BookingTimeInterval) o;

        return start.equals(that.start) && end.equals(that.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    @Override
    public String toString() {
        return start.getDate() + " " + start.getHour() + "-" + end.getHour();
    }
}