package com.github.vpicariello.persistence;

import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.util.Collection;

/**
 * Implementation of {@link PersistentStorage} that serializes binary data to a file.
 *
 * @author Vincenzo
 */
public abstract class PersistentFileStorage implements PersistentStorage {

    /**
     * Executes a bulk write using all storages passed as arguments.
     * <p>
     * The bulk write executes a best-effort atomic write, i.e. either all writes happen or,
     * if an {@link IOException} is raised, no write happens and the storage state is unchanged;
     * however, if a rollback fails the files may not be restored correctly, but {@code .bak} files
     * are kept on the disk in case of a failure to restore the data manually.
     *
     * @pre {@code storages != null}
     * @post either all storages
     *
     * @param storages the storages to save atomically
     * @throws IOException if an I/O error occurred.
     * @see BulkWrite
     */
    public static void bulkSave(@NotNull Collection<PersistentFileStorage> storages) throws IOException {
        if (storages.isEmpty()) {
            return;
        }

        if (storages.size() == 1) {
            storages.iterator().next().save();
            return;
        }

        BulkWrite write = new BulkWrite(storages);
        write.execute();
    }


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
