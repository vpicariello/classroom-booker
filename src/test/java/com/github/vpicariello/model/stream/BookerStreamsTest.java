package com.github.vpicariello.model.stream;

import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.time.BookingHour;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class BookerStreamsTest {

    BookerInputStream in;
    BookerOutputStream out;

    @BeforeEach
    public void before() {
        // Setup so 'out' writes to the memory area where 'in' reads.
        // This allows to write a value to 'out' and read it from 'in' and then check if they match.

        ByteArrayOutputStream byteOut = new ByteArrayOutputStream() {
            @Override
            public synchronized byte @NotNull [] toByteArray() {
                return buf; // Return the underlying buffer instead of a copy
            }
        };

        this.out = new BookerOutputStream(byteOut);
        this.in = new BookerInputStream(new InputStream() {
            int index = 0;

            @Override
            public int read() throws IOException {
                return byteOut.toByteArray()[index++] & 0xFF;
            }
        });
    }

    @Test
    public void testSerializeDate() throws IOException {
        LocalDate date = LocalDate.of(2000, 1, 1);
        out.writeLocalDate(date);
        assertEquals(date, in.readLocalDate());
    }

    @Test
    public void testSerializeHour() throws IOException {
        for (BookingHour hour : BookingHour.HOURS) {
            out.writeBookingHour(hour);
            assertEquals(hour, in.readBookingHour());
        }
    }

    @Test
    public void testSerializeEnum() throws IOException {
        // Test with a random enum
        for (Building building : Building.VALUES) {
            out.writeEnum(building);
            assertEquals(building, in.readEnum(Building.class));
        }
    }
}
