package tartine.graphics;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * Saves every presented frame as a PNG, for the {@code gui --frames-dir}
 * option. Files are {@code frame-00000.png}, {@code frame-00001.png}, ... in
 * presentation order, so the dump shows exactly what the window showed
 * without any desktop screenshot (which depends on focus and occlusion).
 *
 * <p>The readback pixels are straight-alpha packed ARGB, matching
 * {@link BufferedImage#TYPE_INT_ARGB}, so no channel conversion is needed.
 * A write failure is logged once and disables the dump; it never stops the
 * render loop.
 */
public final class FrameDump implements RenderLoop.FrameSink {
    private static final Logger log =
            Logger.getLogger(FrameDump.class.getName());

    private final Path directory;
    private boolean failed;

    private FrameDump(Path directory) {
        this.directory = directory;
    }

    /**
     * Creates the dump directory and returns the sink, or {@code null} after
     * logging when the directory cannot be created.
     */
    public static FrameDump open(Path directory) {
        try {
            Files.createDirectories(directory);
            return new FrameDump(directory);
        } catch (IOException | RuntimeException error) {
            log.warning("frames: cannot create " + directory + " ("
                    + error.getMessage() + "); frame dump disabled");
            return null;
        }
    }

    /** The directory frames are written to. */
    public Path directory() {
        return directory;
    }

    @Override
    public void onFrame(int index, int width, int height, int[] pixels) {
        if (failed) {
            return;
        }
        BufferedImage image =
                new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, pixels, 0, width);
        Path file = directory.resolve(
                String.format(Locale.ROOT, "frame-%05d.png", index));
        try {
            ImageIO.write(image, "png", file.toFile());
        } catch (IOException | RuntimeException error) {
            failed = true;
            log.warning("frames: cannot write " + file + " ("
                    + error.getMessage() + "); frame dump disabled");
            return;
        }
        if (index == 0) {
            log.info("frames: saving presented frames to " + directory);
        }
    }
}
