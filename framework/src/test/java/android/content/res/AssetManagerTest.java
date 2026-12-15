package android.content.res;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppFiles;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;

/** APK assets exposed through real descriptor-backed streams. */
class AssetManagerTest {

    @TempDir
    Path dataDir;

    private FakeAppResourceHost host;

    @BeforeEach
    void installAssets() {
        host = new FakeAppResourceHost();
        host.putAsset("assets/click.pcm", new byte[] {1, 2, 3, 4});
        AppResources.install(host);
        AppFiles.configure(dataDir);
    }

    @AfterEach
    void resetAssets() {
        AppResources.install(null);
        AppFiles.reset();
    }

    @Test
    void openFdReportsLengthAndReadsTheAsset() throws Exception {
        AssetManager assets = new AssetManager();

        try (AssetFileDescriptor descriptor = assets.openFd("click.pcm")) {
            assertEquals(4, descriptor.getLength());
            assertEquals(4, descriptor.getDeclaredLength());
            assertEquals(0, descriptor.getStartOffset());
            assertEquals(4, descriptor.getParcelFileDescriptor().getStatSize());
            assertNotNull(descriptor.getFileDescriptor());
            try (FileInputStream input = descriptor.createInputStream()) {
                assertArrayEquals(new byte[] {1, 2, 3, 4},
                        input.readAllBytes());
            }
        }
    }

    @Test
    void descriptorRangeHonorsStartAndDeclaredLength() throws Exception {
        AssetManager assets = new AssetManager();

        try (AssetFileDescriptor file = assets.openFd("click.pcm");
                AssetFileDescriptor range = new AssetFileDescriptor(
                        file.getParcelFileDescriptor(), 1, 2);
                FileInputStream input = range.createInputStream()) {
            assertArrayEquals(new byte[] {2, 3}, input.readAllBytes());
            assertEquals(-1, input.read());
        }
    }

    @Test
    void missingAssetStillThrowsFileNotFound() {
        AssetManager assets = new AssetManager();

        assertThrows(FileNotFoundException.class,
                () -> assets.openFd("missing.pcm"));
    }
}
