package com.github.vpicariello.model;

import com.github.vpicariello.model.alternative.Alternative;
import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingGroup;
import com.github.vpicariello.model.booking.BookingGroupBuilder;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.GroupBookingRequest;
import com.github.vpicariello.model.booking.GroupedBooking;
import com.github.vpicariello.model.booking.SingleBooking;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchiveIntegrationTest {

    private static class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        MutableClock(LocalDateTime initialTime) {
            this.zone = ZoneId.of("Europe/Rome");
            this.instant = initialTime.atZone(zone).toInstant();
        }

        void setTime(LocalDateTime newTime) {
            this.instant = newTime.atZone(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 8);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 12, 9);
    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 10);

    private MutableClock clock;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(LocalDateTime.of(MONDAY, LocalTime.of(8, 0)));
    }

    @Test
    void testEndToEndCrudAndReloadFromDisk(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();
        Archive archive = new Archive(clock, folder);

        Classroom f01 = new Classroom("F-01", "Aula Magna", Building.F, 0, 200);
        Classroom e14 = new Classroom("E-14", "Laboratorio SW", Building.E, 1, 80);
        archive.addClassroom(f01);
        archive.addClassroom(e14);

        archive.setEmailDomain("unisa.it");
        Professor rossi = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        Professor bianchi = new Professor("l.bianchi@unisa.it", "Lucia", "Bianchi");
        archive.addProfessor(rossi);
        archive.addProfessor(bianchi);

        SingleBooking single = new SingleBooking(
                "F-01",
                "m.rossi@unisa.it",
                TUESDAY,
                BookingHour.fromTime(9, 0),
                BookingHour.fromTime(11, 0),
                "Lezione di Ingegneria",
                ActivityType.LESSON
        );
        BookingRequest singleRequest = archive.requestBooking(single);
        assertTrue(singleRequest.success());
        singleRequest.apply();

        BookingGroup series = buildWeeklySeries(
                "E-14",
                "l.bianchi@unisa.it",
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 28),
                DayOfWeek.MONDAY,
                BookingHour.fromTime(14, 0),
                BookingHour.fromTime(16, 0),
                "Esercitazione",
                ActivityType.SEMINAR
        );
        GroupBookingRequest groupRequest = archive.requestBooking(series);
        assertTrue(groupRequest.success());
        groupRequest.apply();

        // All four archive files must be persisted on disk (FI5.1, FI5.2)
        assertTrue(Files.exists(tempDir.resolve(Archive.StorageType.CLASSROOMS.getFileName())));
        assertTrue(Files.exists(tempDir.resolve(Archive.StorageType.PROFESSORS.getFileName())));
        assertTrue(Files.exists(tempDir.resolve(Archive.StorageType.BOOKINGS.getFileName())));
        assertTrue(Files.exists(tempDir.resolve(Archive.StorageType.SETTINGS.getFileName())));

        // Reload into a brand-new Archive instance from disk
        Archive reloaded = new Archive(clock, folder);
        assertTrue(reloaded.loadAll().isEmpty());

        assertEquals("unisa.it", reloaded.getEmailDomain());
        assertEquals(f01, reloaded.getClassroom("F-01"));
        assertEquals(e14, reloaded.getClassroom("E-14"));
        assertEquals(rossi, reloaded.getProfessor("m.rossi@unisa.it"));
        assertEquals(bianchi, reloaded.getProfessor("l.bianchi@unisa.it"));

        List<Booking> reloadedBookings = collect(reloaded.findBookings(null));
        assertEquals(4, reloadedBookings.size());
        assertTrue(reloadedBookings.contains(single));
    }

    @Test
    void testLogicalDeletionBulkSaveAndReloadHistory(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();
        Archive archive = new Archive(clock, folder);

        Classroom f01 = new Classroom("F-01", "Aula F1", Building.F, 0, 120);
        Classroom f02 = new Classroom("F-02", "Aula F2", Building.F, 0, 90);
        archive.addClassroom(f01);
        archive.addClassroom(f02);

        Professor rossi = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        Professor verdi = new Professor("g.verdi@unisa.it", "Giulia", "Verdi");
        archive.addProfessor(rossi);
        archive.addProfessor(verdi);

        // Register two bookings while both are in the future
        SingleBooking pastLater = new SingleBooking(
                "F-01",
                "m.rossi@unisa.it",
                MONDAY,
                BookingHour.fromTime(9, 0),
                BookingHour.fromTime(11, 0),
                "Lezione passata",
                ActivityType.LESSON
        );
        SingleBooking futureBooking = new SingleBooking(
                "F-01",
                "m.rossi@unisa.it",
                THURSDAY,
                BookingHour.fromTime(10, 0),
                BookingHour.fromTime(12, 0),
                "Lezione futura",
                ActivityType.LESSON
        );
        archive.requestBooking(pastLater).apply();
        archive.requestBooking(futureBooking).apply();

        // Advance clock so Monday booking is in the past and Thursday booking is in the future
        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));

        // Delete classroom and professor with historical bookings -> real bulkSave to disk (FI4.11)
        assertTrue(archive.deleteClassroom("F-01"));
        assertTrue(archive.deleteProfessor("m.rossi@unisa.it"));

        assertNull(archive.getClassroom("F-01"));
        assertNotNull(archive.getClassroom("F-01", true));
        assertTrue(archive.getClassroom("F-01", true).isDeleted());

        assertNull(archive.getProfessor("m.rossi@unisa.it"));
        assertNotNull(archive.getProfessor("m.rossi@unisa.it", true));
        assertTrue(archive.getProfessor("m.rossi@unisa.it", true).isDeleted());

        // Reload from disk and verify logical deletion + preserved history
        Archive reloaded = new Archive(clock, folder);
        assertTrue(reloaded.loadAll().isEmpty());

        assertNull(reloaded.getClassroom("F-01"));
        assertTrue(reloaded.getClassroom("F-01", true).isDeleted());
        assertNotNull(reloaded.getClassroom("F-02"));

        assertNull(reloaded.getProfessor("m.rossi@unisa.it"));
        assertTrue(reloaded.getProfessor("m.rossi@unisa.it", true).isDeleted());
        assertNotNull(reloaded.getProfessor("g.verdi@unisa.it"));

        List<Booking> remaining = collect(reloaded.findBookings(null));
        assertEquals(1, remaining.size());
        assertEquals(pastLater, remaining.get(0));
    }

    @Test
    void testConflictDetectionAndStandardAlternativeFinderOnDisk(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();
        Archive archive = new Archive(clock, folder);

        archive.addClassroom(new Classroom("F-01", "Aula Piccola", Building.F, 0, 80));
        archive.addClassroom(new Classroom("F-02", "Aula Grande", Building.F, 0, 120));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));
        archive.addProfessor(new Professor("l.bianchi@unisa.it", "Lucia", "Bianchi"));

        // Occupy F-01 on the first Wednesday of the recurring series
        SingleBooking occupied = new SingleBooking(
                "F-01",
                "m.rossi@unisa.it",
                WEDNESDAY,
                BookingHour.fromTime(9, 0),
                BookingHour.fromTime(11, 0),
                "Lezione A",
                ActivityType.LESSON
        );
        archive.requestBooking(occupied).apply();

        // Request a recurring series on Wednesdays 10:00-12:00 in F-01 (first occurrence conflicts)
        BookingGroup series = buildWeeklySeries(
                "F-01",
                "l.bianchi@unisa.it",
                WEDNESDAY,
                WEDNESDAY.plusWeeks(1),
                DayOfWeek.WEDNESDAY,
                BookingHour.fromTime(10, 0),
                BookingHour.fromTime(12, 0),
                "Lezione B",
                ActivityType.LESSON
        );
        GroupBookingRequest groupRequest = archive.requestBooking(series);
        assertFalse(groupRequest.success());
        assertEquals(1, groupRequest.getFailedRequests().size());

        BookingRequest failedOccurrence = groupRequest.getFailedRequests().get(0);
        // StandardAlternativeFinder proposes F-02 at the same time (same building, >= capacity, FI3.15)
        List<Alternative> alternatives = archive.findAlternatives(failedOccurrence);
        assertFalse(alternatives.isEmpty());

        Booking replacement = alternatives.get(0).getProposal().getAddedBooking();
        assertEquals("F-02", replacement.getClassroomId());
        assertEquals(WEDNESDAY, replacement.getDate());
        assertEquals(BookingHour.fromTime(10, 0), replacement.getStart().getHour());

        // Replace conflicting occurrence inside the group and persist the whole series on disk
        assertTrue(series.removeOccurrence((GroupedBooking) failedOccurrence.getAddedBooking()));
        series.add(
                replacement.getClassroomId(),
                replacement.getDate(),
                replacement.getStart().getHour(),
                replacement.getEnd().getHour()
        ).apply();
        GroupBookingRequest retryRequest = archive.requestBooking(series);
        assertTrue(retryRequest.success());
        retryRequest.apply();

        // Reload from disk and verify occupied booking plus both series occurrences persist cleanly
        Archive reloaded = new Archive(clock, folder);
        assertTrue(reloaded.loadAll().isEmpty());
        List<Booking> loaded = collect(reloaded.findBookings(null));
        assertEquals(3, loaded.size());
        assertTrue(loaded.contains(occupied));
        assertTrue(loaded.contains(replacement));
    }

    @Test
    void testSeriesPartialAndFullDeletionPersistedOnDisk(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();
        Archive archive = new Archive(clock, folder);

        archive.addClassroom(new Classroom("F-01", "Aula F1", Building.F, 0, 100));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        BookingGroup series = buildWeeklySeries(
                "F-01",
                "m.rossi@unisa.it",
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 28),
                DayOfWeek.MONDAY,
                BookingHour.fromTime(10, 0),
                BookingHour.fromTime(12, 0),
                "Corso settimanale",
                ActivityType.LESSON
        );
        archive.requestBooking(series).apply();

        // Delete one single occurrence and verify persistence after reload
        List<Booking> occurrences = new ArrayList<>(series.getBookings().getValues());
        assertEquals(3, occurrences.size());
        archive.removeBooking(occurrences.get(0));

        Archive afterSingleDelete = new Archive(clock, folder);
        assertTrue(afterSingleDelete.loadAll().isEmpty());
        assertEquals(2, collect(afterSingleDelete.findBookings(null)).size());

        // Delete entire remaining series and verify empty bookings after reload
        archive.removeBookingGroup(series);

        Archive afterGroupDelete = new Archive(clock, folder);
        assertTrue(afterGroupDelete.loadAll().isEmpty());
        assertEquals(0, collect(afterGroupDelete.findBookings(null)).size());
    }

    @Test
    void testRollbackOnRealDiskWriteFailure(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();
        Archive archive = new Archive(clock, folder);

        // Place a non-empty directory where classrooms.bin should be written to force an IOException
        Path blockerDir = tempDir.resolve(Archive.StorageType.CLASSROOMS.getFileName());
        Files.createDirectories(blockerDir);
        Files.write(blockerDir.resolve("lock.txt"), new byte[]{1});

        Classroom f01 = new Classroom("F-01", "Aula F1", Building.F, 0, 100);
        assertThrows(IOException.class, () -> archive.addClassroom(f01));

        // State in memory must be rolled back (FI5.5)
        assertNull(archive.getClassroom("F-01", true));
    }

    private static BookingGroup buildWeeklySeries(
            String classroomId,
            String professorEmail,
            LocalDate startDate,
            LocalDate endDate,
            DayOfWeek dayOfWeek,
            BookingHour startHour,
            BookingHour endHour,
            String description,
            ActivityType type
    ) {
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        LocalDate refDay = LocalDate.of(2026, 1, 5).with(dayOfWeek);
        schedule.put(dayOfWeek, new BookingTimeInterval(
                new BookingTime(refDay, startHour),
                new BookingTime(refDay, endHour)
        ));
        return new BookingGroupBuilder()
                .setClassroom(classroomId)
                .setProfessor(professorEmail)
                .setActivity(type, description)
                .setPeriod(startDate, endDate)
                .setRecurrence(schedule)
                .build();
    }

    private static <T> List<T> collect(Iterator<T> it) {
        List<T> list = new ArrayList<>();
        while (it.hasNext()) {
            list.add(it.next());
        }
        return list;
    }
}
