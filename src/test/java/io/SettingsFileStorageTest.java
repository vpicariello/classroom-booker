package io;

import com.github.vpicariello.model.settings.Settings;
import com.github.vpicariello.model.settings.SettingsFileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SettingsFileStorageTest {

    @TempDir
    Path tempDir;

    private File file;
    private Settings settings;
    private SettingsFileStorage storage;


    @BeforeEach
    void setUp() {
        file = tempDir.resolve("settings.txt").toFile();
        settings = new Settings();
        storage = new SettingsFileStorage(settings, file);
    }


    @Test
    void testEqualsAfterSaveLoad() throws IOException {
        String domain = "unibo.it";
        settings.setEmailDomain(domain);

        // See if settings changed between save and load
        storage.save();
        storage.load();
        assertEquals(domain, settings.getEmailDomain());

        settings.setEmailDomain(null);

        storage.save();
        storage.load();
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());
    }

    @Test
    void testSaveSettings() throws IOException {
        // default domain
        saveAndCompare(Settings.DEFAULT_DOMAIN);

        // different domain
        settings.setEmailDomain("unibo.it");
        saveAndCompare("unibo.it");
    }

    @Test
    void testLoadSettings() throws IOException {
        // Empty file
        boolean created = this.file.createNewFile();
        assertTrue(created);

        storage.load();
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());

        // Key present but invalid domain
        createFileEntryAndLoadAndCompare(Settings.DEFAULT_DOMAIN, "");
        createFileEntryAndLoadAndCompare(Settings.DEFAULT_DOMAIN, "   ");
        createFileEntryAndLoadAndCompare(Settings.DEFAULT_DOMAIN, "unisa..it");
        createFileEntryAndLoadAndCompare(Settings.DEFAULT_DOMAIN, "unisa..it");

        // Key present and valid domain
        createFileEntryAndLoadAndCompare("unibo.it", "unibo.it");
        createFileEntryAndLoadAndCompare("professor.unimi.it", "professor.unimi.it");
    }

    /**
     * Saves the settings using {@link storage}, then reads the file and check if the email domain
     * in the settings equals {@code expected}.
     *
     * @param expected the expected value after writing
     */
    private void saveAndCompare(String expected) throws IOException {
        storage.save();

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            String value = line.substring(line.indexOf("=") + 1);

            assertEquals(expected, value);
        }
    }

    /**
     * Creates a settings file with {@code saveValue} as the domain value, then loads it
     * using {@link storage} and then checks if the email domain in the settings equals {@code expected}
     *
     * @param expected the expected value after loading
     * @param saveValue the value to write to the file
     */
    private void createFileEntryAndLoadAndCompare(String expected, String saveValue) throws IOException {
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println(SettingsFileStorage.EMAIL_DOMAIN_KEY + "=" + saveValue);
        }

        storage.load();
        assertEquals(expected, settings.getEmailDomain());
    }

}
