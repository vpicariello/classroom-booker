package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BookingGroupBuilderTest {

    private static final LocalDate REF_MONDAY = LocalDate.of(2026, 12, 14);
    private static final BookingHour H08 = BookingHour.fromTime(8, 0);
    private static final BookingHour H10 = BookingHour.fromTime(10, 0);
    private static final BookingHour H14 = BookingHour.fromTime(14, 0);
    private static final BookingHour H16 = BookingHour.fromTime(16, 0);

    private static BookingTimeInterval slot(BookingHour start, BookingHour end) {
        return new BookingTimeInterval(new BookingTime(REF_MONDAY, start), new BookingTime(REF_MONDAY, end));
    }

    @Test
    void testBuildGeneratesAllWeekdayOccurrencesInOrder() {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        schedule.put(DayOfWeek.MONDAY, slot(H08, H10));
        schedule.put(DayOfWeek.WEDNESDAY, slot(H14, H16));

        // 2026-12-14 (Mon) to 2026-12-23 (Wed): 2 Mondays (14, 21) and 2 Wednesdays (16, 23)
        BookingGroup group = new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "Ingegneria del Software")
                .setPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 23))
                .setRecurrence(schedule)
                .build();

        assertEquals("mario.rossi@unisa.it", group.getProfessorEmail());
        assertEquals("Ingegneria del Software", group.getDescription());
        assertEquals(ActivityType.LESSON, group.getActivityType());
        assertEquals(LocalDate.of(2026, 12, 14), group.getStartDate());
        assertEquals(LocalDate.of(2026, 12, 23), group.getEndDate());
        assertEquals(2, group.getWeeklySchedule().size());
        assertThrows(UnsupportedOperationException.class, () -> group.getWeeklySchedule().clear());

        List<Booking> occurrences = new ArrayList<>();
        for (Booking b : group.getBookings()) {
            occurrences.add(b);
        }

        assertEquals(4, occurrences.size());
        assertEquals(LocalDate.of(2026, 12, 14), occurrences.get(0).getDate());
        assertEquals(H08, occurrences.get(0).getStart().getHour());
        assertEquals(LocalDate.of(2026, 12, 16), occurrences.get(1).getDate());
        assertEquals(H14, occurrences.get(1).getStart().getHour());
        assertEquals(LocalDate.of(2026, 12, 21), occurrences.get(2).getDate());
        assertEquals(LocalDate.of(2026, 12, 23), occurrences.get(3).getDate());
    }

    @Test
    void testPeriodBoundsMayFallOnWeekendsPerFI39() {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        schedule.put(DayOfWeek.MONDAY, slot(H08, H10));

        // Saturday 2026-12-12 to Sunday 2026-12-27 contains 2 Mondays (14 and 21)
        BookingGroup group = new BookingGroupBuilder()
                .setClassroom("E-14")
                .setProfessor("anna.verdi@unisa.it")
                .setActivity(ActivityType.SEMINAR, "Seminario")
                .setPeriod(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 27))
                .setRecurrence(schedule)
                .build();

        assertEquals(2, group.getBookings().size());
    }

    @Test
    void testSetRecurrenceRejectsInvalidSchedulesAtomically() {
        BookingGroupBuilder builder = new BookingGroupBuilder();
        Map<DayOfWeek, BookingTimeInterval> valid = new EnumMap<>(DayOfWeek.class);
        valid.put(DayOfWeek.TUESDAY, slot(H08, H10));
        builder.setRecurrence(valid);

        assertThrows(IllegalArgumentException.class, () -> builder.setRecurrence(null));
        assertThrows(IllegalArgumentException.class, () -> builder.setRecurrence(Collections.emptyMap()));

        Map<DayOfWeek, BookingTimeInterval> withWeekend = new EnumMap<>(DayOfWeek.class);
        withWeekend.put(DayOfWeek.MONDAY, slot(H08, H10));
        withWeekend.put(DayOfWeek.SATURDAY, slot(H08, H10));
        assertThrows(IllegalArgumentException.class, () -> builder.setRecurrence(withWeekend));

        Map<DayOfWeek, BookingTimeInterval> withSunday = new EnumMap<>(DayOfWeek.class);
        withSunday.put(DayOfWeek.SUNDAY, slot(H08, H10));
        assertThrows(IllegalArgumentException.class, () -> builder.setRecurrence(withSunday));

        Map<DayOfWeek, BookingTimeInterval> withNullValue = new HashMap<>();
        withNullValue.put(DayOfWeek.MONDAY, null);
        assertThrows(IllegalArgumentException.class, () -> builder.setRecurrence(withNullValue));

        // Previous valid Tuesday schedule should still be intact
        BookingGroup group = builder
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 22))
                .build();
        assertEquals(2, group.getBookings().size());
    }

    @Test
    void testBuildRejectsMissingFieldsWithIllegalStateException() {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        schedule.put(DayOfWeek.MONDAY, slot(H08, H10));

        assertThrows(IllegalStateException.class, () -> new BookingGroupBuilder().build());
        assertThrows(IllegalStateException.class, () -> new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21))
                .build());
        assertThrows(IllegalStateException.class, () -> new BookingGroupBuilder()
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21))
                .setRecurrence(schedule)
                .build());
    }

    @Test
    void testBuildRejectsInvalidPeriodBlankFieldsAndInsufficientOccurrencesFI310() {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        schedule.put(DayOfWeek.MONDAY, slot(H08, H10));
        schedule.put(DayOfWeek.FRIDAY, slot(H14, H16));

        // Reversed period
        assertThrows(IllegalArgumentException.class, () -> new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 14))
                .setRecurrence(schedule)
                .build());

        // Blank classroomId
        assertThrows(IllegalArgumentException.class, () -> new BookingGroupBuilder()
                .setClassroom("   ")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 25))
                .setRecurrence(schedule)
                .build());

        // 2026-12-14 (Mon) to 2026-12-23 (Wed): 2 Mondays, only 1 Friday -> fails FI3.10
        assertThrows(IllegalArgumentException.class, () -> new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("mario.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "IdS")
                .setPeriod(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 23))
                .setRecurrence(schedule)
                .build());
    }
}
