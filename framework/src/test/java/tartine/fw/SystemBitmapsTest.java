package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.Resources;
import android.util.TypedValue;
import java.io.InputStream;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The complete, APK-independent generated AOSP bitmap baseline. */
class SystemBitmapsTest {

    private static final int ALERT_LIGHT_FRAME = 0x01080001;
    private static final int POPUP_FULL_BRIGHT = 0x0108089E;
    private static final int IC_MENU_INFO_DETAILS = 0x01080041;
    private static final int DIVIDER_HORIZONTAL_BRIGHT = 0x01080012;
    private static final int BTN_LOCK_NORMAL = 0x010801FD;
    private static final int DEFAULT_WALLPAPER = 0x010802FB;
    private static final int JOG_TAB_LEFT_NORMAL = 0x0108067C;
    private static final int UNLOCK_DEFAULT = 0x01080A9F;
    private static final int SYM_KEYBOARD_DELETE = 0x01080A18;
    private static final int BLANK_TILE = 0x01080153;
    private static final int SYM_DEF_APP_ICON = 0x010D0000;
    private static final byte[] PNG_SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };

    @BeforeEach
    @AfterEach
    void resetDevice() {
        AppResources.install(null);
        DisplayConfig.reset();
    }

    @Test
    void completeInventoryAndEveryPackagedAssetArePresent() throws Exception {
        assertEquals(1650, SystemBitmaps.resourceCount());
        assertEquals(6238, SystemBitmaps.assetCount());
        for (String path : SystemBitmaps.assetPaths()) {
            try (InputStream input = SystemBitmaps.open(path)) {
                assertNotNull(input, path);
                assertTrue(input.readAllBytes().length > 0, path);
            }
        }
        assertNull(SystemBitmaps.open("res/drawable/icon.png"));
        assertNull(SystemBitmaps.open(null));
    }

    @Test
    void densitySelectionPrefersExactThenNearestHigherThenLower() {
        ResValue mdpi = SystemBitmaps.value(IC_MENU_INFO_DETAILS, 160);
        assertNotNull(mdpi);
        assertEquals("tartine/framework-bitmaps/drawable-mdpi/"
                + "ic_menu_info_details.png", mdpi.string);
        assertEquals(160, mdpi.density);
        assertEquals(240, SystemBitmaps.value(IC_MENU_INFO_DETAILS, 200).density);
        assertEquals(240, SystemBitmaps.value(IC_MENU_INFO_DETAILS, 240).density);
        assertEquals(480, SystemBitmaps.value(IC_MENU_INFO_DETAILS, 400).density);
        assertEquals(480, SystemBitmaps.value(IC_MENU_INFO_DETAILS, 640).density);
        assertEquals(120, SystemBitmaps.value(IC_MENU_INFO_DETAILS, 100).density);
    }

    @Test
    void localeOrientationAndSmallestWidthChooseMatchingArtwork() {
        ResValue english = SystemBitmaps.value(SYM_KEYBOARD_DELETE, 160,
                480, false, "en");
        assertTrue(english.string.endsWith(
                "drawable-en-mdpi/sym_keyboard_delete.png"));
        ResValue otherLanguage = SystemBitmaps.value(SYM_KEYBOARD_DELETE, 160,
                480, false, "fr");
        assertTrue(otherLanguage.string.endsWith(
                "drawable-mdpi/sym_keyboard_delete.png"));

        ResValue landscape = SystemBitmaps.value(JOG_TAB_LEFT_NORMAL, 160,
                480, true, "en");
        assertTrue(landscape.string.endsWith(
                "drawable-land-mdpi/jog_tab_left_normal.png"));
        ResValue portrait = SystemBitmaps.value(JOG_TAB_LEFT_NORMAL, 160,
                480, false, "en");
        assertTrue(portrait.string.endsWith(
                "drawable-mdpi/jog_tab_left_normal.png"));

        ResValue tablet = SystemBitmaps.value(DEFAULT_WALLPAPER, 160,
                800, false, "en");
        assertTrue(tablet.string.endsWith(
                "drawable-sw720dp-nodpi/default_wallpaper.png"));
        assertEquals(TypedValue.DENSITY_NONE, tablet.density);
        ResValue smallTablet = SystemBitmaps.value(DEFAULT_WALLPAPER, 160,
                600, false, "en");
        assertTrue(smallTablet.string.endsWith(
                "drawable-sw600dp-nodpi/default_wallpaper.png"));
        ResValue phone = SystemBitmaps.value(DEFAULT_WALLPAPER, 160,
                480, false, "en");
        assertTrue(phone.string.endsWith("drawable-nodpi/default_wallpaper.png"));
    }

    @Test
    void configurationsWithoutAnEligibleVariantStayUnresolved() {
        assertNull(SystemBitmaps.value(BTN_LOCK_NORMAL, 160,
                480, false, "en"));
        assertNotNull(SystemBitmaps.value(BTN_LOCK_NORMAL, 160,
                480, true, "en"));
        assertNull(SystemBitmaps.value(UNLOCK_DEFAULT, 160,
                480, false, "en"));
        assertNotNull(SystemBitmaps.value(UNLOCK_DEFAULT, 160,
                600, false, "en"));
        assertNull(new Resources().getDrawable(BTN_LOCK_NORMAL));
    }

    @Test
    void exactFrameworkAliasesResolveWithoutDuplicatingAssets() {
        ResValue alias = SystemBitmaps.value(ALERT_LIGHT_FRAME, 160);
        assertNotNull(alias);
        assertEquals(POPUP_FULL_BRIGHT, alias.sourceId);
        assertTrue(alias.string.endsWith(
                "drawable-mdpi/popup_full_bright.9.png"));
        assertEquals(160, alias.density);

        Resources resources = new Resources();
        assertEquals(ALERT_LIGHT_FRAME, resources.getIdentifier(
                "alert_light_frame", "drawable", "android"));
        assertEquals("android:drawable/alert_light_frame",
                resources.getResourceName(ALERT_LIGHT_FRAME));
    }

    @Test
    void explicitDensityValueUsesTheRequestedVariant() {
        Resources resources = new Resources();
        TypedValue value = new TypedValue();

        resources.getValueForDensity(IC_MENU_INFO_DETAILS, 240, value, true);

        assertEquals(240, value.density);
        assertTrue(value.string.toString().endsWith(
                "drawable-hdpi/ic_menu_info_details.png"));
    }

    @Test
    void namesIdentifiersAndRawResourcesUseTheGeneratedCatalog() throws Exception {
        Resources resources = new Resources();
        assertEquals(IC_MENU_INFO_DETAILS, resources.getIdentifier(
                "ic_menu_info_details", "drawable", "android"));
        assertEquals(SYM_DEF_APP_ICON, resources.getIdentifier(
                "sym_def_app_icon", "mipmap", "android"));
        assertEquals("android:drawable/ic_menu_info_details",
                resources.getResourceName(IC_MENU_INFO_DETAILS));
        assertEquals("android", resources.getResourcePackageName(IC_MENU_INFO_DETAILS));
        assertEquals("drawable", resources.getResourceTypeName(IC_MENU_INFO_DETAILS));
        assertEquals("ic_menu_info_details",
                resources.getResourceEntryName(IC_MENU_INFO_DETAILS));

        TypedValue opened = new TypedValue();
        try (InputStream input = resources.openRawResource(IC_MENU_INFO_DETAILS, opened)) {
            assertArrayEquals(PNG_SIGNATURE,
                    Arrays.copyOf(input.readAllBytes(), PNG_SIGNATURE.length));
        }
        assertEquals(TypedValue.TYPE_STRING, opened.type);
        assertEquals(IC_MENU_INFO_DETAILS, opened.resourceId);
        assertEquals(160, opened.density);
    }

    @Test
    void ninePatchSourcesAndNoDpiMetadataSurviveTheImport() {
        Resources resources = new Resources();
        TypedValue ninePatch = new TypedValue();
        resources.getValue(DIVIDER_HORIZONTAL_BRIGHT, ninePatch, true);
        assertTrue(ninePatch.string.toString().endsWith(
                "drawable-mdpi/divider_horizontal_bright.9.png"));
        assertEquals(160, ninePatch.density);

        TypedValue noDpi = new TypedValue();
        resources.getValue(BLANK_TILE, noDpi, true);
        assertTrue(noDpi.string.toString().endsWith("drawable-nodpi/blank_tile.png"));
        assertEquals(TypedValue.DENSITY_NONE, noDpi.density);
    }

    @Test
    void unknownIdsAndNamesStayAbsent() {
        assertNull(SystemBitmaps.value(0x01FFFFFF, 160));
        assertNull(SystemBitmaps.resourceName(0x01FFFFFF, 2));
        assertEquals(0, SystemBitmaps.identifier("missing", "drawable", "android"));
        assertEquals(0, SystemBitmaps.identifier(
                "ic_menu_info_details", "drawable", "com.example"));
        assertNull(new Resources().getDrawable(0x01FFFFFF));
    }
}
