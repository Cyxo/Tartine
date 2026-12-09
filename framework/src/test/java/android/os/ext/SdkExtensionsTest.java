package android.os.ext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.os.Build.VERSION_CODES;
import org.junit.jupiter.api.Test;

/** Capability reporting for Android's optional extension trains. */
class SdkExtensionsTest {

    @Test
    void desktopReportsNoExtensionModules() {
        assertEquals(0, SdkExtensions.getExtensionVersion(VERSION_CODES.R));
        assertEquals(0, SdkExtensions.getExtensionVersion(999));
        assertEquals(0, SdkExtensions.getAllExtensionVersions()
                .get(VERSION_CODES.BAKLAVA));
    }

    @Test
    void extensionTrainsStartAtR() {
        assertThrows(IllegalArgumentException.class,
                () -> SdkExtensions.getExtensionVersion(VERSION_CODES.Q));
    }
}
