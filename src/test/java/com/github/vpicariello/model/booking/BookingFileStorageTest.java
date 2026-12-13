package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class BookingFileStorageTest {

    @TempDir
    Path tempDir;

    private BookingHandler handler;
    private BookingFileStorage storage;
    private File file;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                LocalDate.of(2000, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                ZoneOffset.UTC
        );

        file = tempDir.resolve("bookings.bin").toFile();
        handler = new BookingHandler(clock);
        storage = new BookingFileStorage(handler, file);
    }

    @Test
    void testLoadedBookingFieldsMatch() throws IOException {
        SingleBooking booking = new SingleBooking(
                "room",
                "example@example.com",
                LocalDate.of(2000, 1, 10),
                BookingHour.fromString("8:00"),
                BookingHour.fromString("9:00"),
                "lesson",
                ActivityType.LESSON
        );

        handler.requestBooking(booking).apply();

        storage.save();
        storage.load();

        Set<Booking> bookings = handler.getBookings();

        // Check if booking is loaded
        assertEquals(1, bookings.size());
        assertTrue(bookings.contains(booking));

        // Check if booking fields are correctly loaded
        Booking loaded = bookings.iterator().next();
        testBookingFieldsEqual(booking, loaded);
    }

    @Test
    void testLoadedGroupFieldsMatch() throws IOException {
        BookingGroup group = new BookingGroup(
                "example@example.com",
                "description",
                ActivityType.LESSON
        );

        group.add(
                "room",
                LocalDate.of(2000, 1, 10),
                BookingHour.fromString("9:00"),
                BookingHour.fromString("10:00")
        ).apply();

        Booking booking = group.getBookings().getValues().iterator().next();
        handler.requestBooking(group).apply();

        storage.save();
        storage.load();

        Set<BookingGroup> groups = handler.getBookingGroups();
        Set<Booking> bookings = handler.getBookings();

        // Check if booking and booking group are loaded
        assertEquals(1, bookings.size());
        assertEquals(1, groups.size());

        BookingGroup loadedGroup = groups.iterator().next();
        Booking loadedBooking = loadedGroup.getBookings().getValues().iterator().next();

        assertEquals(group.getProfessorEmail(), loadedGroup.getProfessorEmail());
        assertEquals(group.getDescription(), loadedGroup.getDescription());
        assertEquals(group.getActivityType(), loadedGroup.getActivityType());

        testBookingFieldsEqual(booking, loadedBooking);
    }

    @Test
    void testSaveAndLoadEmptyHandler() throws IOException {
        storage.save();
        storage.load();

        assertTrue(handler.getBookings().isEmpty());
        assertTrue(handler.getBookingGroups().isEmpty());
    }

    @Test
    void testOverwriteExistingFile() throws IOException {
        SingleBooking first = new SingleBooking(
                "room-1",
                "first@example.com",
                LocalDate.of(2000, 1, 10),
                BookingHour.fromString("8:00"),
                BookingHour.fromString("9:00"),
                "initial",
                ActivityType.LESSON
        );
        handler.requestBooking(first).apply();
        storage.save();

        Clock laterClock = Clock.fixed(
                LocalDate.of(2000, 1, 2).atStartOfDay(ZoneOffset.UTC).toInstant(),
                ZoneOffset.UTC
        );
        BookingHandler replacementHandler = new BookingHandler(laterClock);
        BookingFileStorage replacementStorage = new BookingFileStorage(replacementHandler, file);

        SingleBooking second = new SingleBooking(
                "room-2",
                "second@example.com",
                LocalDate.of(2000, 1, 13),
                BookingHour.fromString("11:00"),
                BookingHour.fromString("12:00"),
                "updated",
                ActivityType.EXAM
        );
        replacementHandler.requestBooking(second).apply();
        replacementStorage.save();

        BookingHandler reloadedHandler = new BookingHandler(laterClock);
        BookingFileStorage reloadedStorage = new BookingFileStorage(reloadedHandler, file);
        reloadedStorage.load();

        assertEquals(1, reloadedHandler.getBookings().size());
        assertTrue(reloadedHandler.getBookings().contains(second));
        assertFalse(reloadedHandler.getBookings().contains(first));
    }

    @Test
    void testLoadNonExistentFile() {
        File missingFile = tempDir.resolve("missing.bin").toFile();
        BookingFileStorage missingStorage = new BookingFileStorage(handler, missingFile);

        assertThrows(FileNotFoundException.class, missingStorage::load);
    }

    @Test
    void testLoadCorruptedFile() throws IOException {
        File badFile = tempDir.resolve("corrupt.bin").toFile();
        Files.write(badFile.toPath(), "not-valid-binary-data".getBytes(StandardCharsets.UTF_8));
        BookingFileStorage badStorage = new BookingFileStorage(handler, badFile);

        assertThrows(IOException.class, badStorage::load);
    }

    @Test
    void testMultipleBookingsAndGroupPreserved() throws IOException {
        SingleBooking single = new SingleBooking(
                "room-a",
                "prof.a@unisa.it",
                LocalDate.of(2000, 1, 10),
                BookingHour.fromString("8:00"),
                BookingHour.fromString("9:00"),
                "lecture",
                ActivityType.LESSON
        );
        handler.requestBooking(single).apply();

        BookingGroup group = new BookingGroup(
                "prof.b@unisa.it",
                "seminar series",
                ActivityType.SEMINAR
        );
        group.add(
                "room-b",
                LocalDate.of(2000, 1, 11),
                BookingHour.fromString("10:00"),
                BookingHour.fromString("12:00")
        ).apply();
        group.add(
                "room-b",
                LocalDate.of(2000, 1, 12),
                BookingHour.fromString("10:00"),
                BookingHour.fromString("12:00")
        ).apply();
        handler.requestBooking(group).apply();

        storage.save();

        Clock advancedClock = Clock.fixed(
                LocalDate.of(2000, 2, 1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                ZoneOffset.UTC
        );
        BookingHandler freshHandler = new BookingHandler(advancedClock);
        BookingFileStorage freshStorage = new BookingFileStorage(freshHandler, file);
        freshStorage.load();

        assertEquals(3, freshHandler.getBookings().size());
        assertEquals(1, freshHandler.getBookingGroups().size());
        assertEquals(2, freshHandler.getBookingGroups().iterator().next().getBookings().getValues().size());
    }

    /**
     * Tests if the fields of the two bookings match
     *
     * @param expected the expected booking
     * @param loaded the booking loaded
     */
    private void testBookingFieldsEqual(Booking expected, Booking loaded) {
        assertEquals(expected.getClassroomId(), loaded.getClassroomId());
        assertEquals(expected.getProfessorEmail(), loaded.getProfessorEmail());
        assertEquals(expected.getStart(), loaded.getStart());
        assertEquals(expected.getEnd(), loaded.getEnd());
        assertEquals(expected.getDescription(), loaded.getDescription());
        assertEquals(expected.getActivityType(), loaded.getActivityType());
    }
}