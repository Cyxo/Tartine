package tartine.graphics;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Tartine's own window icon, used when the guest app declares no launcher
 * icon or its icon cannot be converted. The PNG is bundled as
 * {@code /tartine/icon.png} (a copy of {@code docs/assets/icon.png}) and is
 * scaled to the same 16/32/48 px sizes as the app-icon path.
 */
public final class FallbackWindowIcon {
    /** Classpath location of the bundled artwork. */
    static final String RESOURCE = "/tartine/icon.png";

    /** Sizes desktop shells ask for window icons, ascending. */
    private static final int[] SIZES = {16, 32, 48};

    private FallbackWindowIcon() {
    }

    /**
     * Decodes and scales the bundled PNG. Throws when the resource is
     * missing or unreadable so the caller can report it and keep the OS
     * default icon.
     */
    public static List<WindowIcon> load() throws IOException {
        try (InputStream input = FallbackWindowIcon.class
                .getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IOException("missing classpath resource " + RESOURCE);
            }
            BufferedImage source = ImageIO.read(input);
            if (source == null) {
                throw new IOException("unreadable image " + RESOURCE);
            }
            return scale(source);
        }
    }

    private static List<WindowIcon> scale(BufferedImage source) {
        List<WindowIcon> icons = new ArrayList<>(SIZES.length);
        for (int size : SIZES) {
            BufferedImage target = new BufferedImage(size, size,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = target.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                graphics.drawImage(source, 0, 0, size, size, null);
            } finally {
                graphics.dispose();
            }
            icons.add(new WindowIcon(size, size, rgba(target)));
        }
        return icons;
    }

    /** Straight-alpha, top-down RGBA bytes for a window icon. */
    private static byte[] rgba(BufferedImage image) {
        int width = image.getWidth();
        int[] pixels = image.getRGB(0, 0, width, image.getHeight(), null, 0,
                width);
        byte[] rgba = new byte[pixels.length * 4];
        for (int pixel = 0; pixel < pixels.length; pixel++) {
            int argb = pixels[pixel];
            rgba[pixel * 4] = (byte) (argb >>> 16 & 0xFF);
            rgba[pixel * 4 + 1] = (byte) (argb >>> 8 & 0xFF);
            rgba[pixel * 4 + 2] = (byte) (argb & 0xFF);
            rgba[pixel * 4 + 3] = (byte) (argb >>> 24 & 0xFF);
        }
        return rgba;
    }
}
