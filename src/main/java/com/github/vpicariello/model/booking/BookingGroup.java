package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a recurring booking series and its occurrences (ED1.4, FI3.4-FI3.5, FI4.6, FI4.8-FI4.9).
 *
 * Holds the metadata shared by all occurrences in the series (professor email,
 * activity type, activity description), the recurrence definition (start date,
 * end date, and weekly schedule), and the chronologically ordered {@code BookingList}
 * of {@code GroupedBooking} occurrences.
 *
 * @par Invariant
 * {@code professorEmail} and {@code description} are non-null and non-blank; {@code activityType}
 * and {@code bookings} are non-null; every booking in {@code bookings} is a
 * {@code GroupedBooking} whose {@code getGroup() == this}.
 *
 * @author Francesco
 * @see GroupedBooking
 * @see BookingGroupBuilder
 * @see BookingList
 * @see BookingHandler
 */
public class BookingGroup {

    /**
     * Internal chronologically ordered list of occurrences belonging to this series.
     */
    private final BookingList bookings;

    /**
     * Institutional email of the professor responsible for the series.
     */
    private final String professorEmail;

    /**
     * Shared activity description for all occurrences in the series.
     */
    private final String description;

    /**
     * Shared activity type for all occurrences in the series.
     */
    private final ActivityType activityType;

    /**
     * Inclusive start date of the recurrence range (ED1.4).
     */
    private final LocalDate startDate;

    /**
     * Inclusive end date of the recurrence range (ED1.4).
     */
    private final LocalDate endDate;

    /**
     * Unmodifiable map associating each scheduled weekday with its time interval (ED1.4).
     */
    private final Map<DayOfWeek, BookingTimeInterval> weeklySchedule;

    /**
     * Creates a recurring booking group with shared professor, description, and activity type.
     *
     * @param professorEmail Institutional email of the responsible professor.
     * @param description    Descriptive title of the activity.
     * @param activityType   Type of activity (ED1.5).
     *
     * @pre {@code professorEmail} and {@code description} are non-null and non-blank;
     *      {@code activityType != null}.
     * @post The group is initialized with an empty {@code bookings} list.
     * @throws IllegalArgumentException If {@code professorEmail} or {@code description} is null
     *                                  or blank, or {@code activityType} is null.
     */
    public BookingGroup(
            @NotNull String professorEmail,
            @NotNull String description,
            @NotNull ActivityType activityType
    ) {
        this(professorEmail, description, activityType, null, null, Collections.emptyMap());
    }

    /**
     * Creates a recurring booking group with full recurrence metadata.
     *
     * @param professorEmail Institutional email of the responsible professor.
     * @param description    Descriptive title of the activity.
     * @param activityType   Type of activity (ED1.5).
     * @param startDate      Inclusive start date of the recurrence range, or {@code null}.
     * @param endDate        Inclusive end date of the recurrence range, or {@code null}.
     * @param weeklySchedule Weekly weekday schedule mapping weekdays to intervals.
     *
     * @pre {@code professorEmail} and {@code description} are non-null and non-blank;
     *      {@code activityType != null} and {@code weeklySchedule != null}.
     * @post The group is initialized with an empty {@code bookings} list and an independent
     *       unmodifiable copy of {@code weeklySchedule}.
     *
     * @throws IllegalArgumentException If {@code professorEmail} or {@code description} is null
     *                                  or blank, or {@code activityType} or {@code weeklySchedule} is null.
     */
    BookingGroup(
            @NotNull String professorEmail,
            @NotNull String description,
            @NotNull ActivityType activityType,
            LocalDate startDate,
            LocalDate endDate,
            @NotNull Map<DayOfWeek, BookingTimeInterval> weeklySchedule
    ) {
        if (professorEmail == null || professorEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("professorEmail must not be null or blank.");
        }

        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("description must not be null or blank.");
        }

        if (activityType == null) {
            throw new IllegalArgumentException("activityType must not be null.");
        }

        if (weeklySchedule == null) {
            throw new IllegalArgumentException("weeklySchedule must not be null.");
        }

        EnumMap<DayOfWeek, BookingTimeInterval> scheduleCopy = new EnumMap<>(DayOfWeek.class);
        scheduleCopy.putAll(weeklySchedule);

        this.bookings = new BookingList();
        this.professorEmail = professorEmail;
        this.description = description;
        this.activityType = activityType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.weeklySchedule = Collections.unmodifiableMap(scheduleCopy);
    }

    /**
     * Requests the addition of a new {@code GroupedBooking} occurrence to this series.
     *
     * Creates a {@code GroupedBooking} owned by {@code this} and validates it against
     * existing occurrences in {@code bookings}. The occurrence is added only when
     * {@code apply()} is called on the returned successful {@code BookingRequest}.
     *
     * @param classroomId Identifier of the classroom for this occurrence.
     * @param date        Calendar date of this occurrence (Monday-Friday, FI3.9).
     * @param start       Start hour of this occurrence (FI3.8).
     * @param end         End hour of this occurrence, strictly after {@code start} (FI3.6, FI3.8).
     * @return {@code BookingRequest} indicating whether the occurrence can be added
     *         without overlapping another occurrence in this group.
     *
     * @pre {@code classroomId} is non-null and non-blank; {@code date}, {@code start}, and {@code end}
     *      form a valid {@code BookingTimeInterval}.
     * @post {@code bookings} is unchanged until {@code apply()} is called on a successful request.
     */
    public @NotNull BookingRequest add(
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        GroupedBooking occurrence = new GroupedBooking(this, classroomId, date, start, end);
        return bookings.requestBooking(occurrence);
    }

    /**
     * Removes a single occurrence from this series (FI4.6, UC17).
     *
     * @param booking Occurrence to remove from this group.
     * @return {@code true} if the occurrence belonged to this group and was removed,
     *         {@code false} otherwise.
     *
     * @pre {@code booking != null}.
     * @post {@code booking} is no longer present in {@code bookings}; all other occurrences
     *       remain unchanged (FI4.6).
     */
    public boolean removeOccurrence(@NotNull GroupedBooking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        if (booking.getGroup() != this) {
            return false;
        }

        return bookings.remove(booking);
    }

    /**
     * Removes all occurrences whose start timestamp is strictly after {@code from} (FI4.8, FI4.9, UC18).
     *
     * @param from Reference timestamp; occurrences starting strictly after {@code from} are removed.
     * @return Number of removed occurrences (zero or positive).
     *
     * @pre {@code from != null}.
     * @post No occurrence with {@code b.getStart().isAfter(from)} remains in {@code bookings};
     *       occurrences at or before {@code from} are preserved (FI4.10).
     */
    public int removeFutureOccurrences(@NotNull BookingTime from) {
        if (from == null) {
            throw new IllegalArgumentException("from must not be null.");
        }

        List<Booking> toRemove = new ArrayList<>();
        for (Booking booking : bookings) {
            if (booking.getStart().isAfter(from)) {
                toRemove.add(booking);
            }
        }

        int removed = 0;
        for (Booking booking : toRemove) {
            if (bookings.remove(booking)) {
                removed++;
            }
        }

        return removed;
    }

    /**
     * Returns the {@code BookingList} containing the occurrences of this series.
     *
     * @return Non-null {@code BookingList} of occurrences in chronological order.
     */
    public @NotNull BookingList getBookings() {
        return bookings;
    }

    /**
     * Returns the institutional email of the professor responsible for the series.
     *
     * @return Non-null professor email.
     */
    public @NotNull String getProfessorEmail() {
        return professorEmail;
    }

    /**
     * Returns the shared activity description of the series.
     *
     * @return Non-null activity description.
     */
    public @NotNull String getDescription() {
        return description;
    }

    /**
     * Returns the shared activity type of the series (ED1.5).
     *
     * @return Non-null {@code ActivityType}.
     */
    public @NotNull ActivityType getActivityType() {
        return activityType;
    }

    /**
     * Returns the inclusive start date of the series recurrence range (ED1.4).
     *
     * @return Start {@code LocalDate}, or {@code null} if not configured via {@code BookingGroupBuilder}.
     */
    public LocalDate getStartDate() {
        return startDate;
    }

    /**
     * Returns the inclusive end date of the series recurrence range (ED1.4).
     *
     * @return End {@code LocalDate}, or {@code null} if not configured via {@code BookingGroupBuilder}.
     */
    public LocalDate getEndDate() {
        return endDate;
    }

    /**
     * Returns an unmodifiable view of the weekly schedule (ED1.4).
     *
     * @return Non-null unmodifiable map from weekday ({@code DayOfWeek}) to {@code BookingTimeInterval}.
     */
    public @NotNull Map<DayOfWeek, BookingTimeInterval> getWeeklySchedule() {
        return weeklySchedule;
    }
}
