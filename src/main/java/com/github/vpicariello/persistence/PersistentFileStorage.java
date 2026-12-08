package com.github.vpicariello.persistence;

import org.jetbrains.annotations.NotNull;

import java.io.*;

/**
 * Implementation of {@link PersistentStorage} that serializes binary data to a file.
 *
 * @author Vincenzo
 */
public abstract class PersistentFileStorage implements PersistentStorage {

    /**
     * @brief the file where data is serialized
     */
    private final File file;

    /**
     * Creates a new {@link PersistentFileStorage}.
     *
     * @param file the file to save to.
     * @pre file != null
     */
    public PersistentFileStorage(@NotNull File file) {
        this.file = file;
    }

    @Override
    public void save() throws IOException {
        //noinspection IOStreamConstructor
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
            saveData(out);
        }
    }


    @Override
    public void load() throws IOException {
        //noinspection IOStreamConstructor
        try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
            loadData(in);
        }
    }

    /**
     * Called when {@link PersistentFileStorage#load()} is called after the file stream has been opened
     *
     * @param in the input stream coming from the file
     * @throws IOException if an IOException occurs while loading
     * @pre in != null
     * @post data has been loaded from the stream
     */
    protected abstract void loadData(@NotNull InputStream in) throws IOException;


    /**
     * Called when {@link PersistentFileStorage#save()} is called after the file stream has been opened
     *
     * @param out the output stream going to the file
     * @throws IOException if an IOException occurs while loading
     * @pre out != null
     * @post data has been written to the stream
     */
    protected abstract void saveData(@NotNull OutputStream out) throws IOException;

    /**
     * Returns the file where data will be stored.
     *
     * @return the file
     */
    @NotNull
    public File getFile() {
        return file;
    }
}
