package android.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.ContentResolver;
import android.content.Context;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppFiles;

/** Stable per-app ANDROID_ID behavior. */
class SettingsSecureTest {
    @TempDir
    Path temp;

    @AfterEach
    void resetSeams() {
        Settings.Secure.resetForTests();
        AppFiles.reset();
    }

    @Test
    void androidIdIsHexAndSurvivesCacheReset() {
        AppFiles.configure(temp);
        ContentResolver resolver = new ContentResolver(new Context());
        String first = Settings.Secure.getString(resolver,
                Settings.Secure.ANDROID_ID);

        assertTrue(first.matches("[0-9a-f]{16}"));
        assertEquals(first, Settings.Secure.getString(resolver,
                Settings.Secure.ANDROID_ID));
        Settings.Secure.resetForTests();
        assertEquals(first, Settings.Secure.getString(resolver,
                Settings.Secure.ANDROID_ID));
        assertNull(Settings.Secure.getString(resolver, "unknown_setting"));
    }
}
