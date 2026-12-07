package com.github.vpicariello.model.classroom;

import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Handles the serialization of data stored inside a {@link ClassroomRegistry}.
 *
 * @author Vincenzo
 */
public class ClassroomFileStorage extends PersistentFileStorage {

    /**
     * The registry that holds the data to serialize.
     */
    private final ClassroomRegistry registry;

    /**
     * Creates a new {@link ClassroomFileStorage}.
     *
     * @param registry the registry whose data is serialized.
     * @param file     the file to save to.
     * @pre file != null
     */
    public ClassroomFileStorage(@NotNull ClassroomRegistry registry, @NotNull File file) {
        super(file);
        this.registry = registry;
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
