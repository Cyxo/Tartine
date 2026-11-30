package tartine.fw;

/**
 * Host window metrics seam. The desktop host resolves the window's
 * framebuffer size and content scale after creating it, then writes them
 * here before guest code launches; {@code Resources} reads them when
 * building the guest {@code Configuration} and {@code DisplayMetrics}.
 *
 * <p>The default is the historical 480x960 px mdpi surface (density 1.0,
 * 160 dpi), so framework-only runs and tests keep their behavior. Density
 * is derived from the host content scale: a 2x window reports 320 dpi and
 * 2.0 density, leaving the dp size unchanged when the framebuffer doubles.
 *
 * <p>Resizes update the pixel viewport ({@link #setSize}) and advance a
 * revision. Existing {@code Resources} refresh their stable configuration and
 * metrics objects from that revision, so references already held by activities
 * and views observe the new size and orientation.
 */
public final class DisplayConfig {

    public static final int DEFAULT_WIDTH_PIXELS = 480;
    public static final int DEFAULT_HEIGHT_PIXELS = 960;
    public static final float DEFAULT_CONTENT_SCALE = 1.0f;
    public static final float DEFAULT_REFRESH_HZ = 60.0f;

    private static volatile int widthPixels = DEFAULT_WIDTH_PIXELS;
    private static volatile int heightPixels = DEFAULT_HEIGHT_PIXELS;
    private static volatile int densityDpi =
            Math.round(DEFAULT_CONTENT_SCALE * 160f);
    private static volatile float refreshHz = DEFAULT_REFRESH_HZ;
    private static volatile int revision;

    private DisplayConfig() {
    }

    /**
     * Sets the initial window metrics. {@code contentScale} is the desktop
     * scale factor (1.0 = mdpi), rounded to the nearest density bucket.
     */
    public static void set(int widthPixels, int heightPixels,
            float contentScale) {
        if (widthPixels <= 0 || heightPixels <= 0) {
            throw new IllegalArgumentException(
                    "display size must be positive: "
                            + widthPixels + "x" + heightPixels);
        }
        if (!(contentScale > 0) || !Float.isFinite(contentScale)) {
            throw new IllegalArgumentException(
                    "content scale must be positive and finite: "
                            + contentScale);
        }
        int newDensityDpi = Math.max(1, Math.round(contentScale * 160f));
        boolean changed = DisplayConfig.widthPixels != widthPixels
                || DisplayConfig.heightPixels != heightPixels
                || DisplayConfig.densityDpi != newDensityDpi;
        DisplayConfig.widthPixels = widthPixels;
        DisplayConfig.heightPixels = heightPixels;
        DisplayConfig.densityDpi = newDensityDpi;
        if (changed) {
            revision++;
        }
    }

    /** Updates the pixel viewport after a window resize; density is kept. */
    public static void setSize(int widthPixels, int heightPixels) {
        if (widthPixels <= 0 || heightPixels <= 0) {
            throw new IllegalArgumentException(
                    "display size must be positive: "
                            + widthPixels + "x" + heightPixels);
        }
        if (DisplayConfig.widthPixels != widthPixels
                || DisplayConfig.heightPixels != heightPixels) {
            DisplayConfig.widthPixels = widthPixels;
            DisplayConfig.heightPixels = heightPixels;
            revision++;
        }
    }

    /**
     * Sets the display refresh rate the host render loop paces at
     * ({@code display.refresh_hz}, default 60). Guests read it through
     * {@code Display.getRefreshRate()}; the value is frame pacing, not a
     * resource qualifier, so it does not rebuild {@code Resources}.
     */
    public static void setRefreshHz(float hz) {
        if (!(hz > 0) || !Float.isFinite(hz)) {
            throw new IllegalArgumentException(
                    "refresh rate must be positive and finite: " + hz);
        }
        refreshHz = hz;
    }

    public static float refreshHz() {
        return refreshHz;
    }

    public static int widthPixels() {
        return widthPixels;
    }

    public static int heightPixels() {
        return heightPixels;
    }

    public static int densityDpi() {
        return densityDpi;
    }

    /** Pixels per dp, derived from the rounded {@link #densityDpi()}. */
    public static float density() {
        return densityDpi / 160f;
    }

    public static int screenWidthDp() {
        return Math.round(widthPixels / density());
    }

    public static int screenHeightDp() {
        return Math.round(heightPixels / density());
    }

    public static int smallestScreenWidthDp() {
        return Math.min(screenWidthDp(), screenHeightDp());
    }

    /** Landscape whenever the physical framebuffer is wider than it is tall. */
    public static boolean isLandscape() {
        return widthPixels > heightPixels;
    }

    /** Revision consumed by live {@code Resources} snapshots. */
    public static int revision() {
        return revision;
    }

    /** Test seam: restores the 480x960 mdpi default. */
    public static void reset() {
        widthPixels = DEFAULT_WIDTH_PIXELS;
        heightPixels = DEFAULT_HEIGHT_PIXELS;
        densityDpi = Math.round(DEFAULT_CONTENT_SCALE * 160f);
        refreshHz = DEFAULT_REFRESH_HZ;
        revision++;
    }
}
