package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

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
     *
     * @pre {@code other != null}.
     */
    public boolean overlaps(@NotNull BookingTimeInterval other) {
        throw new UnsupportedOperationException("Not yet implemented");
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
}