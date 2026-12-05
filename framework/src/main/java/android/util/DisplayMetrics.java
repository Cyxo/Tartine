package android.util;

    public class DisplayMetrics {

    public static final int DENSITY_140 = 140;
    public static final int DENSITY_180 = 180;
    public static final int DENSITY_200 = 200;
    public static final int DENSITY_220 = 220;
    public static final int DENSITY_260 = 260;
    public static final int DENSITY_280 = 280;
    public static final int DENSITY_300 = 300;
    public static final int DENSITY_340 = 340;
    public static final int DENSITY_360 = 360;
    public static final int DENSITY_390 = 390;
    public static final int DENSITY_400 = 400;
    public static final int DENSITY_420 = 420;
    public static final int DENSITY_440 = 440;
    public static final int DENSITY_450 = 450;
    public static final int DENSITY_520 = 520;
    public static final int DENSITY_560 = 560;
    public static final int DENSITY_600 = 600;
    public static final int DENSITY_DEFAULT = 160;
    public static int DENSITY_DEVICE_STABLE;
    public static final int DENSITY_HIGH = 240;
    public static final int DENSITY_LOW = 120;
    public static final int DENSITY_MEDIUM = 160;
    public static final int DENSITY_TV = 213;
    public static final int DENSITY_XHIGH = 320;
    public static final int DENSITY_XXHIGH = 480;
    public static final int DENSITY_XXXHIGH = 640;
    public float density;
    public int densityDpi;
    public int heightPixels;
    public float scaledDensity;
    public int widthPixels;
    public float xdpi;
    public float ydpi;

    public DisplayMetrics() {
        // AOSP DisplayMetrics.java: public DisplayMetrics() {}
    }

    public boolean equals(DisplayMetrics arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/util/DisplayMetrics;->equals(Landroid/util/DisplayMetrics;)Z");
    }

    public boolean equals(Object arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/util/DisplayMetrics;->equals(Ljava/lang/Object;)Z");
    }

    public int hashCode() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/util/DisplayMetrics;->hashCode()I");
    }

    /** AOSP DisplayMetrics.setTo: copy every metric field. */
    public void setTo(DisplayMetrics arg0) {
        if (arg0 == null) {
            throw new NullPointerException("metrics");
        }
        density = arg0.density;
        densityDpi = arg0.densityDpi;
        heightPixels = arg0.heightPixels;
        scaledDensity = arg0.scaledDensity;
        widthPixels = arg0.widthPixels;
        xdpi = arg0.xdpi;
        ydpi = arg0.ydpi;
    }

    /** AOSP DisplayMetrics.setToDefaults: mdpi and an empty pixel viewport. */
    public void setToDefaults() {
        density = 1.0f;
        densityDpi = DENSITY_DEFAULT;
        heightPixels = 0;
        scaledDensity = density;
        widthPixels = 0;
        xdpi = DENSITY_DEFAULT;
        ydpi = DENSITY_DEFAULT;
    }

    public String toString() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/util/DisplayMetrics;->toString()Ljava/lang/String;");
    }
    }
