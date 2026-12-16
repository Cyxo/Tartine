package android.content.res;

import android.content.pm.ApplicationInfo;
import android.content.res.loader.ResourcesLoader;
import android.graphics.Movie;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.util.Xml;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import tartine.fw.AppResourceHost;
import tartine.fw.AppResources;
import tartine.fw.DisplayConfig;
import tartine.fw.ResValue;
import tartine.fw.SystemBitmaps;
import tartine.fw.SystemColors;
import tartine.fw.SystemDrawables;
import tartine.fw.ThemeMode;

    public class Resources {

    public static final int ID_NULL = 0;

    public Resources(AssetManager arg0, DisplayMetrics arg1, Configuration arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/res/Resources;-><init>(Landroid/content/res/AssetManager;Landroid/util/DisplayMetrics;Landroid/content/res/Configuration;)V");
    }

    public void addLoaders(ResourcesLoader[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/res/Resources;->addLoaders([Landroid/content/res/loader/ResourcesLoader;)V");
    }

    public final void finishPreloading() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/res/Resources;->finishPreloading()V");
    }

    public final void flushLayoutCache() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/res/Resources;->flushLayoutCache()V");
    }

    public XmlResourceParser getAnimation(int arg0) {
        return getXml(arg0);
    }

    /**
     * The shell answers its own {@link AssetManager}, reading APK assets
     * through the installed {@link AppResourceHost} (a real device routes this
     * through its native asset manager).
     */
    public final AssetManager getAssets() {
        return mAssets;
    }

    private final AssetManager mAssets = new AssetManager();

    public static int getAttributeSetSourceResId(AttributeSet arg0) {
        return 0;
    }

    public boolean getBoolean(int arg0) {
        ResValue value = hostValue(arg0);
        if (value != null && value.type == TypedValue.TYPE_INT_BOOLEAN) {
            return value.data != 0;
        }
        throw gap("getBoolean(I)Z", arg0);
    }

    /**
     * Ported behavior. AOSP: {@code Resources.getColor(int)} returns
     * {@code getColorStateList(id).getDefaultColor()}
     * (frameworks/base core/java/android/content/res/Resources.java). The
     * installed app's table answers first; the generated android-package
     * baseline ({@link SystemColors}) backs system color ids.
     */
    public int getColor(int arg0) {
        return getColor(arg0, null);
    }

    /**
     * AOSP: {@code Resources.getColor(int, Theme)} resolves through theme-based
     * getValue; the installed table already resolves references, so both
     * overloads read the same value. A complex-color XML resource answers its
     * default color, matching AOSP's
     * {@code loadComplexColor(value, id, theme).getDefaultColor()} route
     * (a selector's default item or a gradient's first stop).
     */
    public int getColor(int arg0, Resources.Theme arg1) {
        ResValue value = hostValue(arg0);
        if (value != null) {
            if (value.type == TypedValue.TYPE_ATTRIBUTE) {
                ComplexColor color = loadComplexColor(typedValue(value), arg0,
                        arg1);
                return color == null ? 0 : color.getDefaultColor();
            }
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
            if (value.type == TypedValue.TYPE_STRING && value.string != null) {
                if (value.string.endsWith(".xml")) {
                    ComplexColor color = loadComplexColor(typedValue(value),
                            arg0, arg1);
                    return color == null ? 0 : color.getDefaultColor();
                }
                return parseColorText(value.string);
            }
            return value.data;
        }
        Integer fallback = SystemColors.get(arg0);
        if (fallback == null) {
            throw gap("getColor(I)I", arg0);
        }
        return fallback;
    }

    public ColorStateList getColorStateList(int arg0) {
        return getColorStateList(arg0, null);
    }

    /**
     * AOSP {@code Resources.getColorStateList}: a flat color answers a
     * one-entry list; a {@code <selector>} file (the compiled value is the
     * XML path string) parses through {@link ColorStateList#createFromXml}.
     * A gradient resource is not a state list, so it reports the AOSP
     * {@code NotFoundException} instead of being flattened into its stops.
     */
    public ColorStateList getColorStateList(int arg0, Resources.Theme arg1) {
        ResValue value = hostValue(arg0);
        if (value != null && value.type == TypedValue.TYPE_STRING
                && value.string != null && value.string.endsWith(".xml")) {
            ComplexColor color = loadComplexColor(typedValue(value), arg0, arg1);
            if (color instanceof ColorStateList) {
                return (ColorStateList) color;
            }
            if (color != null) {
                throw new NotFoundException("Can't find ColorStateList from "
                        + "drawable resource ID #0x"
                        + Integer.toHexString(arg0));
            }
        }
        return ColorStateList.valueOf(getColor(arg0, arg1));
    }

    /**
     * AOSP {@code Resources.loadComplexColor}: resolves an inline color, a
     * {@code #rrggbb} string, or a {@code <selector>}/{@code <gradient>} XML
     * resource. The returned color keeps the parsed state or shader.
     */
    public ComplexColor loadComplexColor(TypedValue value, int id,
            Resources.Theme theme) {
        if (value == null) {
            return null;
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return ColorStateList.valueOf(value.data);
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE && theme != null) {
            TypedValue resolved = new TypedValue();
            if (!theme.resolveAttribute(value.data, resolved, true)) {
                return null;
            }
            return loadComplexColor(resolved,
                    resolved.resourceId != 0 ? resolved.resourceId : id, theme);
        }
        if (value.type == TypedValue.TYPE_REFERENCE && theme != null) {
            ResValue referenced = hostValue(value.data);
            if (referenced != null) {
                return loadComplexColor(typedValue(referenced), value.data,
                        theme);
            }
            return null;
        }
        if (value.type != TypedValue.TYPE_STRING || value.string == null) {
            return null;
        }
        String file = value.string.toString();
        if (!file.endsWith(".xml")) {
            return ColorStateList.valueOf(parseColorText(file));
        }
        int resourceId = id != 0 ? id : value.resourceId;
        if (resourceId == 0) {
            return null;
        }
        try (XmlResourceParser parser = getXml(resourceId)) {
            int event = parser.getEventType();
            while (event != XmlPullParser.START_TAG
                    && event != XmlPullParser.END_DOCUMENT) {
                event = parser.next();
            }
            if (event != XmlPullParser.START_TAG) {
                throw new NotFoundException("No start tag in " + file);
            }
            String name = parser.getName();
            if ("gradient".equals(name)) {
                return GradientColor.createFromXmlInner(this, parser,
                        Xml.asAttributeSet(parser), theme);
            }
            if ("selector".equals(name)) {
                return ColorStateList.createFromXml(this, parser, theme);
            }
            throw new NotFoundException("File " + file
                    + " is not a complex color");
        } catch (XmlPullParserException | IOException e) {
            NotFoundException failure = new NotFoundException("File " + file
                    + " from complex color resource ID #0x"
                    + Integer.toHexString(resourceId));
            failure.initCause(e);
            throw failure;
        }
    }

    /**
     * Package view of {@link #loadComplexColor(TypedValue, int, Theme)} for a
     * resource id, used by {@link TypedArray#getComplexColor(int)}.
     */
    ComplexColor loadComplexColor(int resId, Resources.Theme theme) {
        ResValue value = hostValue(resId);
        return value == null ? null
                : loadComplexColor(typedValue(value), resId, theme);
    }

    /** Parses {@code #rgb}/{@code #argb}/{@code #rrggbb}/{@code #aarrggbb}. */
    static int parseColorText(String text) {
        if (text == null || text.isEmpty() || text.charAt(0) != '#') {
            return 0;
        }
        try {
            String digits = text.substring(1);
            if (digits.length() == 3 || digits.length() == 4) {
                StringBuilder expanded = new StringBuilder();
                for (int i = 0; i < digits.length(); i++) {
                    expanded.append(digits.charAt(i)).append(digits.charAt(i));
                }
                digits = expanded.toString();
            }
            if (digits.length() == 6) {
                digits = "ff" + digits;
            }
            return (int) Long.parseLong(digits, 16);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * AOSP Resources.getDisplayMetrics (Resources.java:2238-2240) returns the
     * ResourcesImpl metrics; the desktop shell has no ResourcesImpl, so the
     * host window's metrics are owned here.
     */
    private static DisplayMetrics probeDisplayMetrics(float fontScale) {
        DisplayMetrics metrics = new DisplayMetrics();
        updateDisplayMetrics(metrics, fontScale);
        return metrics;
    }

    private static void updateDisplayMetrics(DisplayMetrics metrics,
            float fontScale) {
        metrics.widthPixels = DisplayConfig.widthPixels();
        metrics.heightPixels = DisplayConfig.heightPixels();
        metrics.density = DisplayConfig.density();
        metrics.densityDpi = DisplayConfig.densityDpi();
        metrics.scaledDensity = metrics.density * fontScale;
        metrics.xdpi = metrics.densityDpi;
        metrics.ydpi = metrics.densityDpi;
    }

    public Configuration getConfiguration() {
        refreshFromDisplayConfig();
        return mConfiguration;
    }

    public float getDimension(int arg0) {
        ResValue value = requireValue("getDimension(I)F", arg0);
        return TypedValue.complexToDimension(value.data, mMetrics);
    }

    public int getDimensionPixelOffset(int arg0) {
        ResValue value = requireValue("getDimensionPixelOffset(I)I", arg0);
        return TypedValue.complexToDimensionPixelOffset(value.data, mMetrics);
    }

    public int getDimensionPixelSize(int arg0) {
        ResValue value = requireValue("getDimensionPixelSize(I)I", arg0);
        return TypedValue.complexToDimensionPixelSize(value.data, mMetrics);
    }

    public DisplayMetrics getDisplayMetrics() {
        refreshFromDisplayConfig();
        return mMetrics;
    }

    /**
     * AOSP Resources.getDrawable: a color resource becomes a
     * {@link android.graphics.drawable.ColorDrawable}, an XML drawable is
     * inflated through {@link Drawable#createFromXml}, and a bitmap asset is
     * decoded through {@code BitmapFactory}. A missing host value keeps the
     * named-gap boundary so the unresolved id stays visible in probe output.
     */
    public Drawable getDrawable(int arg0) {
        return getDrawable(arg0, null);
    }

    public Drawable getDrawable(int arg0, Resources.Theme arg1) {
        return getDrawable(arg0, arg1, 0);
    }

    private Drawable getDrawable(int arg0, Resources.Theme arg1, int densityDpi) {
        if (arg0 == 0) {
            return null;
        }
        if (isSystemResource(arg0)) {
            // Keep the widget-compatible vector versions ahead of the generic
            // bitmap baseline; all other catalog ids decode below.
            Drawable vector = SystemDrawables.get(this, arg0,
                    densityDpi > 0 ? densityDpi : mMetrics.densityDpi);
            if (vector != null) {
                return vector;
            }
        }
        ResValue value = hostValue(arg0, densityDpi);
        if (value == null) {
            if (isSystemResource(arg0)) {
                android.util.Log.w(Resources.class.getName(),
                        "framework drawable unavailable: 0x"
                        + Integer.toHexString(arg0));
                return null;
            }
            throw gap("getDrawable(I)Landroid/graphics/drawable/Drawable;", arg0);
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE && arg1 != null) {
            TypedValue resolved = new TypedValue();
            if (!arg1.resolveAttribute(value.data, resolved, true)) {
                return null;
            }
            if (resolved.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && resolved.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return new android.graphics.drawable.ColorDrawable(
                        resolved.data);
            }
            if (resolved.type == TypedValue.TYPE_REFERENCE) {
                return getDrawable(resolved.data, arg1, densityDpi);
            }
            if (resolved.type == TypedValue.TYPE_STRING
                    && resolved.resourceId != 0) {
                return getDrawable(resolved.resourceId, arg1, densityDpi);
            }
            return null;
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return new android.graphics.drawable.ColorDrawable(value.data);
        }
        if (value.type == TypedValue.TYPE_STRING && value.string != null) {
            if (value.string.endsWith(".xml")) {
                if (isSystemResource(arg0)) {
                    // A shipped framework drawable whose XML root the shell
                    // does not implement degrades to a logged gap, never an
                    // app crash (framework resources are not app code).
                    try {
                        return Drawable.createFromXml(this, getXml(arg0), arg1);
                    } catch (RuntimeException unfinished) {
                        android.util.Log.w(Resources.class.getName(),
                                "framework drawable 0x"
                                + Integer.toHexString(arg0) + ": "
                                + unfinished.getMessage());
                        return null;
                    }
                }
                return Drawable.createFromXml(this, getXml(arg0), arg1);
            }
            try (InputStream stream = openAsset(value)) {
                if (stream == null) {
                    throw gap("getDrawable(I)Landroid/graphics/drawable/Drawable;",
                            arg0);
                }
                TypedValue typed = typedValue(value);
                android.graphics.BitmapFactory.Options options =
                        new android.graphics.BitmapFactory.Options();
                // A nine-patch's one-pixel marker border must survive decoding
                // at its source density; NinePatchDrawable applies the target
                // density when it draws, like AOSP's density-less canvas path.
                boolean ninePatch = value.string.endsWith(".9.png");
                options.inScaled = !ninePatch;
                if (densityDpi > 0) {
                    options.inTargetDensity = densityDpi;
                }
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory
                        .decodeResourceStream(this, typed, stream, null, options);
                if (bitmap == null) {
                    throw gap("getDrawable(I)Landroid/graphics/drawable/Drawable;",
                            arg0);
                }
                if (ninePatch) {
                    // aapt2-compiled PNGs carry the stretch/padding chunk and
                    // have no marker border; uncompiled assets keep markers.
                    byte[] chunk = bitmap.getNinePatchChunk();
                    android.graphics.NinePatch patch =
                            chunk != null
                            && android.graphics.NinePatch.isNinePatchChunk(
                                    chunk)
                            ? new android.graphics.NinePatch(bitmap, chunk,
                                    value.string)
                            : android.graphics.NinePatch
                                    .tartineFromMarkerBitmap(bitmap,
                                            value.string);
                    android.graphics.drawable.NinePatchDrawable drawable =
                            new android.graphics.drawable.NinePatchDrawable(
                                    this, patch);
                    if (densityDpi > 0) {
                        drawable.setTargetDensity(densityDpi);
                    }
                    return drawable;
                }
                android.graphics.drawable.BitmapDrawable drawable =
                        new android.graphics.drawable.BitmapDrawable(this, bitmap);
                if (densityDpi > 0) {
                    drawable.setTargetDensity(densityDpi);
                }
                return drawable;
            } catch (IOException unavailable) {
                throw gap("getDrawable(I)Landroid/graphics/drawable/Drawable;", arg0);
            }
        }
        throw gap("getDrawable(I)Landroid/graphics/drawable/Drawable;", arg0);
    }

    public Drawable getDrawableForDensity(int arg0, int arg1) {
        return getDrawable(arg0, null, arg1);
    }

    public Drawable getDrawableForDensity(int arg0, int arg1, Resources.Theme arg2) {
        return getDrawable(arg0, arg2, arg1);
    }

    public float getFloat(int arg0) {
        ResValue value = requireValue("getFloat(I)F", arg0);
        return Float.intBitsToFloat(value.data);
    }

    /**
     * AOSP {@code Resources.getFont}: reads a {@code res/font} file resource
     * through the installed host and builds a typeface from its bytes, so an
     * app's bundled face renders instead of a desktop substitute.
     */
    public Typeface getFont(int arg0) {
        return getFont(arg0, null);
    }

    public Typeface getFont(int arg0, Resources.Theme arg1) {
        ResValue value = hostValue(arg0);
        if (value != null && value.type == TypedValue.TYPE_STRING
                && value.string != null) {
            try (InputStream stream = openAsset(value)) {
                if (stream != null) {
                    Typeface font = Typeface.tartineFromData(
                            stream.readAllBytes());
                    if (font != null) {
                        return font;
                    }
                }
            } catch (IOException ignored) {
                // Fall through to the named gap below.
            }
        }
        throw gap("getFont(I)Landroid/graphics/Typeface;", arg0);
    }

    public float getFraction(int arg0, int arg1, int arg2) {
        ResValue value = requireValue("getFraction(III)F", arg0);
        return TypedValue.complexToFraction(value.data, arg1, arg2);
    }

    public int getIdentifier(String arg0, String arg1, String arg2) {
        AppResourceHost host = appHost();
        int id = host == null ? 0 : host.identifier(arg0, arg1, arg2);
        if (id == 0) {
            AppResourceHost framework = AppResources.frameworkHost();
            if (framework != null) {
                id = framework.identifier(arg0, arg1, arg2);
            }
        }
        return id != 0 ? id : SystemBitmaps.identifier(arg0, arg1, arg2);
    }

    public int[] getIntArray(int arg0) {
        List<ResValue> values = hostArray(arg0);
        if (values == null) {
            throw gap("getIntArray(I)[I", arg0);
        }
        int[] result = new int[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i).data;
        }
        return result;
    }

    public int getInteger(int arg0) {
        ResValue value = requireValue("getInteger(I)I", arg0);
        return value.data;
    }

    public XmlResourceParser getLayout(int arg0) {
        return getXml(arg0);
    }

    public Movie getMovie(int arg0) {
        throw gap("getMovie(I)Landroid/graphics/Movie;", arg0);
    }

    public String getQuantityString(int arg0, int arg1) {
        return getString(arg0);
    }

    public String getQuantityString(int arg0, int arg1, Object[] arg2) {
        return getString(arg0, arg2);
    }

    public CharSequence getQuantityText(int arg0, int arg1) {
        return getText(arg0);
    }

    public String getResourceEntryName(int arg0) {
        return resourceNamePart(arg0, 2);
    }

    public String getResourceName(int arg0) {
        String pkg = resourceNamePart(arg0, 0);
        String type = resourceNamePart(arg0, 1);
        String entry = resourceNamePart(arg0, 2);
        if (pkg == null || type == null || entry == null) {
            throw gap("getResourceName(I)Ljava/lang/String;", arg0);
        }
        return pkg + ":" + type + "/" + entry;
    }

    public String getResourcePackageName(int arg0) {
        return resourceNamePart(arg0, 0);
    }

    public String getResourceTypeName(int arg0) {
        return resourceNamePart(arg0, 1);
    }

    private String resourceNamePart(int arg0, int part) {
        AppResourceHost host = appHost();
        String name = host == null ? null : host.resourceName(arg0, part);
        if (name == null) {
            AppResourceHost framework = AppResources.frameworkHost();
            if (framework != null) {
                name = framework.resourceName(arg0, part);
            }
        }
        if (name == null) {
            name = SystemBitmaps.resourceName(arg0, part);
        }
        if (name == null) {
            throw gap("getResourceName(I)Ljava/lang/String;", arg0);
        }
        return name;
    }

    public String getString(int arg0) {
        ResValue value = requireValue("getString(I)Ljava/lang/String;", arg0);
        if (value.string != null) {
            return value.string;
        }
        String text = TypedValue.coerceToString(value.type, value.data);
        return text == null ? "" : text;
    }

    public String getString(int arg0, Object[] arg1) {
        return String.format(getString(arg0), arg1);
    }

    public String[] getStringArray(int arg0) {
        List<ResValue> values = hostArray(arg0);
        if (values == null) {
            throw gap("getStringArray(I)[Ljava/lang/String;", arg0);
        }
        String[] result = new String[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i).string;
        }
        return result;
    }

    private static volatile Resources mSystem;

    /**
     * AOSP Resources.getSystem: the shared, application-independent resource
     * table. Library code uses its display metrics when decoding packaged
     * animations; app resource tables must not leak into that shared object.
     */
    public static Resources getSystem() {
        Resources resources = mSystem;
        if (resources == null) {
            synchronized (Resources.class) {
                resources = mSystem;
                if (resources == null) {
                    resources = new Resources(true);
                    mSystem = resources;
                }
            }
        }
        return resources;
    }

    public CharSequence getText(int arg0) {
        return getString(arg0);
    }

    public CharSequence getText(int arg0, CharSequence arg1) {
        ResValue value = hostValue(arg0);
        if (value == null) {
            return arg1;
        }
        return value.string != null ? value.string
                : TypedValue.coerceToString(value.type, value.data);
    }

    public CharSequence[] getTextArray(int arg0) {
        return getStringArray(arg0);
    }

    public void getValue(int arg0, TypedValue arg1, boolean arg2) {
        getValue(arg0, arg1, 0);
    }

    private void getValue(int arg0, TypedValue arg1, int densityDpi) {
        ResValue value = hostValue(arg0, densityDpi);
        if (value == null) {
            // A framework resource outside the generated bitmap/color
            // baselines is present on a device but not in this shell. Answer
            // TYPE_NULL so drawable caches can skip it; asking for its
            // drawable still reports the visible unresolved-resource warning.
            if (isSystemResource(arg0)) {
                arg1.type = TypedValue.TYPE_NULL;
                arg1.data = 0;
                arg1.string = null;
                arg1.resourceId = arg0;
                arg1.density = 0;
                return;
            }
            throw gap("getValue(ILandroid/util/TypedValue;Z)V", arg0);
        }
        putValue(arg1, value);
    }

    public void getValue(String arg0, TypedValue arg1, boolean arg2) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Resources.getValue(String, TypedValue, boolean)");
    }

    public void getValueForDensity(int arg0, int arg1, TypedValue arg2, boolean arg3) {
        getValue(arg0, arg2, arg1);
    }

    /**
     * AOSP Resources.getXml reads the compiled XML resource as a pull parser;
     * the host decodes the app's AXML into {@code tartine.fw.XmlNode} and the
     * shell replays it.
     */
    public XmlResourceParser getXml(int arg0) {
        AppResourceHost host = resourceHost();
        if (host != null) {
            tartine.fw.XmlNode node = host.xml(arg0);
            if (node != null) {
                return new XmlResourceParserImpl(node);
            }
        }
        AppResourceHost framework = frameworkResourceHost();
        if (framework != null) {
            tartine.fw.XmlNode node = framework.xml(arg0);
            if (node != null) {
                return new XmlResourceParserImpl(node);
            }
        }
        // AOSP getXml on a non-XML resource (a flat color, a missing id, a
        // value without a document) throws NotFoundException; appcompat's
        // ComplexColor inflation relies on that to fall back to flat colors.
        throw new NotFoundException("Resource ID #0x"
                + Integer.toHexString(arg0));
    }

    public final Resources.Theme newTheme() {
        return new Theme(this);
    }

    public TypedArray obtainAttributes(AttributeSet arg0, int[] arg1) {
        return Theme.readAttributes(this, null, arg0, arg1);
    }

    public TypedArray obtainTypedArray(int arg0) {
        List<ResValue> values = hostArray(arg0);
        if (values == null) {
            throw gap("obtainTypedArray(I)Landroid/content/res/TypedArray;", arg0);
        }
        ResValue[] array = values.toArray(new ResValue[0]);
        return new TypedArray(this, null, new int[array.length], array);
    }

    public InputStream openRawResource(int arg0) {
        return openRawResource(arg0, new TypedValue());
    }

    public InputStream openRawResource(int arg0, TypedValue arg1) {
        ResValue value = hostValue(arg0);
        if (value != null && value.type == TypedValue.TYPE_STRING
                && value.string != null) {
            InputStream stream = openAsset(value);
            if (stream != null) {
                putValue(arg1, value);
                return stream;
            }
        }
        throw gap("openRawResource(I)Ljava/io/InputStream;", arg0);
    }

    private InputStream openAsset(ResValue value) {
        AppResourceHost host = appHost();
        byte[] bytes = host == null ? null : host.asset(value.string);
        return bytes == null ? SystemBitmaps.open(value.string)
                : new ByteArrayInputStream(bytes);
    }

    private static TypedValue typedValue(ResValue value) {
        TypedValue typed = new TypedValue();
        putValue(typed, value);
        return typed;
    }

    private static void putValue(TypedValue target, ResValue value) {
        target.type = value.type;
        target.data = value.data;
        target.string = value.string;
        target.resourceId = value.sourceId;
        target.density = value.density;
    }

    public AssetFileDescriptor openRawResourceFd(int arg0) {
        throw gap("openRawResourceFd(I)Landroid/content/res/AssetFileDescriptor;", arg0);
    }

    public void parseBundleExtra(String arg0, AttributeSet arg1, Bundle arg2) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Resources.parseBundleExtra");
    }

    public void parseBundleExtras(XmlResourceParser arg0, Bundle arg1) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Resources.parseBundleExtras");
    }

    public static void registerResourcePaths(String arg0, ApplicationInfo arg1) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Resources.registerResourcePaths");
    }

    public void removeLoaders(ResourcesLoader[] arg0) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Resources.removeLoaders");
    }

    /**
     * AOSP Resources.updateConfiguration copies the caller's values into the
     * live ResourcesImpl configuration and metrics. AppCompat uses this when
     * applying a per-app locale or night mode, so keep those overrides until
     * the host display configuration itself changes. The host theme supplies
     * the base configuration; an explicit app night-mode override may then
     * replace its night bit, while FOLLOW_SYSTEM carries the base bit through.
     */
    public void updateConfiguration(Configuration arg0, DisplayMetrics arg1) {
        if (arg0 != null) {
            mConfiguration.setTo(arg0);
        }
        if (arg1 != null) {
            mMetrics.setTo(arg1);
        } else {
            updateDisplayMetrics(mMetrics, mConfiguration.fontScale);
        }
        mDisplayConfigRevision = DisplayConfig.revision();
    }

    // ---- host value helpers ---------------------------------------------

    /** Whether this is the application-independent {@link #getSystem()} table. */
    private final boolean mSystemOnly;

    /** The installed app table, except on the shared system Resources. */
    private AppResourceHost appHost() {
        return mSystemOnly ? null : AppResources.host();
    }

    /** App table configured by this Resources, not by the process startup theme. */
    private AppResourceHost resourceHost() {
        AppResourceHost host = appHost();
        return host == null ? null : host.forNightMode(isNightMode());
    }

    private AppResourceHost frameworkResourceHost() {
        AppResourceHost host = AppResources.frameworkHost();
        return host == null ? null : host.forNightMode(isNightMode());
    }

    private boolean isNightMode() {
        refreshFromDisplayConfig();
        return (mConfiguration.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private static boolean isNightMode(Resources resources) {
        return resources == null ? ThemeMode.isDark() : resources.isNightMode();
    }

    private ResValue hostValue(int resId) {
        return hostValue(resId, 0);
    }

    private ResValue hostValue(int resId, int densityDpi) {
        AppResourceHost host = resourceHost();
        ResValue value = host == null ? null : host.value(resId, densityDpi);
        if (value == null) {
            AppResourceHost framework = frameworkResourceHost();
            if (framework != null) {
                value = framework.value(resId, densityDpi);
            }
        }
        int targetDensity = densityDpi > 0 ? densityDpi : mMetrics.densityDpi;
        return value != null ? value : SystemBitmaps.value(resId, targetDensity);
    }

    /**
     * Package view of the resolved value for {@link TypedArray#getValue}: a
     * reference to a flat color resolves to its final ARGB value, matching the
     * value AOSP's typed array hands color/vector readers.
     */
    ResValue resolveHostValue(int resId) {
        return hostValue(resId);
    }

    /**
     * App host first, then the framework resource host, for an attribute lookup.
     * Used by {@link Theme} so styled values can come from compiled framework
     * resources (styles/themes) as well as the installed app table.
     */
    private static ResValue lookupAttribute(AppResourceHost host, int attrId,
            int[] styles, boolean night) {
        ResValue value = host == null ? null
                : host.forNightMode(night).attribute(attrId, styles);
        if (value == null) {
            AppResourceHost framework = AppResources.frameworkHost();
            if (framework != null) {
                value = framework.forNightMode(night).attribute(attrId, styles);
            }
        }
        return value;
    }

    /** Package {@code 0x01} ids are framework resources ({@code android.R}). */
    private static boolean isSystemResource(int resId) {
        return (resId >>> 24) == 0x01;
    }

    private ResValue requireValue(String signature, int resId) {
        ResValue value = hostValue(resId);
        if (value == null) {
            throw gap(signature, resId);
        }
        return value;
    }

    /** Bag values (arrays, plurals) as an ordered value list, or null. */
    private List<ResValue> hostArray(int resId) {
        AppResourceHost host = resourceHost();
        List<ResValue> values = host == null ? null : host.arrayValues(resId);
        if (values == null) {
            AppResourceHost framework = frameworkResourceHost();
            if (framework != null) {
                values = framework.arrayValues(resId);
            }
        }
        return values;
    }

    private UnsupportedOperationException gap(String signature, int resId) {
        return new UnsupportedOperationException(
                "Tartine: not implemented: Landroid/content/res/Resources;->"
                        + signature + " (id=" + Integer.toHexString(resId) + ")");
    }

    /**
     * The device answers its AssetManager-scoped configuration (the
     * ResourcesKey's shared mMetrics.config); the shell owns one
     * Configuration per Resources.
     *
     * <p>This must be the *live* device configuration, not AOSP's "completely
     * undefined" {@code new Configuration()} (whose ctor runs unset() and
     * leaves {@code fontScale = 0}). Compose derives its {@code Density} from
     * exactly these two fields (androidx.compose.ui.unit.Density(context):
     * {@code displayMetrics.density} and {@code configuration.fontScale}, see
     * AndroidDensity.android.kt), and an {@code sp} value converts to
     * {@code value * fontScale * density} px. With fontScale left at 0 every
     * guest text size collapsed to 0 px, which the draw path then papered
     * over with a hardcoded 14 px fallback.
     */
    private final Configuration mConfiguration =
            probeConfiguration();

    /**
     * AOSP Resources.getDisplayMetrics (Resources.java:2238-2240) returns the
     * ResourcesImpl metrics; the desktop shell has no ResourcesImpl, so the
     * host window's metrics are owned here. Declared after {@code mConfiguration}
     * because the metrics scale with the configuration's font scale.
     */
    private final DisplayMetrics mMetrics =
            probeDisplayMetrics(mConfiguration.fontScale);

    private int mDisplayConfigRevision = DisplayConfig.revision();

    /** Refreshes the stable objects after a host viewport/configuration edit. */
    private void refreshFromDisplayConfig() {
        int revision = DisplayConfig.revision();
        if (mDisplayConfigRevision == revision) {
            return;
        }
        mConfiguration.setTo(probeConfiguration());
        updateDisplayMetrics(mMetrics, mConfiguration.fontScale);
        mDisplayConfigRevision = revision;
    }

    /**
     * Desktop device configuration built from the host window metrics.
     * Mirrors AOSP Configuration.setToDefaults() (fontScale = 1) and fills
     * the display values a real device reports: the framebuffer is the
     * pixel viewport, and the host content scale becomes the density, so dp
     * sizes stay stable across HiDPI windows. The screen-layout size/long
     * bits come from AOSP's {@code reduceScreenLayout} thresholds, and the
     * night bit follows the host light/dark preference resolved at startup
     * (see {@link ThemeMode}).
     */
    private static Configuration probeConfiguration() {
        Configuration config =
                new Configuration();
        config.setToDefaults();
        // A live device configuration also carries the system locale (the
        // deprecated single-locale field apps still read directly).
        config.locale = Locale.getDefault();
        config.densityDpi = DisplayConfig.densityDpi();
        config.screenWidthDp = DisplayConfig.screenWidthDp();
        config.screenHeightDp = DisplayConfig.screenHeightDp();
        config.smallestScreenWidthDp =
                DisplayConfig.smallestScreenWidthDp();
        config.orientation = DisplayConfig.isLandscape()
                ? Configuration.ORIENTATION_LANDSCAPE
                : Configuration.ORIENTATION_PORTRAIT;
        // The window's dp size is the display's dp size here, so the
        // device's screen layout follows from it. Start from a fully
        // claimed layout (LTR + long + xlarge) and let the AOSP reduction
        // lower the size/long bits; that leaves both bits defined instead
        // of the undefined value setToDefaults() installed.
        config.screenLayout = Configuration.reduceScreenLayout(
                Configuration.SCREENLAYOUT_LAYOUTDIR_LTR
                        | Configuration.SCREENLAYOUT_LONG_YES
                        | Configuration.SCREENLAYOUT_SIZE_XLARGE,
                Math.max(config.screenWidthDp, config.screenHeightDp),
                Math.min(config.screenWidthDp, config.screenHeightDp));
        config.touchscreen =
                Configuration.TOUCHSCREEN_FINGER;
        config.keyboard = Configuration.KEYBOARD_NOKEYS;
        config.keyboardHidden =
                Configuration.KEYBOARDHIDDEN_YES;
        config.hardKeyboardHidden =
                Configuration.HARDKEYBOARDHIDDEN_YES;
        config.navigation = Configuration.NAVIGATION_NONAV;
        config.navigationHidden =
                Configuration.NAVIGATIONHIDDEN_YES;
        config.uiMode = Configuration.UI_MODE_TYPE_NORMAL
                | (ThemeMode.isDark()
                        ? Configuration.UI_MODE_NIGHT_YES
                        : Configuration.UI_MODE_NIGHT_NO);
        return config;
    }

    /** Scratch mirror constructor (SkeletonGen): application resources. */
        public Resources() {
            this(false);
        }

        private Resources(boolean systemOnly) {
            mSystemOnly = systemOnly;
        }

        /**
         * Tartine: a resource theme, mirroring AOSP
         * {@code android.content.res.Resources.Theme}. Holds the ordered list
         * of style/theme resource ids applied to it (later ones win) and
         * resolves attributes through the installed {@link AppResourceHost}.
         */
        public static class Theme {

        private final Resources mResources;
        private final List<Integer> mStyles = new ArrayList<>();

        Theme(Resources resources) {
            mResources = resources;
        }

        /** Scratch mirror constructor (SkeletonGen). */
        public Theme() {
            this(null);
        }

        public void applyStyle(int arg0, boolean arg1) {
            if (arg0 == 0) {
                return;
            }
            if (arg1 || !mStyles.contains(arg0)) {
                mStyles.add(arg0);
            }
        }

        public void dump(int arg0, String arg1, String arg2) {
            // diagnostic only; nothing to dump in the shell
        }

        public boolean equals(Object arg0) {
            return this == arg0;
        }

        public int[] getAttributeResolutionStack(int arg0, int arg1, int arg2) {
            return new int[0];
        }

        public int getChangingConfigurations() {
            return 0;
        }

        public Drawable getDrawable(int arg0) {
            return mResources == null ? null : mResources.getDrawable(arg0, this);
        }

        public int getExplicitStyle(AttributeSet arg0) {
            return 0;
        }

        public Resources getResources() {
            return mResources;
        }

        public int hashCode() {
            return System.identityHashCode(this);
        }

        public TypedArray obtainStyledAttributes(AttributeSet arg0, int[] arg1, int arg2, int arg3) {
            return readAttributes(mResources, this, arg0, arg1, arg2, arg3);
        }

        public TypedArray obtainStyledAttributes(int arg0, int[] arg1) {
            return readAttributes(mResources, this, null, arg1, 0, arg0);
        }

        public TypedArray obtainStyledAttributes(int[] arg0) {
            return readAttributes(mResources, this, null, arg0, 0, 0);
        }

        public void rebase() {
            // no resource overlays in the shell
        }

        public boolean resolveAttribute(int arg0, TypedValue arg1, boolean arg2) {
            ResValue value = resolve(arg0);
            if (value == null) {
                return false;
            }
            if (arg2 && value.type == TypedValue.TYPE_ATTRIBUTE) {
                // AOSP resolveRefs: a style value written as ?attr/other
                // resolves against this same theme before it is handed out
                // (Material's color-attribute readers rely on the final
                // value, and on resourceId naming the referenced resource).
                value = resolveIndirection(value.data, 0);
                if (value == null) {
                    return false;
                }
            }
            arg1.type = value.type;
            arg1.data = value.data;
            arg1.string = value.string;
            arg1.resourceId = value.sourceId;
            return true;
        }

        private ResValue resolve(int attrId) {
            AppResourceHost host = mResources == null
                    ? AppResources.host() : mResources.appHost();
            return Resources.lookupAttribute(host, attrId, styleIds(),
                    isNightMode(mResources));
        }

        /** Follows {@code ?attr} chains, bounded against a malformed theme. */
        private ResValue resolveIndirection(int attrId, int depth) {
            if (depth > 20) {
                return null;
            }
            ResValue value = resolve(attrId);
            if (value != null && value.type == TypedValue.TYPE_ATTRIBUTE) {
                return resolveIndirection(value.data, depth + 1);
            }
            return value;
        }

        private int[] styleIds() {
            int[] ids = new int[mStyles.size()];
            for (int i = 0; i < ids.length; i++) {
                ids[i] = mStyles.get(i);
            }
            return ids;
        }

        void addStyles(List<Integer> extra) {
            mStyles.addAll(extra);
        }

        List<Integer> styles() {
            return mStyles;
        }

        public void setTo(Resources.Theme arg0) {
            mStyles.clear();
            mStyles.addAll(arg0.mStyles);
        }

        public String toString() {
            return "Theme{styles=" + mStyles + "}";
        }

        // ---- styled-attribute reading -----------------------------------

        /** Non-themed {@code Resources.obtainAttributes}: XML attributes only. */
        static TypedArray readAttributes(Resources resources, Resources.Theme theme,
                AttributeSet set, int[] attrs) {
            return readAttributes(resources, theme, set, attrs, 0, 0);
        }

        /**
         * AOSP {@code Theme.obtainStyledAttributes}: resolve each requested
         * attribute from the element's own attributes first, then through the
         * low-to-high style order (theme, {@code defStyleRes},
         * {@code defStyleAttr}, element {@code style}), then follow
         * {@code ?attr} indirection.
         */
        static TypedArray readAttributes(Resources resources, Resources.Theme theme,
                AttributeSet set, int[] attrs, int defStyleAttr, int defStyleRes) {
            AppResourceHost host = resources == null
                    ? AppResources.host() : resources.appHost();
            boolean night = isNightMode(resources);
            List<Integer> styles = new ArrayList<>();
            if (theme != null) {
                styles.addAll(theme.styles());
            }
            if (defStyleRes != 0) {
                styles.add(defStyleRes);
            }
            if (defStyleAttr != 0) {
                ResValue defStyle = theme == null
                        ? lookupAttribute(host, defStyleAttr, new int[0], night)
                        : theme.resolveIndirection(defStyleAttr, 0);
                if (defStyle != null && defStyle.type == TypedValue.TYPE_REFERENCE) {
                    styles.add(defStyle.data);
                }
            }
            if (set instanceof XmlResourceParserImpl parser) {
                ResValue elementStyle = parser.styleValue();
                // style="?attr/foo" names an indirection, not the style id
                // itself. AssetManager resolves it against the current theme
                // before applying the element-style precedence tier.
                if (elementStyle != null
                        && elementStyle.type == TypedValue.TYPE_ATTRIBUTE
                        && theme != null) {
                    elementStyle = theme.resolveIndirection(elementStyle.data, 0);
                }
                if (elementStyle != null
                        && elementStyle.type == TypedValue.TYPE_REFERENCE) {
                    styles.add(elementStyle.data);
                }
            }
            int[] styleIds = new int[styles.size()];
            for (int i = 0; i < styleIds.length; i++) {
                styleIds[i] = styles.get(i);
            }
            ResValue[] values = new ResValue[attrs.length];
            for (int i = 0; i < attrs.length; i++) {
                values[i] = resolveAttribute(host, set, attrs[i], styleIds, night);
            }
            return new TypedArray(resources, theme, attrs, values);
        }

        private static ResValue resolveAttribute(AppResourceHost host,
                AttributeSet set, int attrId, int[] styleIds, boolean night) {
            if (attrId == 0) {
                return null;
            }
            ResValue value = null;
            if (set instanceof XmlResourceParserImpl) {
                value = ((XmlResourceParserImpl) set).valueForAttribute(attrId);
            }
            if (value == null) {
                value = lookupAttribute(host, attrId, styleIds, night);
            }
            // AOSP's AssetManager resolves ?attr values written in the
            // element's own attribute set against the theme before they
            // reach the TypedArray (a color selector's
            // android:color="?attr/..." is the common case); follow the
            // same indirection for set-derived and style-derived values.
            int depth = 0;
            while (value != null && value.type == TypedValue.TYPE_ATTRIBUTE
                    && depth++ < 20) {
                value = lookupAttribute(host, value.data, styleIds, night);
            }
            return value;
        }
        }

    /**
     * AOSP {@code Resources.NotFoundException}: the checked-at-call-site
     * runtime exception resource lookups throw when an id has no value.
     */
    public static class NotFoundException extends RuntimeException {

        public NotFoundException() {
            super();
        }

        public NotFoundException(String name) {
            super(name);
        }

        public NotFoundException(String name, Exception cause) {
            super(name, cause);
        }
    }
}
