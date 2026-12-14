package com.github.vpicariello.model.stream;

import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.time.LocalDate;

/**
 * {@code OutputStream} decorator. Extends {@code DataOutputStream} to add logic to write
 * more data types to the stream.
 */
public class BookerOutputStream extends DataOutputStream {

    /**
     * Creates a new instance of this object.
     *
     * @param out the stream to decorate
     */
    public BookerOutputStream(OutputStream out) {
        super(out);
    }

    /**
     * Writes a {@code LocalDate} to the stream.
     *
     * @param date the date
     * @throws IOException if an I/O error occurs
     * @pre {@code date != null}
     * @post {@code date} is written to stream
     */
    public void writeLocalDate(@NotNull LocalDate date) throws IOException {
        writeInt(date.getYear());
        writeByte(date.getMonthValue());
        writeByte(date.getDayOfMonth());
    }

    /**
     * Writes a {@link BookingHour} to the stream.
     *
     * @param hour the hour
     * @throws IOException if an I/O error occurs
     * @pre {@code hour != null}
     * @post {@code hour} is written to stream
     */
    public void writeBookingHour(@NotNull BookingHour hour) throws IOException {
        writeByte(hour.getHour());
        writeByte(hour.getMinute());
    }

    /**
     * Writes an {@code Enum} constant to the stream.
     *
     * @param value the enum constant
     * @throws IOException if an I/O error occurs
     * @pre {@code value != null}
     * @post {@code value} is written to stream
     */
    public void writeEnum(@NotNull Enum<?> value) throws IOException {
        writeUTF(value.name());
    }
}
