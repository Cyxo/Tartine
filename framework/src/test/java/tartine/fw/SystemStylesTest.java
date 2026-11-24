package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import android.util.DisplayMetrics;
import android.util.TypedValue;
import org.junit.jupiter.api.Test;

/**
 * The platform style baseline behind AppCompat's navigation-button parent:
 * AOSP {@code Widget.Material.Toolbar.Button.Navigation} supplies the 56dp
 * touch target and {@code scaleType=center} that center the navigation icon.
 */
class SystemStylesTest {

    private static final int NAVIGATION_BUTTON = 0x0103028B;
    private static final int IMAGE_BUTTON = 0x01030026;
    private static final int MATERIAL_IMAGE_BUTTON = 0x0103026E;
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    private static final int ATTR_SCALE_TYPE = 0x0101011D;

    @Test
    void navigationButtonCarriesItsAospTouchTargetAndScaleType() {
        ResValue minWidth = SystemStyles.get(NAVIGATION_BUTTON, ATTR_MIN_WIDTH);
        assertEquals(TypedValue.TYPE_DIMENSION, minWidth.type);
        DisplayMetrics metrics = new DisplayMetrics();
        metrics.density = 1.25f;
        assertEquals(70, TypedValue.complexToDimensionPixelSize(
                minWidth.data, metrics));

        ResValue scaleType = SystemStyles.get(NAVIGATION_BUTTON, ATTR_SCALE_TYPE);
        assertEquals(TypedValue.TYPE_INT_DEC, scaleType.type);
        assertEquals(5, scaleType.data); // ImageView.ScaleType.CENTER
    }

    @Test
    void materialImageButtonInheritsTheBaseCenterScaleType() {
        assertCenterScaleType(IMAGE_BUTTON);
        assertCenterScaleType(MATERIAL_IMAGE_BUTTON);
    }

    private static void assertCenterScaleType(int styleId) {
        ResValue scaleType = SystemStyles.get(styleId, ATTR_SCALE_TYPE);
        assertEquals(TypedValue.TYPE_INT_DEC, scaleType.type);
        assertEquals(5, scaleType.data); // ImageView.ScaleType.CENTER
    }

    @Test
    void missingStylesAndAttributesStayAbsent() {
        assertNull(SystemStyles.get(NAVIGATION_BUTTON, 0x01010140));
        assertNull(SystemStyles.get(0x01030001, ATTR_MIN_WIDTH));
    }
}
