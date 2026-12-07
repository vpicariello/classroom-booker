package com.github.vpicariello.persistence;

import java.io.IOException;

/**
 * Interface implemented by classes that offer persistent storage.
 *
 * @author Vincenzo
 */
public interface PersistentStorage {

    /**
     * Saves the values to the persistent storage medium.
     *
     * @throws IOException if an IO exception is raised.
     */
    void save() throws IOException;

    /**
     * Loads the values from the persistent storage medium.
     *
     * @throws IOException if an IO exception is raised.
     */
    void load() throws IOException;

}
