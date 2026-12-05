package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * @brief Represents a booking timestamp at which a booking starts or ends.
 * <p>
 * Pairs a calendar `LocalDate` with an admitted `BookingHour`. Implements `Comparable`
 * providing natural chronological ordering (first by `date`, then by `hour`).
 *
 * @see BookingHour
 *
 *
 */
public class BookingTime implements Comparable<BookingTime> {

    /** @brief Calendar date of the booking timestamp. */
    private final LocalDate date;

    /** @brief Time-of-day slot (`BookingHour`) of the booking timestamp. */
    private final BookingHour hour;

    /**
     * @brief Creates a `BookingTime` from the specified date and booking hour.
     *
     * @param date Calendar date of the instant.
     * @param hour Admitted `BookingHour` of the instant.
     *
     * @pre `date != null` and `hour != null`.
     * @post The `BookingTime` stores the supplied `date` and `hour`.
     */
    public BookingTime(LocalDate date, BookingHour hour) {
        this.date = date;
        this.hour = hour;
    }

    /**
     * @brief Returns the calendar date of this timestamp.
     *
     * @return The `LocalDate` component.
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * @brief Returns the booking hour of this timestamp.
     *
     * @return The `BookingHour` component.
     */
    public BookingHour getHour() {
        return hour;
    }

    /**
     * @brief Checks whether this timestamp strictly precedes `other` in chronological order.
     *
     * @param other `BookingTime` to compare against.
     * @return `true` if `this` is strictly earlier than `other`, `false` otherwise.
     *
     * @pre `other != null`.
     */
    public boolean isBefore(@NotNull BookingTime other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this timestamp strictly follows `other` in chronological order.
     *
     * @param other `BookingTime` to compare against.
     * @return `true` if `this` is strictly later than `other`, `false` otherwise.
     *
     * @pre `other != null`.
     */
    public boolean isAfter(@NotNull BookingTime other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this timestamp lies between `before` and `after`, endpoints included.
     *
     * @param before Lower bound timestamp (inclusive).
     * @param after  Upper bound timestamp (inclusive).
     * @return `true` if `before <= this <= after`, `false` otherwise.
     *
     * @pre `before != null` and `after != null`.
     */
    public boolean isBetween(@NotNull BookingTime before, @NotNull BookingTime after) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this timestamp falls on `date` with its hour between `before` and `after`.
     * <p>
     * Evaluates whether `this.date.equals(date)` and `hour.isBetween(before, after)` holds
     * (endpoints included).
     *
     * @param date   Target calendar date to match.
     * @param before Lower bound hour (inclusive).
     * @param after  Upper bound hour (inclusive).
     * @return `true` if the date matches and `before <= hour <= after`, `false` otherwise.
     *
     * @pre `date != null`, `before != null`, and `after != null`.
     */
    public boolean isBetween(@NotNull LocalDate date, @NotNull BookingHour before, @NotNull BookingHour after) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Compares this timestamp with another in ascending chronological order.
     * <p>
     * Compares `date` first; if both timestamps share the same date, breaks ties using
     * `BookingHour#compareTo(BookingHour)`.
     *
     * @param other `BookingTime` to compare against.
     * @return Negative integer, zero, or positive integer if this timestamp precedes, matches,
     *         or follows `other`.
     *
     * @throws NullPointerException If `other` is `null`.
     */
    @Override
    public int compareTo(@NotNull BookingTime other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }
}
