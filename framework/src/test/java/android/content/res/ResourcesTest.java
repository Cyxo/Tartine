package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import java.io.InputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.DisplayConfig;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.ResValue;
import tartine.fw.ThemeMode;

/**
 * The desktop device Resources mapping: a 480x960 mdpi surface whose
 * Configuration is the live device configuration (not AOSP's "completely
 * undefined" no-arg Configuration). Source:
 * aosp-mirror/platform_frameworks_base
 * core/java/android/content/res/Resources.java (getConfiguration,
 * getDisplayMetrics, getColor) plus Configuration.setToDefaults().
 */
class ResourcesTest {

    @BeforeEach
    @AfterEach
    void resetDisplayConfig() {
        DisplayConfig.reset();
        ThemeMode.setDark(false);
        AppResources.install(null);
        AppResources.installFrameworkHost(null);
    }

    @Test
    void servesLiveDeviceConfiguration() {
        Resources resources = new Resources();
        Configuration config = resources.getConfiguration();

        assertEquals(1.0f, config.fontScale);
        assertEquals(160, config.densityDpi);
        assertEquals(480, config.screenWidthDp);
        assertEquals(960, config.screenHeightDp);
        assertEquals(480, config.smallestScreenWidthDp);
        assertEquals(Configuration.ORIENTATION_PORTRAIT, config.orientation);
        // 480x960 dp: large per AOSP's "640x480 dp or larger" threshold,
        // long (taller than 5:3), and wide enough for the compat bit.
        assertEquals(Configuration.SCREENLAYOUT_SIZE_LARGE,
                config.screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK);
        assertEquals(Configuration.SCREENLAYOUT_LONG_YES,
                config.screenLayout & Configuration.SCREENLAYOUT_LONG_MASK);
        assertEquals(Configuration.SCREENLAYOUT_COMPAT_NEEDED,
                config.screenLayout & Configuration.SCREENLAYOUT_COMPAT_NEEDED);
        assertEquals(Configuration.SCREENLAYOUT_LAYOUTDIR_LTR,
                config.screenLayout & Configuration.SCREENLAYOUT_LAYOUTDIR_MASK);
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO, config.uiMode);

        assertEquals(Configuration.TOUCHSCREEN_FINGER, config.touchscreen);
        assertEquals(Configuration.KEYBOARD_NOKEYS, config.keyboard);
        assertEquals(Configuration.KEYBOARDHIDDEN_YES, config.keyboardHidden);
        assertEquals(Configuration.HARDKEYBOARDHIDDEN_YES,
                config.hardKeyboardHidden);
        assertEquals(Configuration.NAVIGATION_NONAV, config.navigation);
        assertEquals(Configuration.NAVIGATIONHIDDEN_YES,
                config.navigationHidden);

        // The Resources owns one stable configuration per instance.
        assertSame(config, resources.getConfiguration());
    }

    @Test
    void getIntegerReturnsTheIntegerValueNotFloatBits() {
        int integerId = 0x7F090001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(integerId, new ResValue(TypedValue.TYPE_INT_DEC, 14, null,
                integerId));
        AppResources.install(host);

        assertEquals(14, new Resources().getInteger(integerId));
    }

    @Test
    void frameworkHostServesSystemValuesWhenNoAppHostHasThem() {
        int colorId = 0x0106000B;
        FakeAppResourceHost framework = new FakeAppResourceHost();
        framework.putValue(colorId, new ResValue(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0x11223344, null, colorId));
        AppResources.installFrameworkHost(framework);

        assertEquals(0x11223344, new Resources().getColor(colorId));
    }

    @Test
    void appResourcesTakePrecedenceOverTheFrameworkHost() {
        int colorId = 0x0106000B;
        FakeAppResourceHost app = new FakeAppResourceHost();
        app.putValue(colorId, new ResValue(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xAAAAAAAA, null, colorId));
        FakeAppResourceHost framework = new FakeAppResourceHost();
        framework.putValue(colorId, new ResValue(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xBBBBBBBB, null, colorId));
        AppResources.install(app);
        AppResources.installFrameworkHost(framework);

        assertEquals(0xAAAAAAAA, new Resources().getColor(colorId));
    }

    @Test
    void frameworkHostServesSystemXmlDocuments() {
        int xmlId = 0x01090001;
        FakeAppResourceHost framework = new FakeAppResourceHost();
        framework.putDocument(xmlId, new tartine.fw.XmlNode(null, "vector",
                java.util.List.of(), java.util.List.of()));
        AppResources.installFrameworkHost(framework);

        XmlResourceParser parser = new Resources().getXml(xmlId);
        int event = parser.getEventType();
        while (event != org.xmlpull.v1.XmlPullParser.START_TAG
                && event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            event = parser.next();
        }
        assertEquals("vector", parser.getName());
    }

    @Test
    void getFontReadsFontResourceThroughHost() {
        int fontId = 0x7F040001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(fontId, FakeAppResourceHost.text("res/font/brand.ttf"));
        host.putAsset("res/font/brand.ttf", new byte[] {1, 2, 3, 4});
        AppResources.install(host);

        android.graphics.Typeface font = new Resources().getFont(fontId);

        assertTrue(font != null);
        assertTrue(font != android.graphics.Typeface.DEFAULT);
    }

    @Test
    void nightModeFollowsTheHostThemeSeam() {
        ThemeMode.setDark(true);
        try {
            assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                    | Configuration.UI_MODE_NIGHT_YES,
                    new Resources().getConfiguration().uiMode);
        } finally {
            ThemeMode.setDark(false);
        }
    }

    @Test
    void displayMetricsAgreeWithTheConfiguration() {
        Resources resources = new Resources();
        DisplayMetrics metrics = resources.getDisplayMetrics();
        final Configuration config = resources.getConfiguration();

        assertEquals(480, metrics.widthPixels);
        assertEquals(960, metrics.heightPixels);
        assertEquals(1.0f, metrics.density);
        assertEquals(160, metrics.densityDpi);
        assertEquals(160.0f, metrics.xdpi);
        assertEquals(160.0f, metrics.ydpi);
        assertEquals(metrics.density * config.fontScale,
                metrics.scaledDensity);
        assertSame(metrics, resources.getDisplayMetrics());
    }

    @Test
    void updateConfigurationAppliesCallerValues() {
        Resources resources = new Resources();
        Configuration configuration = new Configuration();
        configuration.setTo(resources.getConfiguration());
        configuration.fontScale = 1.4f;
        configuration.uiMode = Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_YES;
        DisplayMetrics metrics = new DisplayMetrics();
        metrics.setTo(resources.getDisplayMetrics());
        metrics.density = 2.0f;
        metrics.densityDpi = 320;
        metrics.scaledDensity = 2.8f;

        resources.updateConfiguration(configuration, metrics);

        assertEquals(1.4f, resources.getConfiguration().fontScale);
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_YES,
                resources.getConfiguration().uiMode);
        assertEquals(2.0f, resources.getDisplayMetrics().density);
        assertEquals(320, resources.getDisplayMetrics().densityDpi);
        assertEquals(2.8f, resources.getDisplayMetrics().scaledDensity);
    }

    @Test
    void callerNightModeOverridesTheHostTheme() {
        ThemeMode.setDark(true);
        Resources resources = new Resources();
        Configuration configuration = new Configuration(
                resources.getConfiguration());
        configuration.uiMode = Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO;

        resources.updateConfiguration(configuration, null);

        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO,
                resources.getConfiguration().uiMode);
    }

    @Test
    void resourceValuesAndThemesFollowPerContextNightMode() {
        int colorId = 0x7F060001;
        int styleId = 0x7F150001;
        int attrId = 0x7F040001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(colorId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFFEEEEEE));
        host.night().putValue(colorId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF111111));
        host.putStyleAttribute(styleId, attrId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF223344));
        host.night().putStyleAttribute(styleId, attrId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFFDDCCBB));
        AppResources.install(host);
        Resources resources = new Resources();
        Resources.Theme theme = resources.newTheme();
        theme.applyStyle(styleId, true);
        TypedValue resolved = new TypedValue();

        assertEquals(0xFFEEEEEE, resources.getColor(colorId));
        assertTrue(theme.resolveAttribute(attrId, resolved, true));
        assertEquals(0xFF223344, resolved.data);

        Configuration night = new Configuration(resources.getConfiguration());
        night.uiMode = Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_YES;
        resources.updateConfiguration(night, null);

        assertEquals(0xFF111111, resources.getColor(colorId));
        assertTrue(theme.resolveAttribute(attrId, resolved, true));
        assertEquals(0xFFDDCCBB, resolved.data);

        Configuration day = new Configuration(night);
        day.uiMode = Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO;
        resources.updateConfiguration(day, null);
        assertEquals(0xFFEEEEEE, resources.getColor(colorId));
    }

    @Test
    void configurationContextMergesTheBaseAndIgnoresUndefinedUiMode() {
        Context base = new Context();
        Configuration override = new Configuration();
        override.fontScale = 1.4f;
        override.uiMode = -1;

        Context derived = base.createConfigurationContext(override);

        Configuration config = derived.getResources().getConfiguration();
        assertEquals(1.4f, config.fontScale);
        assertEquals(base.getResources().getConfiguration().screenWidthDp,
                config.screenWidthDp);
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO, config.uiMode);
    }

    @Test
    void themedContextOwnsItsExplicitNightOverride() {
        Context base = new Context();
        ContextThemeWrapper themed = new ContextThemeWrapper(base, 0);
        Configuration override = new Configuration();
        override.uiMode = Configuration.UI_MODE_NIGHT_YES;

        themed.applyOverrideConfiguration(override);

        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_YES,
                themed.getResources().getConfiguration().uiMode);
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO,
                base.getResources().getConfiguration().uiMode);
        assertNotSame(base.getResources(), themed.getResources());
        assertSame(themed.getResources(), themed.getResources());
    }

    @Test
    void themedContextCanOverrideDarkHostToLight() {
        ThemeMode.setDark(true);
        Context base = new Context();
        ContextThemeWrapper themed = new ContextThemeWrapper(base, 0);
        Configuration override = new Configuration();
        override.uiMode = Configuration.UI_MODE_NIGHT_NO;

        themed.applyOverrideConfiguration(override);

        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_NO,
                themed.getResources().getConfiguration().uiMode);
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL
                | Configuration.UI_MODE_NIGHT_YES,
                base.getResources().getConfiguration().uiMode);
    }

    @Test
    void hostWindowMetricsDriveTheDeviceConfiguration() {
        DisplayConfig.set(1200, 2000, 2.5f);

        Resources resources = new Resources();
        final Configuration config = resources.getConfiguration();
        DisplayMetrics metrics = resources.getDisplayMetrics();

        assertEquals(1200, metrics.widthPixels);
        assertEquals(2000, metrics.heightPixels);
        assertEquals(2.5f, metrics.density);
        assertEquals(400, metrics.densityDpi);
        assertEquals(400.0f, metrics.xdpi);
        assertEquals(400.0f, metrics.ydpi);
        assertEquals(400, config.densityDpi);
        assertEquals(480, config.screenWidthDp);
        assertEquals(800, config.screenHeightDp);
        assertEquals(480, config.smallestScreenWidthDp);
        assertEquals(Configuration.ORIENTATION_PORTRAIT, config.orientation);
        assertEquals(Configuration.SCREENLAYOUT_SIZE_LARGE,
                config.screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK);
    }

    @Test
    void phoneSizedWindowIsNormalScreenLayout() {
        // 1080x2340 px at 2.625x = 411x891 dp, a typical phone viewport.
        DisplayConfig.set(1080, 2340, 2.625f);

        Configuration config = new Resources().getConfiguration();

        assertEquals(411, config.screenWidthDp);
        assertEquals(891, config.screenHeightDp);
        assertEquals(411, config.smallestScreenWidthDp);
        assertEquals(Configuration.SCREENLAYOUT_SIZE_NORMAL,
                config.screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK);
        assertEquals(Configuration.SCREENLAYOUT_LONG_YES,
                config.screenLayout & Configuration.SCREENLAYOUT_LONG_MASK);
        assertEquals(Configuration.SCREENLAYOUT_COMPAT_NEEDED,
                config.screenLayout & Configuration.SCREENLAYOUT_COMPAT_NEEDED);
    }

    @Test
    void landscapeHostWindowFlipsOrientation() {
        DisplayConfig.set(2000, 1200, 2.5f);

        Configuration config = new Resources().getConfiguration();

        assertEquals(800, config.screenWidthDp);
        assertEquals(480, config.screenHeightDp);
        assertEquals(480, config.smallestScreenWidthDp);
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, config.orientation);
    }

    @Test
    void existingResourcesRefreshAfterWindowResize() {
        Resources resources = new Resources();
        Configuration config = resources.getConfiguration();
        DisplayMetrics metrics = resources.getDisplayMetrics();

        DisplayConfig.setSize(960, 480);

        assertSame(config, resources.getConfiguration());
        assertSame(metrics, resources.getDisplayMetrics());
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, config.orientation);
        assertEquals(960, config.screenWidthDp);
        assertEquals(480, config.screenHeightDp);
        assertEquals(960, metrics.widthPixels);
        assertEquals(480, metrics.heightPixels);
        assertEquals(1.0f, metrics.density);

        DisplayConfig.setSize(480, 960);
        assertSame(config, resources.getConfiguration());
        assertEquals(Configuration.ORIENTATION_PORTRAIT, config.orientation);
        assertEquals(480, metrics.widthPixels);
        assertEquals(960, metrics.heightPixels);
    }

    @Test
    void physicalWidthDecidesLandscapeWhenRoundedDpSizesTie() {
        DisplayConfig.set(1000, 1000, 2.5f);
        Resources resources = new Resources();
        Configuration config = resources.getConfiguration();

        DisplayConfig.setSize(1001, 1000);

        assertSame(config, resources.getConfiguration());
        assertEquals(400, config.screenWidthDp);
        assertEquals(400, config.screenHeightDp);
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, config.orientation);
    }

    @Test
    void systemResourcesShareLiveMetricsWithoutAppResourceLeakage() {
        DisplayConfig.set(1080, 1920, 2.0f);
        int appColor = 0x7F020000;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(appColor, new ResValue(TypedValue.TYPE_INT_COLOR_ARGB8,
                0xFF123456, null, appColor));
        AppResources.install(host);

        Resources system = Resources.getSystem();

        assertSame(system, Resources.getSystem());
        assertEquals(2.0f, system.getDisplayMetrics().density);
        assertEquals(320, system.getDisplayMetrics().densityDpi);
        assertSame(system.getDisplayMetrics(), system.getDisplayMetrics());
        // The app table remains visible to app Resources, never to getSystem.
        assertEquals(0xFF123456, new Resources().getColor(appColor));
        assertThrows(UnsupportedOperationException.class,
                () -> system.getColor(appColor));
        // The generated framework baseline is still available.
        assertEquals(0xFFFFFFFF, system.getColor(17170461));
    }

    @Test
    void rawResourceValueCarriesSelectedConfigurationDensity()
            throws Exception {
        int icon = 0x7F040000;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(icon, new ResValue(TypedValue.TYPE_STRING, 0,
                "res/drawable-hdpi/icon.png", icon, 240));
        host.putAsset("res/drawable-hdpi/icon.png", new byte[] {1, 2, 3});
        AppResources.install(host);
        Resources resources = new Resources();
        TypedValue opened = new TypedValue();

        try (InputStream stream = resources.openRawResource(icon, opened)) {
            assertEquals(3, stream.available());
        }
        TypedValue resolved = new TypedValue();
        resources.getValue(icon, resolved, true);

        assertEquals(240, opened.density);
        assertEquals(icon, opened.resourceId);
        assertEquals(240, resolved.density);
    }

    @Test
    void knownSystemColorResolvesThroughTheBaselineTable() {
        Resources resources = new Resources();
        // android.R.color.white (0x0106001D = 17170461) from the
        // generated SystemColors baseline.
        assertEquals(0xFFFFFFFF, resources.getColor(17170461));
        assertEquals(0xFFFFFFFF, resources.getColor(17170461, null));
    }

    @Test
    void themeAttributeColorResolvesThroughTheTheme() {
        int attrId = 0x7F040001;
        int colorId = 0x7F060001;
        int styleId = 0x7F150001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(colorId, new ResValue(TypedValue.TYPE_ATTRIBUTE, attrId,
                null, colorId));
        host.putStyleAttribute(styleId, attrId,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xFF112233));
        AppResources.install(host);
        Context context = new Context();
        context.getTheme().applyStyle(styleId, true);
        Resources resources = new Resources();

        assertEquals(0xFF112233,
                resources.getColor(colorId, context.getTheme()));
        android.graphics.drawable.Drawable drawable =
                resources.getDrawable(colorId, context.getTheme());
        assertTrue(drawable instanceof android.graphics.drawable.ColorDrawable);
        assertEquals(0xFF112233,
                ((android.graphics.drawable.ColorDrawable) drawable)
                        .getColor());
    }

    @Test
    void themeAttributeReferenceToColorResourceResolves() {
        int attrId = 0x7F040001;
        int colorId = 0x7F060001;
        int referencedColor = 0x7F060002;
        int styleId = 0x7F150001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(colorId, new ResValue(TypedValue.TYPE_ATTRIBUTE, attrId,
                null, colorId));
        host.putValue(referencedColor, new ResValue(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF445566, null,
                referencedColor));
        host.putStyleAttribute(styleId, attrId,
                FakeAppResourceHost.reference(referencedColor));
        AppResources.install(host);
        Context context = new Context();
        context.getTheme().applyStyle(styleId, true);

        assertEquals(0xFF445566, new Resources().getColor(colorId,
                context.getTheme()));
    }

    @Test
    void unknownColorThrowsTheNamedGap() {
        Resources resources = new Resources();
        UnsupportedOperationException e = assertThrows(
                UnsupportedOperationException.class,
                () -> resources.getColor(0x7F010000));
        assertTrue(e.getMessage().contains("Resources;->getColor(I)I"));
        assertTrue(e.getMessage().contains("id=7f010000"));
    }
}
