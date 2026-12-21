package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppFilesTest {

    @TempDir
    Path temp;

    @AfterEach
    void reset() {
        AppFiles.reset();
    }

    @Test
    void sharedStorageResolverMapsGuestPathsToHostFiles() {
        Path shared = temp.resolve("card");
        AppFiles.configureSharedStorage(guest ->
                "/sdcard/musical/Recordings/demo.wav".equals(guest)
                        ? shared.resolve("demo.wav") : null);

        assertEquals(shared.resolve("demo.wav"), AppFiles.resolveGuestPath(
                "/sdcard/musical/Recordings/demo.wav"));
        assertNull(AppFiles.resolveGuestPath("/sdcard/other.wav"));
    }
}
