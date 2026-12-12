package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.stream.BookerInputStream;
import com.github.vpicariello.model.stream.BookerOutputStream;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Handles the serialization of data stored inside a {@link BookingHandler}.
 *
 * @author Vincenzo
 */
public class BookingFileStorage extends PersistentFileStorage {

    /**
     * The handler that holds the booking data to serialize.
     */
    private final BookingHandler handler;

    /**
     * Creates a new {@link BookingFileStorage}.
     *
     * @param handler the handler whose data is serialized.
     * @param file    the file to save to.
     * @pre file != null
     */
    public BookingFileStorage(@NotNull BookingHandler handler, @NotNull File file) {
        super(file);
        this.handler = handler;
    }

    @Override
    protected void loadData(@NotNull InputStream stream) throws IOException {
        BookerInputStream in = new BookerInputStream(stream);

        // Single
        Set<SingleBooking> bookings = new HashSet<>();
        int singleAmount = in.readInt();

        if (singleAmount < 0) {
            throw new IOException("Invalid bookings amount: " + singleAmount + ".");
        }

        for (int i = 0; i < singleAmount; i++) {
            String classroomId = in.readUTF();
            String professorEmail = in.readUTF();
            String description = in.readUTF();
            ActivityType activityType = in.readEnum(ActivityType.class);

            LocalDate date = in.readLocalDate();
            BookingHour start = in.readBookingHour();
            BookingHour end = in.readBookingHour();

            try {
                bookings.add(new SingleBooking(
                        classroomId, professorEmail,
                        date, start, end,
                        description, activityType
                ));
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid booking data.", e);
            }
        }

        // Group
        Set<BookingGroup> groups = new HashSet<>();
        int groupAmount = in.readInt();

        if (groupAmount < 0) {
            throw new IOException("Invalid booking groups amount: " + groupAmount + ".");
        }

        for (int i = 0; i < groupAmount; i++) {
            String professorEmail = in.readUTF();
            String description = in.readUTF();
            ActivityType activityType = in.readEnum(ActivityType.class);

            BookingGroup group;
            try {
                group = new BookingGroup(professorEmail, description, activityType);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid booking group data.", e);
            }

            int entryAmount = in.readInt();
            if (entryAmount <= 0) {
                throw new IOException("Invalid booking group entries amount: " + entryAmount + ".");
            }

            for (int j = 0; j < entryAmount; j++) {
                String classroomId = in.readUTF();
                LocalDate date = in.readLocalDate();
                BookingHour start = in.readBookingHour();
                BookingHour end = in.readBookingHour();

                BookingRequest request;
                try {
                    request = group.add(classroomId, date, start, end);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid booking group entry data.", e);
                }

                if (!request.success()) {
                    throw new IOException("Found overlap in deserialized booking group entry.");
                }

                request.apply();
            }

            groups.add(group);
        }

        // Validate all deserialized bookings before mutating the target handler
        BookingHandler staged = new BookingHandler(Clock.systemUTC());
        for (SingleBooking booking : bookings) {
            BookingRequest request = staged.requestBooking(booking);
            if (!request.success()) {
                throw new IOException("Found overlap in deserialized booking.");
            }
            request.apply();
        }

        for (BookingGroup group : groups) {
            GroupBookingRequest request = staged.requestBooking(group);
            if (!request.success()) {
                throw new IOException("Found overlap in deserialized booking group.");
            }
            request.apply();
        }

        // Apply cleanly once validated
        handler.clearBookings();

        for (SingleBooking booking : bookings) {
            handler.requestBooking(booking).apply();
        }

        for (BookingGroup group : groups) {
            handler.requestBooking(group).apply();
        }
    }

    @Override
    protected void saveData(@NotNull OutputStream stream) throws IOException {
        BookerOutputStream out = new BookerOutputStream(stream);

        // Single
        int amount = 0;
        for (Booking booking : handler.getBookings()) {
            if (booking instanceof SingleBooking) {
                amount++;
            }
        }

        out.writeInt(amount);

        for (Booking booking : handler.getBookings()) {
            if (!(booking instanceof SingleBooking)) {
                continue;
            }

            out.writeUTF(booking.getClassroomId());
            out.writeUTF(booking.getProfessorEmail());
            out.writeUTF(booking.getDescription());
            out.writeEnum(booking.getActivityType());

            out.writeLocalDate(booking.getDate());
            out.writeBookingHour(booking.getStart().getHour());
            out.writeBookingHour(booking.getEnd().getHour());
        }

        // Group
        Set<BookingGroup> groups = handler.getBookingGroups();
        out.writeInt(groups.size());

        for (BookingGroup group : groups) {
            Collection<Booking> entries = group.getBookings().getValues();

            out.writeUTF(group.getProfessorEmail());
            out.writeUTF(group.getDescription());
            out.writeEnum(group.getActivityType());

            out.writeInt(entries.size());
            for (Booking booking : entries) {
                out.writeUTF(booking.getClassroomId());
                out.writeLocalDate(booking.getDate());
                out.writeBookingHour(booking.getStart().getHour());
                out.writeBookingHour(booking.getEnd().getHour());
            }
        }

    }
}
