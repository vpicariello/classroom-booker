package com.github.vpicariello.model.settings;

import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Handles the serialization of the {@link Settings}.
 *
 * @author Vincenzo
 */
public class SettingsFileStorage extends PersistentFileStorage {

    /**
     * The settings to serialize.
     */
    private final Settings settings;

    /**
     * Creates a new {@link SettingsFileStorage}.
     *
     * @param settings the settings to serialize.
     * @param file     the file to save to.
     * @pre file != null
     */
    public SettingsFileStorage(@NotNull Settings settings, @NotNull File file) {
        super(file);
        this.settings = settings;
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
