package com.github.vpicariello.model;

import com.github.vpicariello.model.booking.*;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.professor.InvalidEmailFormatException;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ArchiveTest {

    // Controllable clock to test past and future bookings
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

    // Test subclass to avoid touching disk and simulate save errors
    private static class TestableArchive extends Archive {
        boolean failOnSave = false;

        TestableArchive(Clock clock) {
            super(clock);
        }

        @Override
        public void saveClassrooms() throws IOException {
            if (failOnSave) throw new IOException("Simulated classroom save error");
        }

        @Override
        public void saveProfessors() throws IOException {
            if (failOnSave) throw new IOException("Simulated professor save error");
        }

        @Override
        public void saveBookings() throws IOException {
            if (failOnSave) throw new IOException("Simulated booking save error");
        }

        @Override
        public void saveSettings() throws IOException {
            if (failOnSave) throw new IOException("Simulated settings save error");
        }

        @Override
        protected void bulkSave(@NotNull List<PersistentFileStorage> storages) throws IOException {
            if (failOnSave) throw new IOException("Simulated bulk save error");
        }
    }

    private MutableClock clock;
    private TestableArchive archive;

    private final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private final LocalDate TUESDAY = LocalDate.of(2026, 12, 8);
    private final LocalDate THURSDAY = LocalDate.of(2026, 12, 10);

    @BeforeEach
    void setUp() {
        // Start on Monday 2026-12-07 at 08:00
        clock = new MutableClock(LocalDateTime.of(MONDAY, LocalTime.of(8, 0)));
        archive = new TestableArchive(clock);
    }

    // Classroom CRUD, rollback on save error, and permanent delete
    @Test
    void testClassroomCrudAndRollback() throws IOException {
        Classroom f01 = new Classroom("F-01", "Aula Magna", Building.F, 0, 200);
        archive.addClassroom(f01);

        assertEquals(f01, archive.getClassroom("F-01"));
        assertEquals(1, collect(archive.findClassroom("magna", null)).size());

        // Rollback on addClassroom
        archive.failOnSave = true;
        Classroom e14 = new Classroom("E-14", "Lab SW", Building.E, 1, 60);
        assertThrows(IOException.class, () -> archive.addClassroom(e14));
        assertNull(archive.getClassroom("E-14", true));

        // Rollback on updateClassroom
        Classroom updated = new Classroom("F-01", "Nuovo Nome", Building.A, 3, 50);
        assertThrows(IOException.class, () -> archive.updateClassroom(updated));
        assertEquals("Aula Magna", archive.getClassroom("F-01").getName());
        assertEquals(Building.F, archive.getClassroom("F-01").getBuilding());
        assertEquals(0, archive.getClassroom("F-01").getFloor());
        assertEquals(200, archive.getClassroom("F-01").getCapacity());

        // Successful update
        archive.failOnSave = false;
        archive.updateClassroom(updated);
        assertEquals("Nuovo Nome", archive.getClassroom("F-01").getName());
        assertEquals(50, archive.getClassroom("F-01").getCapacity());

        // Permanent delete when there are no past bookings
        assertTrue(archive.deleteClassroom("F-01"));
        assertNull(archive.getClassroom("F-01", true));
        assertFalse(archive.deleteClassroom("INESISTENTE"));
    }

    // Professor email validation, CRUD, and rollback
    @Test
    void testProfessorEmailValidationAndRollback() throws Exception {
        // Invalid email syntax
        assertEmailError("senzaChiocciola", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("a@b@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("mario rossi@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("mario@unisa", InvalidEmailFormatException.Reason.INVALID_SYNTAX);

        // Wrong domain or subdomain
        assertEmailError("mario@gmail.com", InvalidEmailFormatException.Reason.INVALID_DOMAIN);
        assertEmailError("mario@studenti.unisa.it", InvalidEmailFormatException.Reason.INVALID_DOMAIN);

        // Valid domain (case-insensitive)
        Professor rossi = new Professor("m.rossi@UNISA.IT", "Mario", "Rossi");
        archive.addProfessor(rossi);
        assertNotNull(archive.getProfessor("m.rossi@unisa.it"));
        assertEquals(1, collect(archive.findProfessor("rossi")).size());

        // Rollback on addProfessor and updateProfessor
        archive.failOnSave = true;
        Professor bianchi = new Professor("l.bianchi@unisa.it", "Luca", "Bianchi");
        assertThrows(IOException.class, () -> archive.addProfessor(bianchi));
        assertNull(archive.getProfessor("l.bianchi@unisa.it", true));

        Professor rossiUpdated = new Professor("m.rossi@unisa.it", "Marco", "Verdi");
        assertThrows(IOException.class, () -> archive.updateProfessor(rossiUpdated));
        assertEquals("Mario", archive.getProfessor("m.rossi@unisa.it").getName());
        assertEquals("Rossi", archive.getProfessor("m.rossi@unisa.it").getSurname());

        // Successful update
        archive.failOnSave = false;
        archive.updateProfessor(rossiUpdated);
        assertEquals("Marco", archive.getProfessor("m.rossi@unisa.it").getName());
        assertEquals("Verdi", archive.getProfessor("m.rossi@unisa.it").getSurname());
    }

    // Email domain settings and rollback
    @Test
    void testEmailDomainSettingsAndRollback() throws Exception {
        assertEquals("unisa.it", archive.getEmailDomain());
        assertTrue(archive.isValidEmailDomain("unibo.it"));
        assertFalse(archive.isValidEmailDomain("unibo..it"));
        assertThrows(IllegalArgumentException.class, () -> archive.setEmailDomain(null));
        assertThrows(IllegalArgumentException.class, () -> archive.setEmailDomain("invalido"));

        // Rollback on domain change
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.setEmailDomain("unibo.it"));
        assertEquals("unisa.it", archive.getEmailDomain());

        // Domain change applies only to new professors
        archive.failOnSave = false;
        archive.addProfessor(new Professor("old@unisa.it", "Vecchio", "Docente"));
        archive.setEmailDomain("unibo.it");
        assertEquals("unibo.it", archive.getEmailDomain());

        assertEmailError("new@unisa.it", InvalidEmailFormatException.Reason.INVALID_DOMAIN);
        archive.addProfessor(new Professor("new@unibo.it", "Nuovo", "Docente"));
        assertNotNull(archive.getProfessor("old@unisa.it"));
        assertNotNull(archive.getProfessor("new@unibo.it"));
    }

    // Single and recurring bookings, conflicts, alternatives, and rollback
    @Test
    void testSingleAndGroupBookingsAndRollback() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        Booking b1 = new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Lezione IDS", ActivityType.LESSON
        );

        // Rollback on single booking apply
        archive.failOnSave = true;
        BookingRequest reqFail = archive.requestBooking(b1);
        assertTrue(reqFail.success());
        assertThrows(IOException.class, reqFail::apply);
        assertEquals(0, collect(archive.findBookings(null)).size());

        // Successful booking, conflict, and alternatives
        archive.failOnSave = false;
        BookingRequest reqOk = archive.requestBooking(b1);
        assertTrue(reqOk.success());
        assertThrows(IllegalArgumentException.class, () -> archive.findAlternatives(reqOk));
        reqOk.apply();
        assertEquals(1, collect(archive.findBookings(null)).size());
        assertEquals(1, collect(archive.findBookings(b -> b.getClassroomId().equals("F-01"))).size());

        Booking overlapping = new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(10, 0), BookingHour.fromTime(12, 0),
                "Conflitto", ActivityType.EXAM
        );
        BookingRequest conflict = archive.requestBooking(overlapping);
        assertFalse(conflict.success());
        assertTrue(archive.findAlternatives(conflict).isEmpty());

        // Rollback on removeBooking, then successful removal
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.removeBooking(b1));
        assertEquals(1, collect(archive.findBookings(null)).size());

        archive.failOnSave = false;
        archive.removeBooking(b1);
        assertEquals(0, collect(archive.findBookings(null)).size());

        // Recurring series (2 Mondays, 14:00-16:00)
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        BookingTimeInterval slot = new BookingTimeInterval(
                new BookingTime(MONDAY, BookingHour.fromTime(14, 0)),
                new BookingTime(MONDAY, BookingHour.fromTime(16, 0))
        );
        schedule.put(DayOfWeek.MONDAY, slot);

        BookingGroup group = new BookingGroupBuilder()
                .setClassroom("F-01")
                .setProfessor("m.rossi@unisa.it")
                .setActivity(ActivityType.LESSON, "Corso IDS")
                .setPeriod(MONDAY, MONDAY.plusWeeks(1))
                .setRecurrence(schedule)
                .build();

        GroupBookingRequest groupReq = archive.requestBooking(group);
        assertTrue(groupReq.success());
        groupReq.apply();
        assertEquals(2, collect(archive.findBookings(null)).size());

        // Move to Tuesday: only the second Monday is in the future
        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));
        archive.removeFutureBookings(group);
        assertEquals(1, collect(archive.findBookings(null)).size());

        archive.removeBookingGroup(group);
        assertEquals(0, collect(archive.findBookings(null)).size());
    }

    // Finding available classrooms
    @Test
    void testFindAvailableClassrooms() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula F", Building.F, 0, 200));
        archive.addClassroom(new Classroom("E-14", "Lab E", Building.E, 1, 60));
        archive.addClassroom(new Classroom("A-01", "Aula A", Building.A, 0, 20));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        // Book F-01 on Thursday 9:00-11:00
        Booking b = new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Lezione", ActivityType.LESSON
        );
        archive.requestBooking(b).apply();

        BookingTimeInterval query = new BookingTimeInterval(
                new BookingTime(THURSDAY, BookingHour.fromTime(9, 30)),
                new BookingTime(THURSDAY, BookingHour.fromTime(10, 30))
        );

        // No minimum capacity: A-01 and E-14 sorted by code
        List<Classroom> free = archive.findAvailableClassrooms(query, null);
        assertEquals(2, free.size());
        assertEquals("A-01", free.get(0).getId());
        assertEquals("E-14", free.get(1).getId());

        // Minimum capacity 50: only E-14
        List<Classroom> freeBig = archive.findAvailableClassrooms(query, 50);
        assertEquals(1, freeBig.size());
        assertEquals("E-14", freeBig.get(0).getId());

        // Invalid capacity
        assertThrows(IllegalArgumentException.class, () -> archive.findAvailableClassrooms(query, 0));
        assertThrows(IllegalArgumentException.class, () -> archive.findAvailableClassrooms(query, -10));
    }

    // Delete classroom with past/future bookings and rollback
    @Test
    void testDeleteClassroomWithPastAndFutureBookingsAndRollback() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        // Add a Monday booking and a Thursday booking
        archive.requestBooking(new SingleBooking(
                "F-01", "m.rossi@unisa.it", MONDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Passata poi", ActivityType.LESSON
        )).apply();
        archive.requestBooking(new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Futura", ActivityType.LESSON
        )).apply();

        // Move to Tuesday: Monday is now past, Thursday is future
        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));
        assertEquals(1, archive.countFutureBookingsForClassroom("F-01"));

        // Rollback on save error keeps classroom active and restores future booking
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.deleteClassroom("F-01"));
        assertNotNull(archive.getClassroom("F-01"));
        assertEquals(1, archive.countFutureBookingsForClassroom("F-01"));

        // Logical delete removes future booking and keeps past one
        archive.failOnSave = false;
        assertTrue(archive.deleteClassroom("F-01"));
        assertNull(archive.getClassroom("F-01"));
        assertNotNull(archive.getClassroom("F-01", true));
        assertTrue(archive.getClassroom("F-01", true).isDeleted());
        assertEquals(0, archive.countFutureBookingsForClassroom("F-01"));
        assertEquals(1, collect(archive.findBookings(null)).size());
    }

    // Delete professor with past/future bookings and rollback
    @Test
    void testDeleteProfessorWithPastAndFutureBookingsAndRollback() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        archive.requestBooking(new SingleBooking(
                "F-01", "m.rossi@unisa.it", MONDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Passata poi", ActivityType.LESSON
        )).apply();
        archive.requestBooking(new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Futura", ActivityType.LESSON
        )).apply();

        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));
        assertEquals(1, archive.countFutureBookingsForProfessor("m.rossi@unisa.it"));

        // Rollback
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.deleteProfessor("m.rossi@unisa.it"));
        assertNotNull(archive.getProfessor("m.rossi@unisa.it"));
        assertEquals(1, archive.countFutureBookingsForProfessor("m.rossi@unisa.it"));

        // Logical delete
        archive.failOnSave = false;
        assertTrue(archive.deleteProfessor("m.rossi@unisa.it"));
        assertNull(archive.getProfessor("m.rossi@unisa.it"));
        assertNotNull(archive.getProfessor("m.rossi@unisa.it", true));
        assertTrue(archive.getProfessor("m.rossi@unisa.it", true).isDeleted());
        assertEquals(0, archive.countFutureBookingsForProfessor("m.rossi@unisa.it"));
        assertEquals(1, collect(archive.findBookings(null)).size());
    }

    // Null arguments throw IllegalArgumentException
    @Test
    void testNullArgumentsThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Archive(null));
        assertThrows(IllegalArgumentException.class, () -> new Archive(clock, (File) null));
        assertThrows(IllegalArgumentException.class, () -> archive.getClassroom(null));
        assertThrows(IllegalArgumentException.class, () -> archive.addClassroom(null));
        assertThrows(IllegalArgumentException.class, () -> archive.updateClassroom(null));
        assertThrows(IllegalArgumentException.class, () -> archive.deleteClassroom(null));
        assertThrows(IllegalArgumentException.class, () -> archive.getProfessor(null));
        assertThrows(IllegalArgumentException.class, () -> archive.addProfessor(null));
        assertThrows(IllegalArgumentException.class, () -> archive.updateProfessor(null));
        assertThrows(IllegalArgumentException.class, () -> archive.deleteProfessor(null));
        assertThrows(IllegalArgumentException.class, () -> archive.requestBooking((Booking) null));
        assertThrows(IllegalArgumentException.class, () -> archive.requestBooking((BookingGroup) null));
        assertThrows(IllegalArgumentException.class, () -> archive.findAvailableClassrooms(null, null));
        assertThrows(IllegalArgumentException.class, () -> archive.isValidEmailDomain(null));
    }

    @Test
    void testClearArchiveAndDiscardOrphanedBookingsFI54FI56() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula F", Building.F, 0, 120));
        archive.addClassroom(new Classroom("DEL-01", "Aula Cancellata", Building.A, 1, 50, true));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));
        archive.addProfessor(new Professor("del.prof@unisa.it", "Ex", "Docente", true));

        // Valid booking (active classroom + active professor)
        Booking validBooking = new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Valida", ActivityType.LESSON
        );
        // Valid past booking referencing logically deleted classroom and professor (FI4.11)
        Booking validDeletedRefs = new SingleBooking(
                "DEL-01", "del.prof@unisa.it", MONDAY,
                BookingHour.fromTime(8, 0), BookingHour.fromTime(10, 0),
                "Storica", ActivityType.SEMINAR
        );
        // Orphaned booking referencing missing classroom
        Booking missingClassroomBooking = new SingleBooking(
                "MISSING-ROOM", "m.rossi@unisa.it", MONDAY,
                BookingHour.fromTime(11, 0), BookingHour.fromTime(13, 0),
                "Aula assente", ActivityType.EXAM
        );
        // Orphaned booking referencing missing professor
        Booking missingProfessorBooking = new SingleBooking(
                "F-01", "missing.prof@unisa.it", THURSDAY,
                BookingHour.fromTime(14, 0), BookingHour.fromTime(16, 0),
                "Docente assente", ActivityType.OTHER
        );

        archive.requestBooking(validBooking).apply();
        archive.requestBooking(validDeletedRefs).apply();
        archive.requestBooking(missingClassroomBooking).apply();
        archive.requestBooking(missingProfessorBooking).apply();

        assertTrue(archive.hasBookingsWithMissingClassroom());
        assertTrue(archive.hasBookingsWithMissingProfessor());

        // Recovery operations must not save to disk (FI5.10)
        archive.failOnSave = true;
        int discarded = archive.discardOrphanedBookings();
        assertEquals(2, discarded);
        assertFalse(archive.hasBookingsWithMissingClassroom());
        assertFalse(archive.hasBookingsWithMissingProfessor());

        List<Booking> remaining = collect(archive.findBookings(null));
        assertEquals(2, remaining.size());
        assertTrue(remaining.contains(validBooking));
        assertTrue(remaining.contains(validDeletedRefs));

        // Clear archive resets classrooms, professors, and bookings without touching disk
        archive.clearArchive();
        assertNull(archive.getClassroom("F-01", true));
        assertNull(archive.getProfessor("m.rossi@unisa.it", true));
        assertEquals(0, collect(archive.findBookings(null)).size());
    }

    @Test
    void testLoadAllWithMissingCorruptedAndPartialArchive(@TempDir Path tempDir) throws Exception {
        File folder = tempDir.toFile();

        // Empty folder: all files missing -> no failed loads (FI5.3)
        Archive emptyLoaded = new Archive(clock, folder);
        assertTrue(emptyLoaded.loadAll().isEmpty());

        // Populate and save a full archive
        Archive writer = new Archive(clock, folder);
        writer.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        writer.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));
        writer.setEmailDomain("unibo.it");
        writer.requestBooking(new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Lezione", ActivityType.LESSON
        )).apply();

        // Full valid load succeeds with empty failure list (FI5.1)
        Archive validReloaded = new Archive(clock, folder);
        assertTrue(validReloaded.loadAll().isEmpty());
        assertNotNull(validReloaded.getClassroom("F-01"));
        assertNotNull(validReloaded.getProfessor("m.rossi@unisa.it"));
        assertEquals(1, collect(validReloaded.findBookings(null)).size());
        assertEquals("unibo.it", validReloaded.getEmailDomain());

        // Corrupt classrooms.bin -> FailedLoad for CLASSROOMS (non-missing)
        Files.write(tempDir.resolve(Archive.StorageType.CLASSROOMS.getFileName()), new byte[]{1, 2, 3});
        Archive corruptedReloaded = new Archive(clock, folder);
        List<Archive.FailedLoad> corruptedFailures = corruptedReloaded.loadAll();
        assertEquals(1, corruptedFailures.size());
        assertEquals(Archive.StorageType.CLASSROOMS, corruptedFailures.get(0).getStorageType());
        assertFalse(corruptedFailures.get(0).isMissingFile());
        assertEquals(1, corruptedReloaded.discardOrphanedBookings());
        assertEquals(0, collect(corruptedReloaded.findBookings(null)).size());

        // Delete classrooms.bin while bookings.bin has bookings -> FailedLoad for CLASSROOMS (missing file, FI5.4)
        Files.delete(tempDir.resolve(Archive.StorageType.CLASSROOMS.getFileName()));
        Archive partialReloaded = new Archive(clock, folder);
        List<Archive.FailedLoad> partialFailures = partialReloaded.loadAll();
        assertEquals(1, partialFailures.size());
        assertEquals(Archive.StorageType.CLASSROOMS, partialFailures.get(0).getStorageType());
        assertTrue(partialFailures.get(0).isMissingFile());

        // Null guards
        assertThrows(IllegalArgumentException.class, () -> new Archive(clock, (File) null));
        assertThrows(IllegalArgumentException.class, () -> new Archive.FailedLoad(null, new IOException()));
        assertThrows(IllegalArgumentException.class, () -> new Archive.FailedLoad(Archive.StorageType.BOOKINGS, null));
        assertTrue(new Archive.FailedLoad(Archive.StorageType.SETTINGS, new FileNotFoundException()).isMissingFile());
        assertEquals("settings.txt", Archive.StorageType.SETTINGS.getFileName());
    }

    private void assertEmailError(String badEmail, InvalidEmailFormatException.Reason expectedReason) {
        Professor p = new Professor(badEmail, "Nome", "Cognome");
        InvalidEmailFormatException ex = assertThrows(
                InvalidEmailFormatException.class,
                () -> archive.addProfessor(p)
        );
        assertEquals(expectedReason, ex.getReason());
        assertEquals(badEmail, ex.getEmail());
    }

    private <T> List<T> collect(Iterator<T> it) {
        List<T> list = new ArrayList<>();
        while (it.hasNext()) {
            list.add(it.next());
        }
        return list;
    }
}