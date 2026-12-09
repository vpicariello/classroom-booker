package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Builder responsible for validating and constructing a recurring {@code BookingGroup} (ED1.4, FI3.4-FI3.10, UC13).
 *
 * Implements the Builder pattern to collect all recurring series parameters
 * (classroom identifier, professor email, activity type and description, date
 * range, and weekly weekday schedule) and validate all structural and calendar
 * rules in {@code build()} before generating every scheduled {@code GroupedBooking}
 * occurrence between {@code startDate} and {@code endDate} inclusive (FI3.5).
 *
 * @par Invariant
 * {@code weeklySchedule} is never null; calling any fluent setter updates only the
 * builder's configuration and returns {@code this}.
 *
 * @author Francesco
 * @see BookingGroup
 * @see GroupedBooking
 */
public class BookingGroupBuilder {

    /**
     * Identifier of the default classroom for the series occurrences.
     */
    private String classroomId;

    /**
     * Institutional email of the professor responsible for the series.
     */
    private String professorEmail;

    /**
     * Activity type for the series.
     */
    private ActivityType activityType;

    /**
     * Descriptive title of the series activity.
     */
    private String description;

    /**
     * Inclusive start date of the recurrence range.
     */
    private LocalDate startDate;

    /**
     * Inclusive end date of the recurrence range.
     */
    private LocalDate endDate;

    /**
     * Weekly schedule mapping weekdays (Monday-Friday) to their time intervals.
     */
    private final Map<DayOfWeek, BookingTimeInterval> weeklySchedule;

    /**
     * Creates an empty {@code BookingGroupBuilder}.
     *
     * @post All scalar fields are unset and {@code weeklySchedule} is empty.
     */
    public BookingGroupBuilder() {
        this.weeklySchedule = new EnumMap<>(DayOfWeek.class);
    }

    /**
     * Sets the classroom identifier for the series occurrences (FI3.4).
     *
     * @param classroomId Identifier of the active classroom to book.
     * @return This builder instance for method chaining.
     *
     * @pre {@code classroomId} is non-null and non-blank.
     * @post The configured classroom identifier is updated to {@code classroomId}.
     */
    public @NotNull BookingGroupBuilder setClassroom(@NotNull String classroomId) {
        this.classroomId = classroomId;
        return this;
    }

    /**
     * Sets the institutional email of the responsible professor (FI3.4).
     *
     * @param professorEmail Institutional email of the active professor.
     * @return This builder instance for method chaining.
     *
     * @pre {@code professorEmail} is non-null and non-blank.
     * @post The configured professor email is updated to {@code professorEmail}.
     */
    public @NotNull BookingGroupBuilder setProfessor(@NotNull String professorEmail) {
        this.professorEmail = professorEmail;
        return this;
    }

    /**
     * Sets the activity type and descriptive title for the series (ED1.3, ED1.5).
     *
     * @param type        Category of activity ({@code LESSON}, {@code EXAM}, {@code SEMINAR}, or {@code OTHER}).
     * @param description Descriptive title of the activity.
     * @return This builder instance for method chaining.
     *
     * @pre {@code type != null}; {@code description} is non-null and non-blank.
     * @post The configured activity type and description are updated.
     */
    public @NotNull BookingGroupBuilder setActivity(@NotNull ActivityType type, @NotNull String description) {
        this.activityType = type;
        this.description = description;
        return this;
    }

    /**
     * Sets the inclusive date range delimiting the recurring series (ED1.4, FI3.4, FI3.9).
     *
     * Per FI3.9, {@code startDate} and {@code endDate} only delimit the interval and may
     * fall on any day of the week (including weekends).
     *
     * @param startDate Inclusive start date of the series.
     * @param endDate   Inclusive end date of the series.
     * @return This builder instance for method chaining.
     *
     * @pre {@code startDate != null}, {@code endDate != null}, and {@code !endDate.isBefore(startDate)}.
     * @post The configured period bounds are updated.
     */
    public @NotNull BookingGroupBuilder setPeriod(@NotNull LocalDate startDate, @NotNull LocalDate endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
        return this;
    }

    /**
     * Sets the weekly schedule associating weekdays (Monday-Friday) with their time intervals (ED1.4, FI3.4, FI3.9).
     *
     * @param schedule Map associating one or more weekdays (Monday-Friday) with their {@code BookingTimeInterval}s.
     * @return This builder instance for method chaining.
     *
     * @pre {@code schedule != null}, {@code !schedule.isEmpty()}, and all keys are Monday
     *      through Friday (FI3.9).
     * @post {@code weeklySchedule} contains an independent copy of {@code schedule}.
     *
     * @throws IllegalArgumentException If {@code schedule} is empty or contains weekend days (FI3.9).
     */
    public @NotNull BookingGroupBuilder setRecurrence(@NotNull Map<DayOfWeek, BookingTimeInterval> schedule) {
        if (schedule == null || schedule.isEmpty()) {
            throw new IllegalArgumentException("schedule must not be null or empty.");
        }

        EnumMap<DayOfWeek, BookingTimeInterval> validated = new EnumMap<>(DayOfWeek.class);
        for (Map.Entry<DayOfWeek, BookingTimeInterval> entry : schedule.entrySet()) {
            DayOfWeek day = entry.getKey();
            BookingTimeInterval interval = entry.getValue();

            if (day == null || interval == null) {
                throw new IllegalArgumentException("schedule must not contain null keys or values.");
            }

            if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
                throw new IllegalArgumentException("Weekend days are not allowed in recurrence schedule: " + day);
            }

            validated.put(day, interval);
        }

        this.weeklySchedule.clear();
        this.weeklySchedule.putAll(validated);
        return this;
    }

    /**
     * Validates all series constraints and builds the populated {@code BookingGroup} (FI3.5-FI3.10, UC13).
     *
     * Verifies that:
     * - all required fields ({@code classroomId}, {@code professorEmail}, {@code activityType},
     *   {@code description}, {@code startDate}, {@code endDate}, and non-empty {@code weeklySchedule}) are set;
     * - {@code endDate} is not before {@code startDate};
     * - every scheduled day is Monday-Friday (FI3.9) with valid hours (FI3.6, FI3.8);
     * - every day in {@code weeklySchedule} produces at least two occurrences between
     *   {@code startDate} and {@code endDate} inclusive (FI3.10).
     *
     * Then generates one {@code GroupedBooking} per matching date in {@code [startDate, endDate]} (FI3.5).
     *
     * @return Newly built and populated {@code BookingGroup}.
     *
     * @pre All required fields have been configured validly on this builder.
     * @post The returned {@code BookingGroup} contains all generated occurrences in
     *       chronological order and satisfies FI3.5-FI3.10.
     *
     * @throws IllegalStateException    If any required builder field has not been set.
     * @throws IllegalArgumentException If any date, weekday, time-slot, or
     *                                  minimum-occurrence constraint fails (FI3.6, FI3.9, FI3.10).
     */
    public @NotNull BookingGroup build() {
        if (classroomId == null
                || professorEmail == null
                || activityType == null
                || description == null
                || startDate == null
                || endDate == null
                || weeklySchedule.isEmpty()) {
            throw new IllegalStateException("All required BookingGroupBuilder fields must be set before build().");
        }

        if (classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be blank.");
        }

        if (professorEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("professorEmail must not be blank.");
        }

        if (description.trim().isEmpty()) {
            throw new IllegalArgumentException("description must not be blank.");
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must not be before startDate.");
        }

        Map<DayOfWeek, Integer> occurrenceCounts = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : weeklySchedule.keySet()) {
            occurrenceCounts.put(day, 0);
        }

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            DayOfWeek day = date.getDayOfWeek();
            if (weeklySchedule.containsKey(day)) {
                occurrenceCounts.put(day, occurrenceCounts.get(day) + 1);
            }
        }

        for (Map.Entry<DayOfWeek, Integer> entry : occurrenceCounts.entrySet()) {
            if (entry.getValue() < 2) {
                throw new IllegalArgumentException(
                        "Each scheduled weekday must have at least two occurrences in the period: " + entry.getKey()
                );
            }
        }

        BookingGroup group = new BookingGroup(
                professorEmail,
                description,
                activityType,
                startDate,
                endDate,
                weeklySchedule
        );

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            BookingTimeInterval interval = weeklySchedule.get(date.getDayOfWeek());
            if (interval == null) {
                continue;
            }

            BookingRequest request = group.add(
                    classroomId,
                    date,
                    interval.getStart().getHour(),
                    interval.getEnd().getHour()
            );

            if (!request.success()) {
                throw new IllegalStateException("Unexpected internal overlap while building BookingGroup on " + date);
            }

            try {
                request.apply();
            } catch (IOException e) {
                throw new IllegalStateException("Unexpected I/O error while populating BookingGroup.", e);
            }
        }

        return group;
    }
}
