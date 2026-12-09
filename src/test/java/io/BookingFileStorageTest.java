package io;

import com.github.vpicariello.model.booking.*;
import com.github.vpicariello.model.time.BookingHour;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
