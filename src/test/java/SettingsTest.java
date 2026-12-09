import com.github.vpicariello.model.settings.Settings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SettingsTest {

    @Test
    void testEmailDomain() {
        Settings settings = new Settings();

        // Test default
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());

        // Change to invalid domain (also tests isEmailDomainFormatValid())
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain(""));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("  "));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("."));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain(" unisa.it"));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("unisa.it "));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("unisa. it"));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("unisa .it"));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("unisa..it"));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain(".unisa.it"));
        assertThrows(IllegalArgumentException.class, () -> settings.setEmailDomain("unisa.it."));

        // Change to other valid domain
        settings.setEmailDomain("unibo.it");
        assertEquals("unibo.it", settings.getEmailDomain());

        settings.setEmailDomain("professor.unibo.it");
        assertEquals("professor.unibo.it", settings.getEmailDomain());

        // Test reset to default
        settings.setEmailDomain(null);
        assertEquals(Settings.DEFAULT_DOMAIN, settings.getEmailDomain());
    }
}
