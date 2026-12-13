package com.github.vpicariello.model.time;

import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * @brief Represents an admitted booking hour at which a classroom booking can start or end (FI3.8).
 * <p>
 * Valid booking hours span from {@code 08:00} ({@link #START_HOUR}) to {@code 20:00} ({@link #END_HOUR}) in steps
 * of {@code 15} minutes ({@link #MINUTES_INCREMENT}). Objects of this class cannot be instantiated directly
 * from outside ({@code BookingHour(int, int)} is private); pre-created instances are exposed
 * in the read-only list {@link #HOURS} and retrieved through static factory and search methods
 * such as {@link #fromString(String)}, {@link #fromTime(int, int)}, and {@link #allMatching(String)}.
 * <p>
 * The natural ordering of the class is strictly chronological in ascending order
 * (e.g., {@code 8:00} comes before {@code 9:00}).
 */
public class BookingHour implements Comparable<BookingHour> {

    /** @brief First hour of the day at which a booking can start. */
    public static final int START_HOUR = 8;

    /** @brief Last hour of the day at which a booking can end ({@code 20:00}). */
    public static final int END_HOUR = 20;

    /** @brief Granularity in minutes between consecutive valid booking hours. */
    public static final int MINUTES_INCREMENT = 15;

    /** @brief Auto-incrementing counter assigning chronological indices during static setup. */
    private static int currentIndex = 0;

    /** @brief Unmodifiable list of all valid booking hours in chronological order. */
    public static final List<BookingHour> HOURS;

    static {
        List<BookingHour> temp = new ArrayList<>();
        for (int h = START_HOUR; h < END_HOUR; h++) {
            for (int m = 0; m < 60; m += MINUTES_INCREMENT) {
                temp.add(new BookingHour(h, m));
            }
        }
        // 20:00 is the last available slot
        temp.add(new BookingHour(END_HOUR, 0));

        HOURS = Collections.unmodifiableList(temp);
    }

    /** @brief Position index of this hour inside {@link #HOURS}, used for chronological comparisons. */
    private final int index;

    /** @brief Hour value of this booking hour*/
    private final int hour;

    /** @brief Minute value of this booking hour*/
    private final int minute;

    /** @brief Formatted string representation of the hour (e.g., {@code "8:15"}). */
    private final String display;

    /**
     * @brief Creates a new {@link BookingHour} instance for the specified hour and minute.
     *
     * @note Private constructor intended exclusively for populating {@link #HOURS} once at class loading.
     *
     * @param hour   Hour of the day ({@link #START_HOUR}..{@link #END_HOUR}).
     * @param minute Minute of the hour (multiple of {@link #MINUTES_INCREMENT}).
     *
     * @pre {@code hour} and {@code minute} denote a valid slot within {@code [START_HOUR:00, END_HOUR:00]}.
     *
     */
    private BookingHour(int hour, int minute) {
        String minuteFormat = String.format("%02d", minute);
        this.display = hour + ":" + minuteFormat;
        this.index = currentIndex++;
        this.hour = hour;
        this.minute = minute;
    }

    /**
     * @brief Returns an {@code Iterator} over all valid {@link BookingHour}s matching the input prefix in ascending order.
     *
     * A {@link BookingHour} matches if its {@code display} string starts with {@code string} (including
     * matching without a colon where supported).
     *
     * @param string Prefix string to match against valid booking hours.
     * @return An {@code Iterator} yielding matching {@link BookingHour} instances in chronological order.
     *
     * @pre {@code string != null}.
     * @post The returned iterator traverses matching elements without altering {@link #HOURS}.
     */
    public static Iterator<BookingHour> allMatching(@NotNull String string) {
        if (string == null) {
            throw new IllegalArgumentException("string cannot be null");
        }

        List<BookingHour> matches = new ArrayList<>();

        for (BookingHour bh : HOURS) {
            String display = bh.getDisplay();
            String withoutColon = display.replace(":", "");

            boolean matchesWithColon = display.startsWith(string);
            boolean matchesWithoutColon = withoutColon.startsWith(string);

            if (matchesWithColon || matchesWithoutColon) {
                matches.add(bh);
            }
        }
        return Collections.unmodifiableList(matches).iterator();
    }

    /**
     * @brief Returns the {@link BookingHour} matching the exact formatted string (e.g., {@code "8:15"}).
     *
     * @param string Formatted hour string to parse.
     * @return The corresponding {@link BookingHour} instance from {@link #HOURS}.
     *
     * @pre {@code string} is non-null and matches a valid formatted slot in {@link #HOURS}.
     * @post A non-null {@link BookingHour} whose {@link #getDisplay()} equals {@code string} is returned.
     *
     * @throws IllegalArgumentException If {@code string} does not match any valid booking hour.
     */
    public static BookingHour fromString(@NotNull String string) throws IllegalArgumentException {
        if (string == null) {
            throw new IllegalArgumentException("Hour string cannot be null");
        }
        for (BookingHour bh : HOURS) {
            if (bh.getDisplay().equals(string)) {
                return bh;
            }
        }
        throw new IllegalArgumentException("Invalid booking hour: " + string);
    }

    /**
     * @brief Returns the {@link BookingHour} corresponding to the given {@code hour} and {@code minute}.
     *
     * @param hour   Hour of the day.
     * @param minute Minute of the hour.
     * @return The {@link BookingHour} instance in {@link #HOURS} at {@code indexFromTime(hour, minute)}.
     *
     * @pre {@code hour} is in {@code [START_HOUR, END_HOUR]}, {@code minute} is in {@code [0, 59]}, {@code minute % MINUTES_INCREMENT == 0},
     *      and if {@code hour == END_HOUR} then {@code minute == 0}.
     * @post Returns the corresponding singleton {@link BookingHour} from {@link #HOURS}.
     *
     * @throws IllegalArgumentException If {@code hour} or {@code minute} is out of bounds (including e.g. {@code 20:15})
     *                                  or {@code minute} is not a valid multiple of {@link #MINUTES_INCREMENT}.
     */
    public static BookingHour fromTime(int hour, int minute) throws IllegalArgumentException {
        return HOURS.get(indexFromTime(hour, minute));
    }

    /**
     * @brief Computes the index inside {@link #HOURS} corresponding to the given {@code hour} and {@code minute}.
     *
     * @param hour   Hour of the day.
     * @param minute Minute of the hour.
     * @return Zero-based index of the corresponding entry in {@link #HOURS}.
     *
     * @pre {@code hour} is in {@code [START_HOUR, END_HOUR]}, {@code minute} is in {@code [0, 59]}, {@code minute % MINUTES_INCREMENT == 0},
     *      and if {@code hour == END_HOUR} then {@code minute == 0}.
     * @post Returns an integer index within {@code [0, HOURS.size() - 1]}.
     *
     * @throws IllegalArgumentException If {@code hour} or {@code minute} is out of bounds (including e.g. {@code 20:15})
     *                                  or {@code minute} is not a valid multiple of {@link #MINUTES_INCREMENT}.
     */
    public static int indexFromTime(int hour, int minute) throws IllegalArgumentException {
        if (hour < START_HOUR || hour > END_HOUR) {
            throw new IllegalArgumentException("Hour out of bounds: " + hour);
        }

        if (minute < 0 || minute >= 60 || minute % MINUTES_INCREMENT != 0) {
            throw new IllegalArgumentException("Invalid minute: " + minute);
        }

        if (hour == END_HOUR && minute != 0) {
            throw new IllegalArgumentException("Time cannot exceed " + END_HOUR + ":00");
        }

        //four slots per hour
        int slotsPerHour = 60 / MINUTES_INCREMENT;
        //returns the index (0 to 48) of the time
        return (hour - START_HOUR) * slotsPerHour + (minute / MINUTES_INCREMENT);
    }

    /**
     * @brief Returns the formatted display string of this booking hour.
     *
     * @return The hour formatted as {@code H:mm} (e.g., {@code "8:15"}).
     */
    public String getDisplay() {
        return display;
    }

    /**
     * @brief Returns the chronological index of this booking hour inside {@link #HOURS}.
     *
     * @return The zero-based index in {@link #HOURS}.
     */
    public int getIndex() {
        return index;
    }


    /**
     * Returns the hour of this booking hour.
     *
     * @return the hour.
     */
    public int getHour() {
        return hour;
    }


    /**
     * Returns the minute of this booking hour.
     *
     * @return the hour.
     */
    public int getMinute() {
        return minute;
    }

    /**
     * @brief Checks whether this hour strictly precedes {@code other} in chronological order.
     *
     * @param other {@link BookingHour} to compare against.
     * @return {@code true} if {@code this} comes strictly before {@code other}, {@code false} otherwise.
     *
     * @pre {@code other != null}.
     */
    public boolean isBefore(@NotNull BookingHour other) {
        return compareTo(other) < 0;
    }

    /**
     * @brief Checks whether this hour strictly follows {@code other} in chronological order.
     *
     * @param other {@link BookingHour} to compare against.
     * @return {@code true} if {@code this} comes strictly after {@code other}, {@code false} otherwise.
     *
     * @pre {@code other != null}.
     */
    public boolean isAfter(@NotNull BookingHour other) {
        return compareTo(other) > 0;
    }

    /**
     * @brief Checks whether this hour falls between {@code before} and {@code after}, endpoints included.
     *
     * @param before Lower bound hour (inclusive).
     * @param after  Upper bound hour (inclusive).
     * @return {@code true} if {@code !isBefore(before) && !isAfter(after)}, {@code false} otherwise.
     *
     * @pre {@code before != null} and {@code after != null}.
     */
    public boolean isBetween(@NotNull BookingHour before, @NotNull BookingHour after) {
        if (before == null) {
            throw new IllegalArgumentException("before cannot be null");
        }

        if (after == null) {
            throw new IllegalArgumentException("after cannot be null");
        }

        return !isBefore(before) && !isAfter(after);
    }

    /**
     * @brief Compares this booking hour with another in ascending chronological order.
     *
     * @param o {@link BookingHour} to compare against.
     * @return A negative integer, zero, or positive integer if this hour precedes, matches,
     *         or follows {@code o} chronologically.
     *
     * @throws IllegalArgumentException If {@code o} is {@code null}.
     */
    @Override
    public int compareTo(@NotNull BookingHour o) {
        if (o == null) {
            throw new IllegalArgumentException("other BookingHour cannot be null");
        }

        return Integer.compare(this.index, o.index);
    }

    /**
     * Used during tests.
     * @return display string
     */
    public String toString() {
        return display;
    }
}
