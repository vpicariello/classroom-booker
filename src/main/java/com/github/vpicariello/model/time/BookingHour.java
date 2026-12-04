package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * @brief Represents an admitted booking hour at which a classroom booking can start or end (FI3.8).
 * <p>
 * Valid booking hours span from `08:00` (`START_HOUR`) to `20:00` (`END_HOUR`) in steps
 * of `15` minutes (`MINUTES_INCREMENT`). Objects of this class cannot be instantiated directly
 * from outside (`BookingHour(int, int)` is private); pre-created instances are exposed
 * in the read-only list `HOURS` and retrieved through static factory and search methods
 * such as `fromString(String)`, `fromTime(int, int)`, and `allMatching(String)`.
 * <p>
 * The natural ordering of the class is strictly chronological in ascending order
 * (e.g., `8:00` comes before `9:00`).
 */
public class BookingHour implements Comparable<BookingHour> {

    /** @brief First hour of the day at which a booking can start. */
    public static final int START_HOUR = 8;

    /** @brief Last hour of the day at which a booking can end (`20:00`). */
    public static final int END_HOUR = 20;

    /** @brief Granularity in minutes between consecutive valid booking hours. */
    public static final int MINUTES_INCREMENT = 15;

    /** @brief Unmodifiable list of all valid booking hours in chronological order. */
    public static final List<BookingHour> HOURS = Collections.unmodifiableList(new ArrayList<>());

    /** @brief Auto-incrementing counter assigning chronological indices during static setup. */
    private static int currentIndex = 0;

    /** @brief Position index of this hour inside `HOURS`, used for chronological comparisons. */
    private final int index;

    /** @brief Formatted string representation of the hour (e.g., `"8:15"`). */
    private final String display;

    /**
     * @brief Creates a new `BookingHour` instance for the specified hour and minute.
     *
     * @note Private constructor intended exclusively for populating `HOURS` once at class loading.
     *
     * @param hour   Hour of the day (`START_HOUR`..`END_HOUR`).
     * @param minute Minute of the hour (multiple of `MINUTES_INCREMENT`).
     *
     * @pre `hour` and `minute` denote a valid slot within `[START_HOUR:00, END_HOUR:00]`.
     * @post The hour is assigned its formatted `display` label and monotonic `index`.
     */
    private BookingHour(int hour, int minute) {
        String minuteFormat = String.format("%02d", minute);
        this.display = hour + ":" + minuteFormat;
        this.index = currentIndex++;
    }

    /**
     * @brief Returns an `Iterator` over all valid `BookingHour`s matching the input prefix in ascending order.
     *
     * A `BookingHour` matches if its `display` string starts with `string` (including
     * matching without a colon where supported).
     *
     * @param string Prefix string to match against valid booking hours.
     * @return An `Iterator` yielding matching `BookingHour` instances in chronological order.
     *
     * @pre `string != null`.
     * @post The returned iterator traverses matching elements without altering `HOURS`.
     */
    public static Iterator<BookingHour> allMatching(@NotNull String string) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the `BookingHour` matching the exact formatted string (e.g., `"8:15"`).
     *
     * @param string Formatted hour string to parse.
     * @return The corresponding `BookingHour` instance from `HOURS`.
     *
     * @pre `string` is non-null and matches a valid formatted slot in `HOURS`.
     * @post A non-null `BookingHour` whose `getDisplay()` equals `string` is returned.
     *
     * @throws IllegalArgumentException If `string` does not match any valid booking hour.
     */
    public static BookingHour fromString(@NotNull String string) throws IllegalArgumentException {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the `BookingHour` corresponding to the given `hour` and `minute`.
     *
     * @param hour   Hour of the day.
     * @param minute Minute of the hour.
     * @return The `BookingHour` instance in `HOURS` at `indexFromTime(hour, minute)`.
     *
     * @pre `hour` is in `[START_HOUR, END_HOUR]`, `minute` is in `[0, 59]`, `minute % MINUTES_INCREMENT == 0`,
     *      and if `hour == END_HOUR` then `minute == 0`.
     * @post Returns the corresponding singleton `BookingHour` from `HOURS`.
     *
     * @throws IllegalArgumentException If `hour` or `minute` is out of bounds (including e.g. `20:15`)
     *                                  or `minute` is not a valid multiple of `MINUTES_INCREMENT`.
     */
    public static BookingHour fromTime(int hour, int minute) throws IllegalArgumentException {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Computes the index inside `HOURS` corresponding to the given `hour` and `minute`.
     *
     * @param hour   Hour of the day.
     * @param minute Minute of the hour.
     * @return Zero-based index of the corresponding entry in `HOURS`.
     *
     * @pre `hour` is in `[START_HOUR, END_HOUR]`, `minute` is in `[0, 59]`, `minute % MINUTES_INCREMENT == 0`,
     *      and if `hour == END_HOUR` then `minute == 0`.
     * @post Returns an integer index within `[0, HOURS.size() - 1]`.
     *
     * @throws IllegalArgumentException If `hour` or `minute` is out of bounds (including e.g. `20:15`)
     *                                  or `minute` is not a valid multiple of `MINUTES_INCREMENT`.
     */
    public static int indexFromTime(int hour, int minute) throws IllegalArgumentException {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the formatted display string of this booking hour.
     *
     * @return The hour formatted as `H:mm` (e.g., `"8:15"`).
     */
    public String getDisplay() {
        return display;
    }

    /**
     * @brief Returns the chronological index of this booking hour inside `HOURS`.
     *
     * @return The zero-based index in `HOURS`.
     */
    public int getIndex() {
        return index;
    }

    /**
     * @brief Checks whether this hour strictly precedes `other` in chronological order.
     *
     * @param other `BookingHour` to compare against.
     * @return `true` if `this` comes strictly before `other`, `false` otherwise.
     *
     * @pre `other != null`.
     */
    public boolean isBefore(@NotNull BookingHour other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this hour strictly follows `other` in chronological order.
     *
     * @param other `BookingHour` to compare against.
     * @return `true` if `this` comes strictly after `other`, `false` otherwise.
     *
     * @pre `other != null`.
     */
    public boolean isAfter(@NotNull BookingHour other) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Checks whether this hour falls between `before` and `after`, endpoints included.
     *
     * @param before Lower bound hour (inclusive).
     * @param after  Upper bound hour (inclusive).
     * @return `true` if `!isBefore(before) && !isAfter(after)`, `false` otherwise.
     *
     * @pre `before != null` and `after != null`.
     */
    public boolean isBetween(@NotNull BookingHour before, @NotNull BookingHour after) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Compares this booking hour with another in ascending chronological order.
     *
     * @param o `BookingHour` to compare against.
     * @return A negative integer, zero, or positive integer if this hour precedes, matches,
     *         or follows `o` chronologically.
     *
     * @throws NullPointerException If `o` is `null`.
     */
    @Override
    public int compareTo(@NotNull BookingHour o) {
        throw new UnsupportedOperationException("Not yet implemented");
    }
}
