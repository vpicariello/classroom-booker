package com.github.vpicariello.model.settings;

import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Handles the serialization of the {@link Settings}.
 * <p>
 * The serialization happens in plain text through {@code BufferedWriter} and {@code BufferedReader}.
 *
 * @author Vincenzo
 */
public class SettingsFileStorage extends PersistentFileStorage {

    /**
     * The email domain key
     */
    public static final String EMAIL_DOMAIN_KEY = "email-domain";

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
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        String loadedDomain = null;

        while ((line = reader.readLine()) != null) {
            // When more values are added to settings, this will change to avoid hard coding values
            if (line.startsWith(EMAIL_DOMAIN_KEY + "=")) {
                String value = line.substring(line.indexOf("=") + 1).trim(); // the '=' is present because of the if condition

                if (settings.isEmailDomainFormatValid(value)) {
                    loadedDomain = value;
                }
            }
        }

        settings.setEmailDomain(loadedDomain);
    }

    @Override
    protected void saveData(@NotNull OutputStream out) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        writer.write(EMAIL_DOMAIN_KEY + "=" + settings.getEmailDomain());
        writer.newLine();
        writer.flush();
    }
}
