package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.booking.list.BookingList;
import com.github.vpicariello.model.booking.list.ProfessorBookingList;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * @brief Represents a recurring booking series and its occurrences (ED1.4, FI3.4-FI3.5, FI4.6, FI4.8-FI4.9).
 *
 * Holds the metadata shared by all occurrences in the series (professor email,
 * activity type, activity description), the recurrence definition (start date,
 * end date, and weekly schedule), and the chronologically ordered `BookingList`
 * of `GroupedBooking` occurrences.
 *
 * @par Invariant
 * `professorEmail` and `description` are non-null and non-blank; `activityType`
 * and `bookings` are non-null; every booking in `bookings` is a
 * `GroupedBooking` whose `getGroup() == this`.
 *
 * @author Francesco
 * @see GroupedBooking
 * @see BookingGroupBuilder
 * @see BookingList
 * @see BookingHandler
 */
public class BookingGroup {

    /**
     * @brief Internal chronologically ordered list of occurrences belonging to this series.
     */
    private final BookingList bookings;

    /**
     * @brief Institutional email of the professor responsible for the series.
     */
    private final String professorEmail;

    /**
     * @brief Shared activity description for all occurrences in the series.
     */
    private final String description;

    /**
     * @brief Shared activity type for all occurrences in the series.
     */
    private final ActivityType activityType;

    /**
     * @brief Inclusive start date of the recurrence range (ED1.4).
     */
    private final LocalDate startDate;

    /**
     * @brief Inclusive end date of the recurrence range (ED1.4).
     */
    private final LocalDate endDate;

    /**
     * @brief Unmodifiable map associating each scheduled weekday with its time interval (ED1.4).
     */
    private final Map<DayOfWeek, BookingTimeInterval> weeklySchedule;

    /**
     * @brief Creates a recurring booking group with shared professor, description, and activity type.
     *
     * @param professorEmail Institutional email of the responsible professor.
     * @param description    Descriptive title of the activity.
     * @param activityType   Type of activity (ED1.5).
     *
     * @pre `professorEmail` and `description` are non-null and non-blank;
     *      `activityType != null`.
     * @post The group is initialized with an empty `bookings` list.
     */
    public BookingGroup(
            @NotNull String professorEmail,
            @NotNull String description,
            @NotNull ActivityType activityType
    ) {
        this.bookings = new ProfessorBookingList();
        this.professorEmail = professorEmail;
        this.description = description;
        this.activityType = activityType;
        this.startDate = null;
        this.endDate = null;
        this.weeklySchedule = Collections.unmodifiableMap(new EnumMap<>(DayOfWeek.class));
    }

    /**
     * @brief Requests the addition of a new `GroupedBooking` occurrence to this series.
     *
     * Creates a `GroupedBooking` owned by `this` and validates it against
     * existing occurrences in `bookings`. The occurrence is added only when
     * `apply()` is called on the returned successful `BookingRequest`.
     *
     * @param classroomId Identifier of the classroom for this occurrence.
     * @param date        Calendar date of this occurrence (Monday-Friday, FI3.9).
     * @param start       Start hour of this occurrence (FI3.8).
     * @param end         End hour of this occurrence, strictly after `start` (FI3.6, FI3.8).
     * @return `BookingRequest` indicating whether the occurrence can be added
     *         without overlapping another occurrence in this group.
     *
     * @pre `classroomId` is non-null and non-blank; `date`, `start`, and `end`
     *      form a valid `BookingTimeInterval`.
     * @post `bookings` is unchanged until `apply()` is called on a successful request.
     */
    public @NotNull BookingRequest add(
            @NotNull String classroomId,
            @NotNull LocalDate date,
            @NotNull BookingHour start,
            @NotNull BookingHour end
    ) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Removes a single occurrence from this series (FI4.6, UC17).
     *
     * @param booking Occurrence to remove from this group.
     * @return `true` if the occurrence belonged to this group and was removed,
     *         `false` otherwise.
     *
     * @pre `booking != null`.
     * @post `booking` is no longer present in `bookings`; all other occurrences
     *       remain unchanged (FI4.6).
     */
    public boolean removeOccurrence(@NotNull GroupedBooking booking) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Removes all occurrences whose start timestamp is strictly after `from` (FI4.8, FI4.9, UC18).
     *
     * @param from Reference timestamp; occurrences starting strictly after `from` are removed.
     * @return Number of removed occurrences (zero or positive).
     *
     * @pre `from != null`.
     * @post No occurrence with `b.getStart().isAfter(from)` remains in `bookings`;
     *       occurrences at or before `from` are preserved (FI4.10).
     */
    public int removeFutureOccurrences(@NotNull BookingTime from) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the `BookingList` containing the occurrences of this series.
     *
     * @return Non-null `BookingList` of occurrences in chronological order.
     */
    public @NotNull BookingList getBookings() {
        return bookings;
    }

    /**
     * @brief Returns the institutional email of the professor responsible for the series.
     *
     * @return Non-null professor email.
     */
    public @NotNull String getProfessorEmail() {
        return professorEmail;
    }

    /**
     * @brief Returns the shared activity description of the series.
     *
     * @return Non-null activity description.
     */
    public @NotNull String getDescription() {
        return description;
    }

    /**
     * @brief Returns the shared activity type of the series (ED1.5).
     *
     * @return Non-null `ActivityType`.
     */
    public @NotNull ActivityType getActivityType() {
        return activityType;
    }

    /**
     * @brief Returns the inclusive start date of the series recurrence range (ED1.4).
     *
     * @return Start `LocalDate`, or `null` if not configured via `BookingGroupBuilder`.
     */
    public LocalDate getStartDate() {
        return startDate;
    }

    /**
     * @brief Returns the inclusive end date of the series recurrence range (ED1.4).
     *
     * @return End `LocalDate`, or `null` if not configured via `BookingGroupBuilder`.
     */
    public LocalDate getEndDate() {
        return endDate;
    }

    /**
     * @brief Returns an unmodifiable view of the weekly schedule (ED1.4).
     *
     * @return Non-null unmodifiable map from weekday (`DayOfWeek`) to `BookingTimeInterval`.
     */
    public @NotNull Map<DayOfWeek, BookingTimeInterval> getWeeklySchedule() {
        return weeklySchedule;
    }
}
