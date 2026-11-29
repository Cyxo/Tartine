// Vector baseline for three framework drawable ids (android.R.drawable).
// SystemBitmaps serves the complete generated AOSP bitmap inventory; these
// path-data versions intentionally keep precedence for the supported widget
// set. Path data is the Material Design icon artwork shipped with AOSP
// (Apache-2.0), sized at a 24dp viewport. A missing id stays absent so XML
// drawables and genuinely unknown ids keep their existing warning path.
package tartine.fw;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.util.DisplayMetrics;

/** AOSP-compatible baseline for framework drawables referenced by widgets. */
public final class SystemDrawables {

    /** {@code android.R.drawable.ic_menu_delete} (0x0108003c). */
    private static final int IC_MENU_DELETE = 0x0108003C;
    /** {@code android.R.drawable.ic_menu_search} (0x0108004f). */
    private static final int IC_MENU_SEARCH = 0x0108004F;
    /** {@code android.R.drawable.ic_menu_share} (0x01080052). */
    private static final int IC_MENU_SHARE = 0x01080052;

    private static final int ICON_DP = 24;
    // The legacy AOSP bitmap artwork is white at 60% alpha (153/255).
    private static final int ICON_FILL = 0x99FFFFFF;

    // Material Design "delete" (action/delete/24px.svg).
    private static final String DELETE_PATH =
            "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5"
                    + "l-1,1H5v2h14V4z";
    // Material Design "search" (action/search/24px.svg).
    private static final String SEARCH_PATH =
            "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91"
                    + " 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59"
                    + " 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14"
                    + "C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14"
                    + " 9.5,14z";
    // Material Design "share" (social/share/24px.svg).
    private static final String SHARE_PATH =
            "M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23"
                    + " 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11"
                    + "c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3s-1.34,-3"
                    + " -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81"
                    + "C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0"
                    + " 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43"
                    + " -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31"
                    + " 2.92,-2.92s-1.31,-2.92 -2.92,-2.92z";

    private SystemDrawables() {
    }

    /**
     * The platform drawable for {@code id}, sized against the live display
     * density, or {@code null} when the baseline has no entry.
     */
    public static Drawable get(Resources resources, int id) {
        return get(resources, id, resources.getDisplayMetrics().densityDpi);
    }

    /** Explicit-density form used by Resources.getDrawableForDensity. */
    public static Drawable get(Resources resources, int id, int densityDpi) {
        String path;
        switch (id) {
            case IC_MENU_DELETE:
                path = DELETE_PATH;
                break;
            case IC_MENU_SEARCH:
                path = SEARCH_PATH;
                break;
            case IC_MENU_SHARE:
                path = SHARE_PATH;
                break;
            default:
                return null;
        }
        int size = Math.round(ICON_DP * densityDpi
                / (float) DisplayMetrics.DENSITY_DEFAULT);
        return VectorDrawable.fromPathData(size, size, ICON_DP, ICON_DP,
                ICON_FILL, path);
    }
}
