package tartine.graphics;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The --frames-dir sink: numbered PNGs of exactly the presented pixels. */
class FrameDumpTest {

    @TempDir
    Path temp;

    @Test
    void writesNumberedPngsOfThePresentedPixels() throws Exception {
        FrameDump dump = FrameDump.open(temp.resolve("frames"));
        assertNotNull(dump);

        int[] first = new int[4];
        first[0] = 0xFF336699;
        dump.onFrame(0, 2, 2, first);
        int[] second = new int[4];
        Arrays.fill(second, 0xFF112233);
        dump.onFrame(1, 2, 2, second);

        Path zero = temp.resolve("frames/frame-00000.png");
        Path one = temp.resolve("frames/frame-00001.png");
        assertTrue(Files.isRegularFile(zero));
        assertTrue(Files.isRegularFile(one));
        BufferedImage image = ImageIO.read(zero.toFile());
        assertEquals(2, image.getWidth());
        assertEquals(2, image.getHeight());
        assertEquals(0xFF336699, image.getRGB(0, 0));
        assertEquals(0, image.getRGB(1, 1));
        assertEquals(0xFF112233, ImageIO.read(one.toFile()).getRGB(1, 1));
    }

    @Test
    void anUnusableDirectoryDisablesTheDump() throws Exception {
        Path file = temp.resolve("not-a-directory");
        Files.writeString(file, "x");

        assertNull(FrameDump.open(file));
    }

    @Test
    void failedWriteDisablesLaterWritesWithoutThrowing() throws Exception {
        Path directory = temp.resolve("frames");
        FrameDump dump = FrameDump.open(directory);
        assertNotNull(dump);
        Files.delete(directory);
        Files.writeString(directory, "blocked");

        assertDoesNotThrow(
                () -> dump.onFrame(0, 1, 1, new int[] {0xFF000000}));
        assertDoesNotThrow(
                () -> dump.onFrame(1, 1, 1, new int[] {0xFF000000}));
    }
}
