package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The AOSP path-data baseline for the framework icons the widget set
 * references. All lookups run without an APK resource table: a known id
 * inflates a real vector at the live density, an unknown id keeps the
 * existing visible warning/null path instead of drawing a silent blank.
 */
class SystemDrawablesTest {

    private static final int IC_MENU_DELETE = 0x0108003C;
    private static final int IC_MENU_SEARCH = 0x0108004F;
    private static final int IC_MENU_SHARE = 0x01080052;

    @BeforeEach
    @AfterEach
    void resetDevice() {
        AppResources.install(null);
        DisplayConfig.reset();
    }

    @Test
    void knownIdsReturn24dpVectors() {
        Resources resources = new Resources();
        for (int id : new int[] {IC_MENU_DELETE, IC_MENU_SEARCH, IC_MENU_SHARE}) {
            VectorDrawable icon = assertInstanceOf(VectorDrawable.class,
                    SystemDrawables.get(resources, id));
            assertEquals(24, icon.getIntrinsicWidth());
            assertEquals(24, icon.getIntrinsicHeight());
        }
    }

    @Test
    void iconSizeScalesWithTheLiveDensity() {
        DisplayConfig.set(480, 960, 2.0f);
        Drawable icon = SystemDrawables.get(new Resources(), IC_MENU_SEARCH);
        assertEquals(48, icon.getIntrinsicWidth());
        assertEquals(48, icon.getIntrinsicHeight());
    }

    @Test
    void unknownIdsStayAbsent() {
        assertNull(SystemDrawables.get(new Resources(), 0x01080001));
    }

    @Test
    void resourcesServePlatformIconsWithoutAnApkTable() {
        Resources resources = new Resources();
        assertInstanceOf(VectorDrawable.class,
                resources.getDrawable(IC_MENU_DELETE));
        // An unmodelled framework drawable keeps its visible warning/null
        // instead of failing the whole widget.
        assertNull(resources.getDrawable(0x01080001));
    }
}
