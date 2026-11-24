// Platform baseline for framework style ids (android.R.style, 0x0103xxxx).
// The installed APK's table only holds its own styles, but AndroidX and
// Material inherit a few platform widget styles whose values live in the
// framework's resources.arsc. The shell carries the handful the supported
// widget set reaches; an absent id stays absent, so a missing platform style
// is still a named gap rather than an invented default.
package tartine.fw;

import android.util.TypedValue;
import java.util.HashMap;
import java.util.Map;

/** AOSP-compatible baseline for framework widget styles. */
public final class SystemStyles {

    /** {@code android.R.style.Widget_ImageButton}. */
    private static final int WIDGET_IMAGE_BUTTON = 0x01030026;
    /** {@code android.R.style.Widget_Material_ImageButton}. */
    private static final int WIDGET_MATERIAL_IMAGE_BUTTON = 0x0103026E;
    /** {@code android.R.style.Widget_Material_Toolbar_Button_Navigation}. */
    private static final int WIDGET_MATERIAL_TOOLBAR_BUTTON_NAVIGATION =
            0x0103028B;

    /** {@code android.R.attr.minWidth}. */
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    /** {@code android.R.attr.scaleType}. */
    private static final int ATTR_SCALE_TYPE = 0x0101011D;

    /** {@code ImageView.ScaleType.CENTER.ordinal()} in the platform enum. */
    private static final int SCALE_TYPE_CENTER = 5;

    private static final Map<Integer, Map<Integer, ResValue>> VALUES =
            new HashMap<>();
    private static final Map<Integer, Integer> PARENTS = new HashMap<>();

    static {
        // AOSP frameworks/base core/res/res/values/styles.xml:
        // <style name="Widget.ImageButton">
        //     <item name="focusable">true</item>
        //     <item name="clickable">true</item>
        //     <item name="scaleType">center</item>
        //     <item name="background">@drawable/btn_default</item>
        // </style>
        // Widget.Material.ImageButton inherits this style and replaces only
        // its private background. Keep that unavailable asset absent, while
        // retaining the intrinsic-size icon placement AppCompat relies on.
        Map<Integer, ResValue> imageButton = new HashMap<>();
        imageButton.put(ATTR_SCALE_TYPE,
                new ResValue(TypedValue.TYPE_INT_DEC, SCALE_TYPE_CENTER,
                        null, 0));
        VALUES.put(WIDGET_IMAGE_BUTTON, imageButton);
        PARENTS.put(WIDGET_MATERIAL_IMAGE_BUTTON, WIDGET_IMAGE_BUTTON);

        // AOSP frameworks/base core/res/res/values/styles_material.xml:
        // <style name="Widget.Material.Toolbar.Button.Navigation"
        //        parent="Widget.Material">
        //     <item name="background">@drawable/control_background_40dp_material</item>
        //     <item name="minWidth">56dp</item>
        //     <item name="scaleType">center</item>
        // </style>
        // The private background drawable has no public android.R id; like any
        // other unavailable platform drawable it stays transparent until the
        // bitmap/ripple asset boundary is crossed. The two measured values are
        // what make the navigation icon sit in its AOSP 56dp touch target.
        Map<Integer, ResValue> navigation = new HashMap<>();
        navigation.put(ATTR_MIN_WIDTH, dimension(56));
        navigation.put(ATTR_SCALE_TYPE,
                new ResValue(TypedValue.TYPE_INT_DEC, SCALE_TYPE_CENTER,
                        null, 0));
        VALUES.put(WIDGET_MATERIAL_TOOLBAR_BUTTON_NAVIGATION, navigation);
    }

    private SystemStyles() {
    }

    /** One platform style item, or {@code null} when the baseline has none. */
    public static ResValue get(int styleId, int attrId) {
        Map<Integer, ResValue> style = VALUES.get(styleId);
        ResValue value = style == null ? null : style.get(attrId);
        if (value != null) {
            return value;
        }
        Integer parent = PARENTS.get(styleId);
        return parent == null ? null : get(parent, attrId);
    }

    /** Encodes a {@code dp} value the way AOSP's asset compiler does. */
    private static ResValue dimension(int dp) {
        int data = (dp << 8)
                | (TypedValue.COMPLEX_UNIT_DIP);
        return new ResValue(TypedValue.TYPE_DIMENSION, data, null, 0);
    }
}
