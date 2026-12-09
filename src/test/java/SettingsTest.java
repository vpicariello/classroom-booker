import com.github.vpicariello.model.settings.Settings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class SettingsTest {

    @TempDir
    Path tempDir;

    @Test
    void testEmailDomain() {
        Settings settings = new Settings();

        // Test default
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());

        // Change to invalid domain
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain(""));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("  "));

        // Change to other valid domain
        settings.setEmailDomain("unibo.it");
        assertEquals("unibo.it", settings.getEmailDomain());

        // Test reset to default
        settings.setEmailDomain(null);
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());
    }
}
