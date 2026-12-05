package android.security.keystore;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Builder and value semantics of the AndroidKeyStore generation spec. */
class KeyGenParameterSpecTest {
    @Test
    void builderRetainsGenerationParameters() {
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder("alias", 3)
                .setKeySize(256)
                .setBlockModes("CBC")
                .setEncryptionPaddings("PKCS7Padding")
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationValidityDurationSeconds(30)
                .setRandomizedEncryptionRequired(false)
                .build();

        assertEquals("alias", spec.getKeystoreAlias());
        assertEquals(3, spec.getPurposes());
        assertEquals(256, spec.getKeySize());
        assertArrayEquals(new String[] {"CBC"}, spec.getBlockModes());
        assertArrayEquals(new String[] {"PKCS7Padding"},
                spec.getEncryptionPaddings());
        assertTrue(spec.isUserAuthenticationRequired());
        assertEquals(30, spec.getUserAuthenticationValidityDurationSeconds());
        assertFalse(spec.isRandomizedEncryptionRequired());
    }

    @Test
    void arraysAreDefensivelyCopied() {
        String[] modes = {"CBC"};
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder("alias", 3)
                .setBlockModes(modes)
                .build();
        modes[0] = "ECB";
        String[] answer = spec.getBlockModes();
        answer[0] = "GCM";

        assertArrayEquals(new String[] {"CBC"}, spec.getBlockModes());
    }

    @Test
    void invalidBuilderValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new KeyGenParameterSpec.Builder("", 3));
        assertThrows(IllegalArgumentException.class,
                () -> new KeyGenParameterSpec.Builder("alias", 3).setKeySize(0));
        assertThrows(IllegalArgumentException.class,
                () -> new KeyGenParameterSpec.Builder("alias", 3)
                        .setUserAuthenticationValidityDurationSeconds(-1));
        assertThrows(NullPointerException.class,
                () -> new KeyGenParameterSpec.Builder("alias", 3)
                        .setBlockModes((String[]) null));
    }
}
