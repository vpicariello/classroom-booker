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

import java.io.IOException;
import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ArchiveTest {

    // Clock controllabile per simulare prenotazioni passate e future (V4, FI4.11)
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

    // Sottoclasse di test per isolare Archive dal disco e simulare errori I/O (FI5.5)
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
        // Partiamo da lunedì 7 dicembre 2026 alle 08:00
        clock = new MutableClock(LocalDateTime.of(MONDAY, LocalTime.of(8, 0)));
        archive = new TestableArchive(clock);
    }

    // 1. CRUD aule + rollback FI5.5 + cancellazione definitiva senza storico
    @Test
    void testClassroomCrudAndRollback() throws IOException {
        Classroom f01 = new Classroom("F-01", "Aula Magna", Building.F, 0, 200);
        archive.addClassroom(f01);

        assertEquals(f01, archive.getClassroom("F-01"));
        assertEquals(1, collect(archive.findClassroom("magna", null)).size());

        // Rollback su addClassroom
        archive.failOnSave = true;
        Classroom e14 = new Classroom("E-14", "Lab SW", Building.E, 1, 60);
        assertThrows(IOException.class, () -> archive.addClassroom(e14));
        assertNull(archive.getClassroom("E-14", true));

        // Rollback su updateClassroom
        Classroom updated = new Classroom("F-01", "Nuovo Nome", Building.A, 3, 50);
        assertThrows(IOException.class, () -> archive.updateClassroom(updated));
        assertEquals("Aula Magna", archive.getClassroom("F-01").getName());
        assertEquals(Building.F, archive.getClassroom("F-01").getBuilding());
        assertEquals(0, archive.getClassroom("F-01").getFloor());
        assertEquals(200, archive.getClassroom("F-01").getCapacity());

        // Update riuscito
        archive.failOnSave = false;
        archive.updateClassroom(updated);
        assertEquals("Nuovo Nome", archive.getClassroom("F-01").getName());
        assertEquals(50, archive.getClassroom("F-01").getCapacity());

        // Cancellazione definitiva (nessuna prenotazione passata)
        assertTrue(archive.deleteClassroom("F-01"));
        assertNull(archive.getClassroom("F-01", true));
        assertFalse(archive.deleteClassroom("INESISTENTE"));
    }

    // 2. Validazione email FI2.3 / FI2.4 + CRUD docenti + rollback FI5.5
    @Test
    void testProfessorEmailValidationAndRollback() throws Exception {
        // FI2.3: sintassi errata -> INVALID_SYNTAX
        assertEmailError("senzaChiocciola", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("a@b@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("mario rossi@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("@unisa.it", InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        assertEmailError("mario@unisa", InvalidEmailFormatException.Reason.INVALID_SYNTAX);

        // FI2.4: dominio diverso o sottodominio -> INVALID_DOMAIN
        assertEmailError("mario@gmail.com", InvalidEmailFormatException.Reason.INVALID_DOMAIN);
        assertEmailError("mario@studenti.unisa.it", InvalidEmailFormatException.Reason.INVALID_DOMAIN);

        // Dominio valido (case-insensitive)
        Professor rossi = new Professor("m.rossi@UNISA.IT", "Mario", "Rossi");
        archive.addProfessor(rossi);
        assertNotNull(archive.getProfessor("m.rossi@unisa.it"));
        assertEquals(1, collect(archive.findProfessor("rossi")).size());

        // Rollback addProfessor e updateProfessor
        archive.failOnSave = true;
        Professor bianchi = new Professor("l.bianchi@unisa.it", "Luca", "Bianchi");
        assertThrows(IOException.class, () -> archive.addProfessor(bianchi));
        assertNull(archive.getProfessor("l.bianchi@unisa.it", true));

        Professor rossiUpdated = new Professor("m.rossi@unisa.it", "Marco", "Verdi");
        assertThrows(IOException.class, () -> archive.updateProfessor(rossiUpdated));
        assertEquals("Mario", archive.getProfessor("m.rossi@unisa.it").getName());
        assertEquals("Rossi", archive.getProfessor("m.rossi@unisa.it").getSurname());

        // Update riuscito
        archive.failOnSave = false;
        archive.updateProfessor(rossiUpdated);
        assertEquals("Marco", archive.getProfessor("m.rossi@unisa.it").getName());
        assertEquals("Verdi", archive.getProfessor("m.rossi@unisa.it").getSurname());
    }

    // 3. Configurazione dominio email (UC20, FI5.7) + rollback FI5.5
    @Test
    void testEmailDomainSettingsAndRollback() throws Exception {
        assertEquals("unisa.it", archive.getEmailDomain());
        assertTrue(archive.isValidEmailDomain("unibo.it"));
        assertFalse(archive.isValidEmailDomain("unibo..it"));
        assertThrows(IllegalArgumentException.class, () -> archive.setEmailDomain(null));
        assertThrows(IllegalArgumentException.class, () -> archive.setEmailDomain("invalido"));

        // Rollback cambio dominio
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.setEmailDomain("unibo.it"));
        assertEquals("unisa.it", archive.getEmailDomain());

        // Cambio dominio riuscito: vale solo per nuovi docenti
        archive.failOnSave = false;
        archive.addProfessor(new Professor("old@unisa.it", "Vecchio", "Docente"));
        archive.setEmailDomain("unibo.it");
        assertEquals("unibo.it", archive.getEmailDomain());

        assertEmailError("new@unisa.it", InvalidEmailFormatException.Reason.INVALID_DOMAIN);
        archive.addProfessor(new Professor("new@unibo.it", "Nuovo", "Docente"));
        assertNotNull(archive.getProfessor("old@unisa.it"));
        assertNotNull(archive.getProfessor("new@unibo.it"));
    }

    // 4. Prenotazioni singole, serie ricorrenti, conflitti, alternative e rollback
    @Test
    void testSingleAndGroupBookingsAndRollback() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        Booking b1 = new SingleBooking(
                "F-01", "m.rossi@unisa.it", THURSDAY,
                BookingHour.fromTime(9, 0), BookingHour.fromTime(11, 0),
                "Lezione IDS", ActivityType.LESSON
        );

        // Rollback su apply() di prenotazione singola
        archive.failOnSave = true;
        BookingRequest reqFail = archive.requestBooking(b1);
        assertTrue(reqFail.success());
        assertThrows(IOException.class, reqFail::apply);
        assertEquals(0, collect(archive.findBookings(null)).size());

        // Inserimento riuscito + conflitto + findAlternatives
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

        // Rollback su removeBooking, poi rimozione riuscita
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.removeBooking(b1));
        assertEquals(1, collect(archive.findBookings(null)).size());

        archive.failOnSave = false;
        archive.removeBooking(b1);
        assertEquals(0, collect(archive.findBookings(null)).size());

        // Serie ricorrente (2 occorrenze: lunedì e giovedì 14:00-16:00)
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

        // Avanziamo a martedì: solo giovedì è futura -> removeFutureBookings lascia lunedì!
        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));
        archive.removeFutureBookings(group);
        assertEquals(1, collect(archive.findBookings(null)).size());

        archive.removeBookingGroup(group);
        assertEquals(0, collect(archive.findBookings(null)).size());
    }

    // 5. Ricerca aule disponibili (UC11, FI3.1, FI3.2)
    @Test
    void testFindAvailableClassrooms() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula F", Building.F, 0, 200));
        archive.addClassroom(new Classroom("E-14", "Lab E", Building.E, 1, 60));
        archive.addClassroom(new Classroom("A-01", "Aula A", Building.A, 0, 20));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        // Occupiamo F-01 giovedì 9:00-11:00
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

        // Senza capienza minima: A-01 e E-14 in ordine di codice (F-01 è occupata)
        List<Classroom> free = archive.findAvailableClassrooms(query, null);
        assertEquals(2, free.size());
        assertEquals("A-01", free.get(0).getId());
        assertEquals("E-14", free.get(1).getId());

        // Con capienza minima 50: solo E-14
        List<Classroom> freeBig = archive.findAvailableClassrooms(query, 50);
        assertEquals(1, freeBig.size());
        assertEquals("E-14", freeBig.get(0).getId());

        // Capienza non valida
        assertThrows(IllegalArgumentException.class, () -> archive.findAvailableClassrooms(query, 0));
        assertThrows(IllegalArgumentException.class, () -> archive.findAvailableClassrooms(query, -10));
    }

    // 6. Cancellazione aula con storico (FI4.11) + rollback multi-file (FI5.5)
    @Test
    void testDeleteClassroomWithPastAndFutureBookingsAndRollback() throws Exception {
        archive.addClassroom(new Classroom("F-01", "Aula Magna", Building.F, 0, 200));
        archive.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        // Alle 08:00 di lunedì inseriamo una prenotazione lunedì 09:00-11:00 e una giovedì 09:00-11:00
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

        // Avanziamo a martedì: ora lunedì è PASSATA, giovedì è FUTURA
        clock.setTime(LocalDateTime.of(TUESDAY, LocalTime.of(12, 0)));
        assertEquals(1, archive.countFutureBookingsForClassroom("F-01"));

        // Rollback su errore salvataggio: aula resta attiva e prenotazione futura ripristinata!
        archive.failOnSave = true;
        assertThrows(IOException.class, () -> archive.deleteClassroom("F-01"));
        assertNotNull(archive.getClassroom("F-01"));
        assertEquals(1, archive.countFutureBookingsForClassroom("F-01"));

        // Cancellazione riuscita: logica (FI4.11), futura eliminata, passata conservata
        archive.failOnSave = false;
        assertTrue(archive.deleteClassroom("F-01"));
        assertNull(archive.getClassroom("F-01"));
        assertNotNull(archive.getClassroom("F-01", true));
        assertTrue(archive.getClassroom("F-01", true).isDeleted());
        assertEquals(0, archive.countFutureBookingsForClassroom("F-01"));
        assertEquals(1, collect(archive.findBookings(null)).size());
    }

    // 7. Cancellazione docente con storico (FI4.11) + rollback multi-file (FI5.5)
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

        // Cancellazione logica riuscita
        archive.failOnSave = false;
        assertTrue(archive.deleteProfessor("m.rossi@unisa.it"));
        assertNull(archive.getProfessor("m.rossi@unisa.it"));
        assertNotNull(archive.getProfessor("m.rossi@unisa.it", true));
        assertTrue(archive.getProfessor("m.rossi@unisa.it", true).isDeleted());
        assertEquals(0, archive.countFutureBookingsForProfessor("m.rossi@unisa.it"));
        assertEquals(1, collect(archive.findBookings(null)).size());
    }

    // 8. Argomenti null -> IllegalArgumentException (convenzione di team)
    @Test
    void testNullArgumentsThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Archive(null));
        assertThrows(IllegalArgumentException.class, () -> new Archive(clock, null));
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