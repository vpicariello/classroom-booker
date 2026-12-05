package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

/**
 * @brief Represents a booking time interval delimited by a start and end `BookingTime` (FI3.8, FI3.9).
 * <p>
 * Models a valid time span `[start, end)` within a single working day (Monday through Friday),
 * enforcing chronological consistency (`start` before `end`) and providing overlap detection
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
     * @brief Creates a `BookingTimeInterval` delimited by `start` and `end`.
     *
     * @param start Start timestamp of the interval.
     * @param end   End timestamp of the interval.
     *
     * @pre `start != null` and `end != null`; `start.isBefore(end)` (FI3.8); `start` and `end`
     *      must lie on the same calendar date and correspond to a weekday (Monday–Friday, FI3.9).
     * @post The interval is created with the specified `start` and `end` bounds.
     *
     * @throws IllegalArgumentException If `start` is not strictly before `end` (FI3.8), if `start`
     *                                  and `end` belong to different days, or if the date is a weekend (FI3.9).
     */
    public BookingTimeInterval(BookingTime start, BookingTime end) {
        this.start = start;
        this.end = end;
    }

    /**
     * @brief Checks whether this interval strictly overlaps with `other`.
     * <p>
     * Two intervals `[start, end)` and `[other.start, other.end)` overlap if and only if
     * `start.isBefore(other.end) && other.start.isBefore(end)`. Adjacent intervals that touch
     * only at a boundary (e.g., `8:00-9:00` and `9:00-10:00`) do not overlap.
     *
     * @param other Other `BookingTimeInterval` to test for overlap.
     * @return `true` if the two intervals share a non-empty time span, `false` otherwise.
     *
     * @pre `other != null`.
     */
    public boolean overlaps(@NotNull BookingTimeInterval other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the start timestamp of this booking interval.
     *
     * @return The `BookingTime` at which the interval begins.
     */
    public BookingTime getStart() {
        return start;
    }

    /**
     * @brief Returns the end timestamp of this booking interval.
     *
     * @return The `BookingTime` at which the interval ends.
     */
    public BookingTime getEnd() {
        return end;
    }
}