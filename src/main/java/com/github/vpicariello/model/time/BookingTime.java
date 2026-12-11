package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * @brief Represents a booking timestamp at which a booking starts or ends.
 * <p>
 * Pairs a calendar {@link LocalDate} with an admitted {@link BookingHour}. Implements {@link Comparable}
 * providing natural chronological ordering (first by {@code date}, then by {@code hour}).
 *
 * @see BookingHour
 *
 *
 */
public class BookingTime implements Comparable<BookingTime> {

    /** @brief Calendar date of the booking timestamp. */
    private final LocalDate date;

    /** @brief Time-of-day slot ({@link BookingHour}) of the booking timestamp. */
    private final BookingHour hour;

    /**
     * @brief Creates a {@link BookingTime} from the specified date and booking hour.
     *
     * @param date Calendar date of the instant.
     * @param hour Admitted {@link BookingHour} of the instant.
     *
     * @pre {@code date != null} and {@code hour != null}.
     *
     */
    public BookingTime(LocalDate date, BookingHour hour) {
        if (date == null) {
            throw new NullPointerException("date cannot be null");
        }
        if (hour == null) {
            throw new NullPointerException("hour cannot be null");
        }
        this.date = date;
        this.hour = hour;
    }

    /**
     * @brief Returns the calendar date of this timestamp.
     *
     * @return The {@link LocalDate} component.
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * @brief Returns the booking hour of this timestamp.
     *
     * @return The {@link BookingHour} component.
     */
    public BookingHour getHour() {
        return hour;
    }

    /**
     * @brief Checks whether this timestamp strictly precedes {@code other} in chronological order.
     *
     * @param other {@link BookingTime} to compare against.
     * @return {@code true} if {@code this} is strictly earlier than {@code other}, {@code false} otherwise.
     *
     * @pre {@code other != null}.
     */
    public boolean isBefore(@NotNull BookingTime other) {
        return compareTo(other) < 0;
    }

    /**
     * @brief Checks whether this timestamp strictly follows {@code other} in chronological order.
     *
     * @param other {@link BookingTime} to compare against.
     * @return {@code true} if {@code this} is strictly later than {@code other}, {@code false} otherwise.
     *
     * @pre {@code other != null}.
     */
    public boolean isAfter(@NotNull BookingTime other) {
        return compareTo(other) > 0;
    }

    /**
     * @brief Checks whether this timestamp lies between {@code before} and {@code after}, endpoints included.
     *
     * @param before Lower bound timestamp (inclusive).
     * @param after  Upper bound timestamp (inclusive).
     * @return {@code true} if {@code before <= this <= after}, {@code false} otherwise.
     *
     * @pre {@code before != null} and {@code after != null}.
     */
    public boolean isBetween(@NotNull BookingTime before, @NotNull BookingTime after) {
        if (before == null) {
            throw new IllegalArgumentException("before cannot be null");
        }
        if (after == null) {
            throw new IllegalArgumentException("after cannot be null");
        }
        return !isBefore(before) && !isAfter(after);
    }

    /**
     * @brief Checks whether this timestamp falls on {@code date} with its hour between {@code before} and {@code after}.
     * <p>
     * Evaluates whether {@code this.date.equals(date)} and {@code hour.isBetween(before, after)} holds
     * (endpoints included).
     *
     * @param date   Target calendar date to match.
     * @param before Lower bound hour (inclusive).
     * @param after  Upper bound hour (inclusive).
     * @return {@code true} if the date matches and {@code before <= hour <= after}, {@code false} otherwise.
     *
     * @pre {@code date != null}, {@code before != null}, and {@code after != null}.
     */
    public boolean isBetween(@NotNull LocalDate date, @NotNull BookingHour before, @NotNull BookingHour after) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        if (before == null) {
            throw new IllegalArgumentException("before cannot be null");
        }
        if (after == null) {
            throw new IllegalArgumentException("after cannot be null");
        }
        return this.date.equals(date) && this.hour.isBetween(before, after);
    }

    /**
     * @brief Compares this timestamp with another in ascending chronological order.
     * <p>
     * Compares {@code date} first; if both timestamps share the same date, breaks ties using
     * {@link BookingHour#compareTo(BookingHour)}.
     *
     * @param other {@link BookingTime} to compare against.
     * @return Negative integer, zero, or positive integer if this timestamp precedes, matches,
     *         or follows {@code other}.
     *
     * @throws NullPointerException If {@code other} is {@code null}.
     */
    @Override
    public int compareTo(@NotNull BookingTime other) {
        if (other == null) {
            throw new IllegalArgumentException("other BookingTime cannot be null");
        }
        int dateComparison = this.date.compareTo(other.date);
        if (dateComparison != 0) {
            return dateComparison;
        }
        return this.hour.compareTo(other.hour);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BookingTime)) return false;
        BookingTime that = (BookingTime) o;
        return date.equals(that.date) && hour.equals(that.hour);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, hour);
    }

    @Override
    public String toString() {
        return date + " " + hour;
    }
}
