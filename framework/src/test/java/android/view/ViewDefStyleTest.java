package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.widget.ImageView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.ResValue;

/**
 * Def-style reads on programmatic widgets: platform containers create child
 * views with a null {@code AttributeSet} (Toolbar's navigation button is the
 * real case), and AOSP still resolves {@code defStyleAttr}/{@code defStyleRes}
 * for them, so the minimum size and scale type come from the style rather
 * than from the (absent) element attributes.
 */
class ViewDefStyleTest {

    private static final int THEME_STYLE = 0x7F010001;
    private static final int DEF_STYLE_ATTR = 0x7F030001;
    private static final int DEF_STYLE = 0x7F0F0001;
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    private static final int ATTR_SCALE_TYPE = 0x0101011D;

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installHost() {
        AppResources.install(host);
    }

    @AfterEach
    void clearHost() {
        AppResources.install(null);
    }

    @Test
    void defStyleAttrSuppliesViewMinimumWithoutAnAttributeSet() {
        host.putStyleAttribute(THEME_STYLE, DEF_STYLE_ATTR,
                FakeAppResourceHost.reference(DEF_STYLE));
        host.putStyleAttribute(DEF_STYLE, ATTR_MIN_WIDTH, dimension(56));
        Context context = new Context();
        context.getTheme().applyStyle(THEME_STYLE, true);

        View view = new View(context, null, DEF_STYLE_ATTR);

        assertEquals(56, view.getMinimumWidth());
    }

    @Test
    void defStyleResSuppliesImageViewScaleTypeWithoutAnAttributeSet() {
        host.putStyleAttribute(DEF_STYLE, ATTR_SCALE_TYPE,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_DEC, 5));

        ImageView view = new ImageView(new Context(), null, 0, DEF_STYLE);

        assertEquals(ImageView.ScaleType.CENTER, view.getScaleType());
    }

    @Test
    void defStyleResSuppliesViewMinimumWithoutAnAttributeSet() {
        host.putStyleAttribute(DEF_STYLE, ATTR_MIN_WIDTH, dimension(56));

        View view = new View(new Context(), null, 0, DEF_STYLE);

        assertEquals(56, view.getMinimumWidth());
    }

    private static ResValue dimension(int dp) {
        int data = (dp << TypedValue.COMPLEX_MANTISSA_SHIFT)
                | TypedValue.COMPLEX_UNIT_DIP;
        return FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, data);
    }
}
