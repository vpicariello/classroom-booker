package com.github.vpicariello.model.booking;

import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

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
    protected void loadData(@NotNull InputStream in) throws IOException {
        throw new UnsupportedOperationException("not yet implemented");
    }

    @Override
    protected void saveData(@NotNull OutputStream out) throws IOException {
        throw new UnsupportedOperationException("not yet implemented");
    }
}
