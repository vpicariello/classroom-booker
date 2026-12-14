package com.github.vpicariello.model.stream;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * {@code InputStream} decorator. Extends {@code DataInputStream} to add logic to read
 * more data types from the stream.
 */
public class BookerInputStream extends DataInputStream {

    /**
     * Creates a new instance of this object.
     *
     * @param in the stream to decorate
     */
    public BookerInputStream(@NotNull InputStream in) {
        super(in);
    }


    /**
     * Reads a {@code LocalDate} from the stream.
     *
     * @return the read date
     * @throws IOException if an I/O error occurs
     * @post a date is read from the stream
     */
    @NotNull
    public LocalDate readLocalDate() throws IOException {
        try {
            return LocalDate.of(readInt(), readByte(), readByte());
        } catch (DateTimeException e) {
            throw new IOException("Invalid date in stream.", e);
        }
    }

    /**
     * Reads a {@link BookingHour} from the stream.
     *
     * @return the read booking hour
     * @throws IOException if an I/O error occurs
     * @post a booking hour is read from the stream
     */
    @NotNull
    public BookingHour readBookingHour() throws IOException {
        try {
            return BookingHour.fromTime(readByte(), readByte());
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid booking hour in stream.", e);
        }
    }


    /**
     * Reads an {@link Enum} constant from the stream.
     *
     * @param enumType the enum class
     * @param <T> the type of the enum
     * @return the read constant
     * @throws IOException if an I/O error occurs
     * @post an enum constant is read from the stream
     */
    @NotNull
    public <T extends Enum<T>> T readEnum(@NotNull Class<T> enumType) throws IOException {
        try {
            return Enum.valueOf(enumType, readUTF());
        } catch (IllegalArgumentException e) {
            throw new IOException(e);
        }
    }

}
