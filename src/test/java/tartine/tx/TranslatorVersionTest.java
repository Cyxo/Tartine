package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The translator's independent semver: well-formed and in sync. */
class TranslatorVersionTest {

    @Test
    void versionMatchesItsComponentsAndIsSemver() {
        assertEquals(TranslatorVersion.MAJOR + "." + TranslatorVersion.MINOR
                + "." + TranslatorVersion.PATCH, TranslatorVersion.VERSION);
        assertEquals(TranslatorVersion.VERSION, TranslatorVersion.version());
        assertTrue(TranslatorVersion.VERSION.matches("\\d+\\.\\d+\\.\\d+"),
                "not a plain semver: " + TranslatorVersion.VERSION);
    }
}
