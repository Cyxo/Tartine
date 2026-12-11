package android.graphics;

import android.os.LocaleList;
import java.lang.ref.Cleaner;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxBlendMode;
import tartine.gfx.GfxColorFilter;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxFontMetrics;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPaintStyle;
import tartine.gfx.GfxRect;
import tartine.gfx.GfxTypeface;

    public class Paint {

    public static final int ANTI_ALIAS_FLAG = 1;
    public static final int CURSOR_AFTER = 0;
    public static final int CURSOR_AT = 4;
    public static final int CURSOR_AT_OR_AFTER = 1;
    public static final int CURSOR_AT_OR_BEFORE = 3;
    public static final int CURSOR_BEFORE = 2;
    public static final int DEV_KERN_TEXT_FLAG = 256;
    public static final int DITHER_FLAG = 4;
    public static final int EMBEDDED_BITMAP_TEXT_FLAG = 1024;
    public static final int END_HYPHEN_EDIT_INSERT_ARMENIAN_HYPHEN = 3;
    public static final int END_HYPHEN_EDIT_INSERT_HYPHEN = 2;
    public static final int END_HYPHEN_EDIT_INSERT_MAQAF = 4;
    public static final int END_HYPHEN_EDIT_INSERT_UCAS_HYPHEN = 5;
    public static final int END_HYPHEN_EDIT_INSERT_ZWJ_AND_HYPHEN = 6;
    public static final int END_HYPHEN_EDIT_NO_EDIT = 0;
    public static final int END_HYPHEN_EDIT_REPLACE_WITH_HYPHEN = 1;
    public static final int FAKE_BOLD_TEXT_FLAG = 32;
    public static final int FILTER_BITMAP_FLAG = 2;
    public static final int HINTING_OFF = 0;
    public static final int HINTING_ON = 1;
    public static final int LINEAR_TEXT_FLAG = 64;
    public static final int START_HYPHEN_EDIT_INSERT_HYPHEN = 1;
    public static final int START_HYPHEN_EDIT_INSERT_ZWJ = 2;
    public static final int START_HYPHEN_EDIT_NO_EDIT = 0;
    public static final int STRIKE_THRU_TEXT_FLAG = 16;
    public static final int SUBPIXEL_TEXT_FLAG = 128;
    public static final int TEXT_RUN_FLAG_LEFT_EDGE = 8192;
    public static final int TEXT_RUN_FLAG_RIGHT_EDGE = 16384;
    public static final int UNDERLINE_TEXT_FLAG = 8;
    public static final int VERTICAL_TEXT_FLAG = 4096;

    /*
     * Skia-backed paint state. Deviation: AOSP Paint.java:707/1208-1211 keeps
     * a native paint plus a ColorLong (mColor = Color.pack(...)); here plain
     * host fields carry the same Java contracts, sRGB-only. ColorLong decode
     * and ColorSpace branches land when a wall needs them.
     */
    private int mColor = 0xFF000000; // black, per AOSP ctor (:707 mColor = Color.pack(Color.BLACK))
    private int mFlags = 0;
    private float mStrokeWidth = 0.0f;
    private Paint.Style mStyle = null; // null = FILL (native default)
    // Text size staging state (AOSP Paint.java:1942/1951: native paint
    // holds it; plain host field carries the same contract here).
    private float mTextSize = 0.0f;
    // Text state the interpreter used to mirror from the platform jar; the
    // translated path needs the same round-trip contract on the Java side.
    private float mTextScaleX = 1.0f;
    private float mTextSkewX = 0.0f;
    private Align mTextAlign = Align.LEFT;
    // AOSP Paint.mLocales: null means the system default locale.
    private LocaleList mTextLocales;
    private float mLetterSpacing = 0.0f;
    private float mWordSpacing = 0.0f;
    private int mHinting = HINTING_OFF;
    private boolean mElegantTextHeight;
    private Typeface mTypeface;
    private Shader mShader;
    // AOSP defaults: butt caps and miter joins.
    private Cap mStrokeCap = Cap.BUTT;
    private Join mStrokeJoin = Join.MITER;
    private float mStrokeMiter = 4.0f;
    // Blend mode and Xfermode are two views of the same compositing state in
    // AOSP (both write the native paint's SkBlendMode); the last setter wins
    // here too, and mBlendMode is the canonical value.
    private BlendMode mBlendMode = BlendMode.SRC_OVER;
    private Xfermode mXfermode;
    private ColorFilter mColorFilter;
    private String mFontFeatureSettings;
    // AOSP Paint.java keeps a ColorLong shadow color; here the packed long
    // plus the geometry. Drawing shadows stays a renderer boundary (the
    // seam has no shadow command yet), so the state round-trips but does
    // not paint.
    private float mShadowLayerRadius;
    private float mShadowLayerDx;
    private float mShadowLayerDy;
    private long mShadowLayerColor = Color.pack(0);
    // AOSP Paint.java:356-357: HIDDEN_DEFAULT_PAINT_FLAGS (all set on new/reset).
    private static final int HOST_HIDDEN_DEFAULT_PAINT_FLAGS =
            DEV_KERN_TEXT_FLAG | EMBEDDED_BITMAP_TEXT_FLAG | FILTER_BITMAP_FLAG;

    /*
     * Renderer font cache. AOSP keeps a native Font (SkFont) per paint; here
     * the seam font is built lazily for the current typeface + text size and
     * kept until either changes, so a draw/measure loop allocates one native
     * font instead of one per call. The cleaner releases the last font when
     * this Paint becomes unreachable (the native-resource bookkeeping AOSP
     * gets from NativeAllocationRegistry).
     */
    private static final Cleaner TARTINE_CLEANER = Cleaner.create();

    private GfxFont tartineFont;
    private Cleaner.Cleanable tartineFontCleanable;
    private float tartineFontSize;
    private GfxTypeface tartineFontTypeface;
    private boolean tartineFontSubpixel;

    public Paint() {
        // AOSP Paint.java:680-682: Paint() == Paint(ANTI_ALIAS_FLAG)
        // ("On devices running Build.VERSION_CODES#S and above, ANTI_ALIAS_FLAG
        // is set by this constructor").
        this(ANTI_ALIAS_FLAG);
    }

    public Paint(Paint arg0) {
        // AOSP Paint.java:718-722 (copy constructor; :765 set →
        // setClassVariablesFrom :777-801). Deviation: copies the state we
        // carry (flags/color/style/width/text size).
        mFlags = arg0.getFlags();
        mColor = arg0.mColor;
        mStyle = arg0.mStyle;
        mStrokeWidth = arg0.mStrokeWidth;
        mTextSize = arg0.mTextSize;
        mBlendMode = arg0.mBlendMode;
        mXfermode = arg0.mXfermode;
        mColorFilter = arg0.mColorFilter;
        mShadowLayerRadius = arg0.mShadowLayerRadius;
        mShadowLayerDx = arg0.mShadowLayerDx;
        mShadowLayerDy = arg0.mShadowLayerDy;
        mShadowLayerColor = arg0.mShadowLayerColor;
        mTextLocales = arg0.mTextLocales;
        mTextAlign = arg0.mTextAlign;
    }

    public Paint(int arg0) {
        // AOSP Paint.java:697-709 (flags ctor): setFlags(flags | HIDDEN),
        // color = packed BLACK. Deviation: text-locale/hinting bits wait.
        setFlags(arg0 | HOST_HIDDEN_DEFAULT_PAINT_FLAGS);
        mColor = 0xFF000000;
    }

    public float ascent() {
        // AOSP Paint.java:2296 (nAscent native there; negative y-up value).
        // Read the seam metrics of the paint's cached font.
        return tartineGfxFont().getMetrics().ascent;
    }

    public int breakText(char[] arg0, int arg1, int arg2, float arg3, float[] arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->breakText([CIIF[F)I");
    }

    public int breakText(CharSequence arg0, int arg1, int arg2, boolean arg3, float arg4, float[] arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->breakText(Ljava/lang/CharSequence;IIZF[F)I");
    }

    public int breakText(String arg0, boolean arg1, float arg2, float[] arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->breakText(Ljava/lang/String;ZF[F)I");
    }

    public void clearShadowLayer() {
        // AOSP Paint.java:1846-1848: setShadowLayer(0, 0, 0, 0).
        setShadowLayer(0.0f, 0.0f, 0.0f, 0);
    }

    public float descent() {
        // AOSP Paint.java:2302 (nDescent native there; positive y-down value).
        // Read the seam metrics of the paint's cached font.
        return tartineGfxFont().getMetrics().descent;
    }

    public boolean equalsForTextMeasurement(Paint arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->equalsForTextMeasurement(Landroid/graphics/Paint;)Z");
    }

    public int getAlpha() {
        // AOSP Paint.java:1239-1241: alpha of the color, [0..255].
        return (mColor >>> 24) & 0xFF;
    }

    public BlendMode getBlendMode() {
        // AOSP Paint.java getBlendMode: read back the native composite mode.
        return mBlendMode;
    }

    public int getColor() {
        // AOSP Paint.java:1182-1184: sRGB ARGB view of the packed color.
        return mColor;
    }

    public ColorFilter getColorFilter() {
        return mColorFilter;
    }

    /** AOSP Paint.getColorLong: the current color packed as a color long. */
    public long getColorLong() {
        return Color.pack(getColor());
    }

    public int getEndHyphenEdit() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getEndHyphenEdit()I");
    }

    public boolean getFillPath(Path arg0, Path arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFillPath(Landroid/graphics/Path;Landroid/graphics/Path;)Z");
    }

    public int getFlags() {
        // AOSP Paint.java:880-882.
        return mFlags;
    }

    public String getFontFeatureSettings() {
        return mFontFeatureSettings;
    }

    public Paint.FontMetrics getFontMetrics() {
        Paint.FontMetrics fm = new Paint.FontMetrics();
        GfxFontMetrics m = tartineGfxFont().getMetrics();
        fm.top = m.top;
        fm.ascent = m.ascent;
        fm.descent = m.descent;
        fm.bottom = m.bottom;
        fm.leading = m.leading;
        return fm;
    }

    public float getFontMetrics(Paint.FontMetrics arg0) {
        // AOSP Paint.java:2227 getFontMetrics(FontMetrics): fill the holder
        // and return the font spacing (descent - ascent).
        if (arg0 == null) {
            return 0.0f;
        }
        GfxFontMetrics m = tartineGfxFont().getMetrics();
        arg0.top = m.top;
        arg0.ascent = m.ascent;
        arg0.descent = m.descent;
        arg0.bottom = m.bottom;
        arg0.leading = m.leading;
        return m.descent - m.ascent;
    }

    public void getFontMetricsForLocale(Paint.FontMetrics arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFontMetricsForLocale(Landroid/graphics/Paint$FontMetrics;)V");
    }

    /**
     * AOSP Paint.java getFontMetricsInt(): the native metrics rounded the way
     * {@code GraphicsJNI::set_metrics_int} does — top floor, ascent/descent
     * round, bottom ceil, leading round.
     */
    public Paint.FontMetricsInt getFontMetricsInt() {
        Paint.FontMetricsInt fm = new Paint.FontMetricsInt();
        getFontMetricsInt(fm);
        return fm;
    }

    /** AOSP Paint.java getFontMetricsInt(FontMetricsInt): fills {@code arg0}
     *  and returns {@code descent - ascent + leading}. */
    public int getFontMetricsInt(Paint.FontMetricsInt arg0) {
        if (arg0 == null) return 0;
        arg0.set(getFontMetrics());
        return arg0.descent - arg0.ascent + arg0.leading;
    }

    public void getFontMetricsInt(char[] arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, Paint.FontMetricsInt arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFontMetricsInt([CIIIIZLandroid/graphics/Paint$FontMetricsInt;)V");
    }

    public void getFontMetricsInt(CharSequence arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, Paint.FontMetricsInt arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFontMetricsInt(Ljava/lang/CharSequence;IIIIZLandroid/graphics/Paint$FontMetricsInt;)V");
    }

    public void getFontMetricsIntForLocale(Paint.FontMetricsInt arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFontMetricsIntForLocale(Landroid/graphics/Paint$FontMetricsInt;)V");
    }

    /**
     * AOSP Paint.java getFontSpacing: the native font's line spacing
     * (descent - ascent, positive y-down).
     */
    public float getFontSpacing() {
        GfxFontMetrics m = tartineGfxFont().getMetrics();
        return m.descent - m.ascent;
    }

    public String getFontVariationSettings() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getFontVariationSettings()Ljava/lang/String;");
    }

    public int getHinting() {
        return mHinting;
    }

    public float getLetterSpacing() {
        return mLetterSpacing;
    }

    public MaskFilter getMaskFilter() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getMaskFilter()Landroid/graphics/MaskFilter;");
    }

    public int getOffsetForAdvance(char[] arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, float arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getOffsetForAdvance([CIIIIZF)I");
    }

    public int getOffsetForAdvance(CharSequence arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, float arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getOffsetForAdvance(Ljava/lang/CharSequence;IIIIZF)I");
    }

    public PathEffect getPathEffect() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getPathEffect()Landroid/graphics/PathEffect;");
    }

    public float getRunAdvance(char[] arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, int arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getRunAdvance([CIIIIZI)F");
    }

    public float getRunAdvance(CharSequence arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, int arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getRunAdvance(Ljava/lang/CharSequence;IIIIZI)F");
    }

    public float getRunCharacterAdvance(char[] arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, int arg6, float[] arg7, int arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getRunCharacterAdvance([CIIIIZI[FI)F");
    }

    public float getRunCharacterAdvance(CharSequence arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, int arg6, float[] arg7, int arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getRunCharacterAdvance(Ljava/lang/CharSequence;IIIIZI[FI)F");
    }

    public Shader getShader() {
        return mShader;
    }

    public int getShadowLayerColor() {
        // AOSP Paint.java:1727-1729: the ARGB view of the stored color long.
        return Color.toArgb(mShadowLayerColor);
    }

    public long getShadowLayerColorLong() {
        return mShadowLayerColor;
    }

    public float getShadowLayerDx() {
        return mShadowLayerDx;
    }

    public float getShadowLayerDy() {
        return mShadowLayerDy;
    }

    public float getShadowLayerRadius() {
        return mShadowLayerRadius;
    }

    public int getStartHyphenEdit() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getStartHyphenEdit()I");
    }

    public float getStrikeThruPosition() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getStrikeThruPosition()F");
    }

    public float getStrikeThruThickness() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getStrikeThruThickness()F");
    }

    public Paint.Cap getStrokeCap() {
        return mStrokeCap;
    }

    public Paint.Join getStrokeJoin() {
        return mStrokeJoin;
    }

    public float getStrokeMiter() {
        return mStrokeMiter;
    }

    public float getStrokeWidth() {
        // AOSP Paint.java: getStrokeWidth returns the mStrokeWidth state.
        return mStrokeWidth;
    }

    public Paint.Style getStyle() {
        // AOSP Paint.java:1158-1160. null state = native default FILL.
        return mStyle == null ? Paint.Style.FILL : mStyle;
    }

    /** Host-only renderer snapshot of this paint (see Canvas.tartineCreate docs). */
    GfxPaint tartineGfx() {
        GfxPaintStyle style;
        switch (mStyle == null ? Paint.Style.FILL : mStyle) {
            case STROKE:
                style = GfxPaintStyle.STROKE;
                break;
            case FILL_AND_STROKE:
                style = GfxPaintStyle.FILL_AND_STROKE;
                break;
            default:
                style = GfxPaintStyle.FILL;
                break;
        }
        tartine.gfx.GfxStrokeCap cap;
        switch (mStrokeCap) {
            case ROUND:
                cap = tartine.gfx.GfxStrokeCap.ROUND;
                break;
            case SQUARE:
                cap = tartine.gfx.GfxStrokeCap.SQUARE;
                break;
            default:
                cap = tartine.gfx.GfxStrokeCap.BUTT;
                break;
        }
        tartine.gfx.GfxStrokeJoin join;
        switch (mStrokeJoin) {
            case ROUND:
                join = tartine.gfx.GfxStrokeJoin.ROUND;
                break;
            case BEVEL:
                join = tartine.gfx.GfxStrokeJoin.BEVEL;
                break;
            default:
                join = tartine.gfx.GfxStrokeJoin.MITER;
                break;
        }
        return new GfxPaint(mColor, (mFlags & ANTI_ALIAS_FLAG) != 0,
                style, mStrokeWidth, tartineColorFilter(),
                (mFlags & FILTER_BITMAP_FLAG) != 0,
                tartineBlendMode(mBlendMode), tartineShader(), cap, join);
    }

    /**
     * Maps a gradient shader onto the seam's immutable description. Other
     * shader kinds stay unrepresented (solid color), like the color-filter
     * fallback below.
     */
    private tartine.gfx.GfxShader tartineShader() {
        if (mShader instanceof LinearGradient) {
            LinearGradient gradient = (LinearGradient) mShader;
            return new tartine.gfx.GfxLinearGradient(gradient.x0(),
                    gradient.y0(), gradient.x1(), gradient.y1(),
                    gradient.colors(), gradient.positions(),
                    tartineTileMode(gradient.tileMode()));
        }
        if (mShader instanceof RadialGradient) {
            RadialGradient gradient = (RadialGradient) mShader;
            return new tartine.gfx.GfxRadialGradient(gradient.centerX(),
                    gradient.centerY(), gradient.radius(),
                    gradient.colors(), gradient.positions(),
                    tartineTileMode(gradient.tileMode()));
        }
        if (mShader instanceof SweepGradient) {
            SweepGradient gradient = (SweepGradient) mShader;
            return new tartine.gfx.GfxSweepGradient(gradient.centerX(),
                    gradient.centerY(), gradient.colors(),
                    gradient.positions());
        }
        return null;
    }

    /** Maps the framework tile rule onto the seam's tile enum. */
    private static tartine.gfx.GfxTileMode tartineTileMode(
            Shader.TileMode tileMode) {
        switch (tileMode) {
            case REPEAT:
                return tartine.gfx.GfxTileMode.REPEAT;
            case MIRROR:
                return tartine.gfx.GfxTileMode.MIRROR;
            case DECAL:
                return tartine.gfx.GfxTileMode.DECAL;
            default:
                return tartine.gfx.GfxTileMode.CLAMP;
        }
    }

    /**
     * Maps the paint's {@link ColorFilter} onto the seam's solid-color filter
     * model. Only {@link PorterDuffColorFilter} carries a color/blend pair the
     * seam can replay; other filter kinds (lighting, matrix, blend-mode) stay
     * unsupported and drop to no filter, which the renderer treats as "leave
     * source pixels unchanged" rather than painting them wrong.
     */
    private GfxColorFilter tartineColorFilter() {
        if (mColorFilter instanceof PorterDuffColorFilter) {
            PorterDuffColorFilter filter = (PorterDuffColorFilter) mColorFilter;
            return new GfxColorFilter(filter.tartineColor(),
                    tartineBlendMode(filter.tartineMode()));
        }
        if (mColorFilter instanceof BlendModeColorFilter) {
            BlendModeColorFilter filter = (BlendModeColorFilter) mColorFilter;
            return new GfxColorFilter(filter.getColor(),
                    tartineBlendMode(filter.getMode()));
        }
        return null;
    }

    /** Maps an API 29 {@link BlendMode} onto the seam's blend set. */
    private static GfxBlendMode tartineBlendMode(BlendMode mode) {
        if (mode == null) {
            return GfxBlendMode.SRC_IN;
        }
        switch (mode) {
            case CLEAR:
                return GfxBlendMode.CLEAR;
            case COLOR:
                return GfxBlendMode.COLOR;
            case COLOR_BURN:
                return GfxBlendMode.COLOR_BURN;
            case COLOR_DODGE:
                return GfxBlendMode.COLOR_DODGE;
            case DARKEN:
                return GfxBlendMode.DARKEN;
            case DIFFERENCE:
                return GfxBlendMode.DIFFERENCE;
            case DST:
                return GfxBlendMode.DST;
            case DST_ATOP:
                return GfxBlendMode.DST_ATOP;
            case DST_IN:
                return GfxBlendMode.DST_IN;
            case DST_OUT:
                return GfxBlendMode.DST_OUT;
            case DST_OVER:
                return GfxBlendMode.DST_OVER;
            case EXCLUSION:
                return GfxBlendMode.EXCLUSION;
            case HARD_LIGHT:
                return GfxBlendMode.HARD_LIGHT;
            case HUE:
                return GfxBlendMode.HUE;
            case LIGHTEN:
                return GfxBlendMode.LIGHTEN;
            case LUMINOSITY:
                return GfxBlendMode.LUMINOSITY;
            case MODULATE:
                return GfxBlendMode.MODULATE;
            case MULTIPLY:
                return GfxBlendMode.MULTIPLY;
            case OVERLAY:
                return GfxBlendMode.OVERLAY;
            case PLUS:
                return GfxBlendMode.PLUS;
            case SATURATION:
                return GfxBlendMode.SATURATION;
            case SCREEN:
                return GfxBlendMode.SCREEN;
            case SOFT_LIGHT:
                return GfxBlendMode.SOFT_LIGHT;
            case SRC:
                return GfxBlendMode.SRC;
            case SRC_ATOP:
                return GfxBlendMode.SRC_ATOP;
            case SRC_IN:
                return GfxBlendMode.SRC_IN;
            case SRC_OUT:
                return GfxBlendMode.SRC_OUT;
            case SRC_OVER:
                return GfxBlendMode.SRC_OVER;
            case XOR:
                return GfxBlendMode.XOR;
            default:
                return GfxBlendMode.SRC_IN;
        }
    }

    private static GfxBlendMode tartineBlendMode(PorterDuff.Mode mode) {
        if (mode == null) {
            return GfxBlendMode.SRC_IN;
        }
        switch (mode) {
            case ADD:
                return GfxBlendMode.ADD;
            case CLEAR:
                return GfxBlendMode.CLEAR;
            case DARKEN:
                return GfxBlendMode.DARKEN;
            case DST:
                return GfxBlendMode.DST;
            case DST_ATOP:
                return GfxBlendMode.DST_ATOP;
            case DST_IN:
                return GfxBlendMode.DST_IN;
            case DST_OUT:
                return GfxBlendMode.DST_OUT;
            case DST_OVER:
                return GfxBlendMode.DST_OVER;
            case LIGHTEN:
                return GfxBlendMode.LIGHTEN;
            case MULTIPLY:
                return GfxBlendMode.MULTIPLY;
            case OVERLAY:
                return GfxBlendMode.OVERLAY;
            case SCREEN:
                return GfxBlendMode.SCREEN;
            case SRC:
                return GfxBlendMode.SRC;
            case SRC_ATOP:
                return GfxBlendMode.SRC_ATOP;
            case SRC_OUT:
                return GfxBlendMode.SRC_OUT;
            case SRC_OVER:
                return GfxBlendMode.SRC_OVER;
            case XOR:
                return GfxBlendMode.XOR;
            default:
                return GfxBlendMode.SRC_IN;
        }
    }

    /**
     * Host-only renderer font for text draws (staging): the default host
     * typeface at the paint's text size. The Typeface state model
     * (paint.mTypeface) is still a placeholder until a Typeface module port
     * lands; until then every text draw uses a desktop system face (the
     * configured/built-in families first, then the backend's bundled Roboto
     * fallback, mirroring the Android default).
     *
     * <p>The backend resolves the face against the host font manager
     * explicitly: Skia's default-family conventions can answer a face with no
     * glyph coverage, which renders zero-extent output.
     */
    private static final String[] TARTINE_DEFAULT_FAMILIES = {
            "Roboto", "Segoe UI", "Noto Sans", "DejaVu Sans", "Liberation Sans",
            "Helvetica Neue"
    };

    /** Preferred families from host config ({@code font.families}, README
     * Configuration); null falls back to the built-in list. Set once at
     * startup by {@code tartine.config.HostConfig}; cosmetic-only surface,
     * not guest framework behavior. */
    private static volatile String[] tartinePreferredFamilies;

    /** Host config seam: preferred desktop font families, tried in order
     * when a Paint has no explicit typeface; {@code null} restores the
     * built-in list and re-resolves the cached typeface. */
    public static void tartineSetPreferredFamilies(String[] families) {
        tartinePreferredFamilies =
                families == null || families.length == 0 ? null : families;
        tartineDefaultTypeface = null;
    }

    /** Current preferred list (host config introspection/tests). */
    public static String[] tartinePreferredFamilies() {
        return tartinePreferredFamilies != null
                ? tartinePreferredFamilies : TARTINE_DEFAULT_FAMILIES;
    }

    private static GfxTypeface tartineDefaultTypeface;

    private static GfxTypeface tartineDefaultTypeface() {
        GfxTypeface found = tartineDefaultTypeface;
        if (found == null) {
            found = GfxBackend.get().defaultTypeface(tartinePreferredFamilies());
            if (found == null) {
                // Defensive: the Skija backend falls back to its bundled
                // Roboto, but a backend that cannot resolve any face still
                // surfaces as the named gap instead of silent zero-extent
                // output.
                throw new UnsupportedOperationException(
                        "Tartine: not implemented: host typeface lookup"
                                + " (none of "
                                + Arrays.toString(tartinePreferredFamilies())
                                + " present)");
            }
            tartineDefaultTypeface = found;
        }
        return found;
    }

    /**
     * Host-only renderer font for text draws (staging): the default host
     * typeface at the paint's text size. The Typeface state model
     * (paint.mTypeface) is still a placeholder until a Typeface module port
     * lands; until then every text draw uses a desktop system face (Roboto
     * first, mirroring the Android default).
     *
     * <p>The backend resolves the face against the host font manager
     * explicitly: Skia's default-family conventions can answer a face with no
     * glyph coverage, which renders zero-extent output.
     *
     * <p>The returned font is owned by this Paint and must not be closed by
     * callers: it is cached and reused until the text size or the resolved
     * typeface changes, then the previous font is closed. The cache is
     * released when the Paint is garbage collected.
     */
    GfxFont tartineGfxFont() {
        float size = mTextSize > 0.0f ? mTextSize : 14.0f;
        GfxTypeface typeface = tartineDefaultTypeface();
        boolean subpixel = (mFlags & SUBPIXEL_TEXT_FLAG) != 0;
        if (tartineFont == null || tartineFontSize != size
                || tartineFontTypeface != typeface
                || tartineFontSubpixel != subpixel) {
            tartineReleaseFont();
            GfxFont font = GfxBackend.get().newFont(typeface, size, subpixel);
            tartineFont = font;
            tartineFontSize = size;
            tartineFontTypeface = typeface;
            tartineFontSubpixel = subpixel;
            tartineFontCleanable = TARTINE_CLEANER.register(this, font::close);
        }
        return tartineFont;
    }

    /** Closes and forgets the cached renderer font, if one exists. */
    private void tartineReleaseFont() {
        if (tartineFontCleanable != null) {
            tartineFontCleanable.clean();
            tartineFontCleanable = null;
        }
        tartineFont = null;
    }

    /** AOSP Paint.getTextAlign: default LEFT until changed. */
    public Paint.Align getTextAlign() {
        return mTextAlign;
    }

    public void getTextBounds(char[] arg0, int arg1, int arg2, Rect arg3) {
        if (arg0 == null) {
            if (arg3 != null) arg3.set(0, 0, 0, 0);
            return;
        }
        getTextBounds(new String(arg0, arg1, arg2), 0, arg2, arg3);
    }

    public void getTextBounds(CharSequence text, int start, int end, Rect bounds) {
        getTextBounds(text == null ? null : text.toString(), start, end, bounds);
    }

    public void getTextBounds(String text, int start, int end, Rect bounds) {
        if (bounds == null) return;
        bounds.set(0,0,0,0);
        if (text == null || start >= end) return;
        // AOSP's native getStringBounds shapes the whole string; '\n' and
        // '\r' have zero advance, so a device reports getTextBounds("a\nb")
        // exactly as getTextBounds("ab") (one line, no extra glyph). Skia
        // would count a missing-glyph advance for those controls, so fold
        // them out before measuring. This is the same observable result as
        // AOSP, not a widest-line split.
        String body = tartineFoldLineBreaks(text.substring(start, end));
        if (body.isEmpty()) return;
        // AOSP Paint.cpp doTextBounds: r.roundOut(&ir) — floor the left/top
        // edge, ceil the right/bottom edge of the ink rectangle.
        GfxRect r = tartineGfxFont().measureText(body);
        bounds.set((int) Math.floor(r.left), (int) Math.floor(r.top),
                (int) Math.ceil(r.right), (int) Math.ceil(r.bottom));
    }

    /** AOSP Paint.getTextLocale: the first locale, default when unset. */
    public Locale getTextLocale() {
        return mTextLocales == null ? Locale.getDefault() : mTextLocales.get(0);
    }

    /** AOSP Paint.getTextLocales: the locale list, default when unset. */
    public LocaleList getTextLocales() {
        return mTextLocales == null ? LocaleList.getDefault() : mTextLocales;
    }

    public void getTextPath(char[] arg0, int arg1, int arg2, float arg3, float arg4, Path arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getTextPath([CIIFFLandroid/graphics/Path;)V");
    }

    public void getTextPath(String arg0, int arg1, int arg2, float arg3, float arg4, Path arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getTextPath(Ljava/lang/String;IIFFLandroid/graphics/Path;)V");
    }

    public float getTextRunAdvances(char[] arg0, int arg1, int arg2, int arg3, int arg4, boolean arg5, float[] arg6, int arg7) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getTextRunAdvances([CIIIIZ[FI)F");
    }

    public int getTextRunCursor(char[] arg0, int arg1, int arg2, boolean arg3, int arg4, int arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getTextRunCursor([CIIZII)I");
    }

    public int getTextRunCursor(CharSequence arg0, int arg1, int arg2, boolean arg3, int arg4, int arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getTextRunCursor(Ljava/lang/CharSequence;IIZII)I");
    }

    public float getTextScaleX() {
        return mTextScaleX;
    }

    public float getTextSize() {
        // AOSP Paint.java:1942 (nGetTextSize native there; plain field here).
        return mTextSize;
    }

    public float getTextSkewX() {
        return mTextSkewX;
    }

    public int getTextWidths(char[] arg0, int arg1, int arg2, float[] arg3) {
        if (arg0 == null) {
            return 0;
        }
        return getTextWidths(new String(arg0, arg1, arg2), arg3);
    }

    /**
     * AOSP {@code Paint.getTextWidths(CharSequence, int, int, float[])}:
     * per-character advance widths, returning the number of slots filled.
     *
     * <p>Staging reduction: Skia hands back the shaped advances in one pass;
     * the shell has no per-glyph API, so each code point is measured on its
     * own. A surrogate pair's whole advance lands in its first slot with zero
     * in the trailing slot (a device's split), and inter-character kerning is
     * not folded in.
     */
    public int getTextWidths(CharSequence text, int start, int end,
            float[] widths) {
        if (text == null) {
            return 0;
        }
        int scanned = 0;
        for (int i = start; i < end;) {
            int codePoint = Character.codePointAt(text, i);
            int charCount = Math.min(Character.charCount(codePoint), end - i);
            widths[scanned++] = tartineMeasureWholeText(
                    text.subSequence(i, i + charCount).toString());
            for (int j = 1; j < charCount; j++) {
                widths[scanned++] = 0.0f;
            }
            i += charCount;
        }
        return scanned;
    }

    public int getTextWidths(String arg0, float[] arg1) {
        if (arg0 == null) {
            return 0;
        }
        return getTextWidths(arg0, 0, arg0.length(), arg1);
    }

    public int getTextWidths(String arg0, int arg1, int arg2, float[] arg3) {
        if (arg0 == null) {
            return 0;
        }
        return getTextWidths((CharSequence) arg0, arg1, arg2, arg3);
    }

    public Typeface getTypeface() {
        return mTypeface;
    }

    public float getUnderlinePosition() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getUnderlinePosition()F");
    }

    public float getUnderlineThickness() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->getUnderlineThickness()F");
    }

    public float getWordSpacing() {
        return mWordSpacing;
    }

    public Xfermode getXfermode() {
        return mXfermode;
    }

    public boolean hasGlyph(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->hasGlyph(Ljava/lang/String;)Z");
    }

    public final boolean isAntiAlias() {
        // AOSP Paint.isAntiAlias: flag-bit read.
        return (mFlags & ANTI_ALIAS_FLAG) != 0;
    }

    public final boolean isDither() {
        return (mFlags & DITHER_FLAG) != 0;
    }

    public boolean isElegantTextHeight() {
        return mElegantTextHeight;
    }

    public final boolean isFakeBoldText() {
        return (mFlags & FAKE_BOLD_TEXT_FLAG) != 0;
    }

    public final boolean isFilterBitmap() {
        return (mFlags & FILTER_BITMAP_FLAG) != 0;
    }

    public final boolean isLinearText() {
        return (mFlags & LINEAR_TEXT_FLAG) != 0;
    }

    public final boolean isStrikeThruText() {
        return (mFlags & STRIKE_THRU_TEXT_FLAG) != 0;
    }

    public final boolean isSubpixelText() {
        // AOSP Paint.java:985-987.
        return (mFlags & SUBPIXEL_TEXT_FLAG) != 0;
    }

    public final boolean isUnderlineText() {
        return (mFlags & UNDERLINE_TEXT_FLAG) != 0;
    }

    /**
     * AOSP's native measureText shapes the whole string and gives newline
     * characters zero advance, so a device reports measureText("a\nb") ==
     * measureText("ab") and measureText("ab\nW") == measureText("ab") +
     * measureText("W"). (Layout.getDesiredWidth is the API that splits on
     * '\n' and takes the widest paragraph; Paint does not.) Skia would add a
     * missing-glyph advance for the controls, so fold them out first. That
     * gives the same width as AOSP and also folds CRLF as one break.
     */
    static String tartineFoldLineBreaks(String text) {
        StringBuilder folded = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\r') {
                if (folded == null) {
                    folded = new StringBuilder(text.length());
                    folded.append(text, 0, i);
                }
            } else if (folded != null) {
                folded.append(c);
            }
        }
        return folded == null ? text : folded.toString();
    }

    private float tartineMeasureWholeText(String text) {
        if (text == null || text.isEmpty()) return 0.0f;
        return tartineGfxFont().measureTextWidth(tartineFoldLineBreaks(text));
    }

    public float measureText(char[] text, int start, int count) {
        if (text == null || count <= 0) return 0.0f;
        return tartineMeasureWholeText(new String(text, start, count));
    }

    public float measureText(CharSequence text, int start, int end) {
        if (text == null || start >= end) return 0.0f;
        return tartineMeasureWholeText(
                text.subSequence(start, end).toString());
    }

    public float measureText(String text) {
        return tartineMeasureWholeText(text);
    }

    public float measureText(String text, int start, int end) {
        if (text == null || start >= end) return 0.0f;
        return tartineMeasureWholeText(text.substring(start, end));
    }

    public void reset() {
        // AOSP Paint.java:725-739: flags back to HIDDEN|ANTI_ALIAS, color
        // black, filters cleared. Deviation: text-locale/hinting untouched;
        // we only carry color/flags/style/width.
        setFlags(HOST_HIDDEN_DEFAULT_PAINT_FLAGS | ANTI_ALIAS_FLAG);
        mColor = 0xFF000000;
        mStyle = null;
        mStrokeWidth = 0.0f;
        mBlendMode = BlendMode.SRC_OVER;
        mXfermode = null;
        mColorFilter = null;
    }

    public void set(Paint arg0) {
        // AOSP Paint.java:765-771 set(Paint src): skip self-copy, then
        // setClassVariablesFrom (:777-801; same state the copy ctor above
        // carries, including text size staging state).
        if (arg0 != this) {
            mFlags = arg0.getFlags();
            mColor = arg0.mColor;
            mStyle = arg0.mStyle;
            mStrokeWidth = arg0.mStrokeWidth;
            mTextSize = arg0.mTextSize;
            mBlendMode = arg0.mBlendMode;
            mXfermode = arg0.mXfermode;
            mColorFilter = arg0.mColorFilter;
            mTextLocales = arg0.mTextLocales;
            mTextAlign = arg0.mTextAlign;
        }
    }

    public void setARGB(int arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setARGB(IIII)V");
    }

    public void setAlpha(int arg0) {
        // AOSP Paint.java:1250-1259: set the alpha channel, keep r,g,b.
        int rgb = mColor & 0x00FFFFFF;
        mColor = rgb | ((arg0 & 0xFF) << 24);
    }

    public void setAntiAlias(boolean arg0) {
        // AOSP Paint.java:929-946: helper setting or clearing the flag bit.
        setTextFlag(ANTI_ALIAS_FLAG, arg0);
    }

    /** AOSP Paint.setFlag: set or clear one flag bit (stacked here). */
    private void setTextFlag(int flag, boolean value) {
        setFlags(value ? getFlags() | flag : getFlags() & ~flag);
    }

    public void setBlendMode(BlendMode arg0) {
        // AOSP Paint.setBlendMode accepts null to clear the previous mode,
        // restoring the default compositing behavior. PaintCompat relies on
        // this for BlendModeCompat values without an API 29 equivalent.
        mBlendMode = arg0 == null ? BlendMode.SRC_OVER : arg0;
        mXfermode = null;
    }

    public void setColor(int arg0) {
        // AOSP Paint.java:1208-1211.
        mColor = arg0;
    }

    /** AOSP Paint.setColor(long): convert the color long to sRGB ARGB. */
    public void setColor(long arg0) {
        setColor(Color.toArgb(arg0));
    }

    public ColorFilter setColorFilter(ColorFilter arg0) {
        // AOSP Paint.java:1421-1423: swap the filter and answer the old one.
        ColorFilter previous = mColorFilter;
        mColorFilter = arg0;
        return previous;
    }

    public void setDither(boolean arg0) {
        // AOSP Paint.setDither: DITHER_FLAG bit.
        setTextFlag(DITHER_FLAG, arg0);
    }

    public void setElegantTextHeight(boolean arg0) {
        mElegantTextHeight = arg0;
    }

    public void setEndHyphenEdit(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setEndHyphenEdit(I)V");
    }

    public void setFakeBoldText(boolean arg0) {
        // AOSP Paint.setFakeBoldText: FAKE_BOLD_TEXT_FLAG bit.
        setTextFlag(FAKE_BOLD_TEXT_FLAG, arg0);
    }

    public void setFilterBitmap(boolean arg0) {
        setTextFlag(FILTER_BITMAP_FLAG, arg0);
    }

    public void setFlags(int arg0) {
        // AOSP Paint.java:889-891.
        mFlags = arg0;
    }

    public void setFontFeatureSettings(String arg0) {
        mFontFeatureSettings = arg0;
    }

    public boolean setFontVariationSettings(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setFontVariationSettings(Ljava/lang/String;)Z");
    }

     public void setHinting(int arg0) {
        mHinting = arg0;
     }

    public void setLetterSpacing(float arg0) {
        mLetterSpacing = arg0;
    }

    public void setLinearText(boolean arg0) {
        setTextFlag(LINEAR_TEXT_FLAG, arg0);
    }

    public MaskFilter setMaskFilter(MaskFilter arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setMaskFilter(Landroid/graphics/MaskFilter;)Landroid/graphics/MaskFilter;");
    }

    public PathEffect setPathEffect(PathEffect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setPathEffect(Landroid/graphics/PathEffect;)Landroid/graphics/PathEffect;");
    }

    public Shader setShader(Shader arg0) {
        Shader previous = mShader;
        mShader = arg0;
        return previous;
    }

    public void setShadowLayer(float arg0, float arg1, float arg2, int arg3) {
        // AOSP Paint.java:1585-1587: pack the ARGB word into a color long.
        setShadowLayer(arg0, arg1, arg2, Color.pack(arg3));
    }

    public void setShadowLayer(float arg0, float arg1, float arg2, long arg3) {
        mShadowLayerRadius = arg0;
        mShadowLayerDx = arg1;
        mShadowLayerDy = arg2;
        mShadowLayerColor = arg3;
    }

    public void setStartHyphenEdit(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Paint;->setStartHyphenEdit(I)V");
    }

    public void setStrikeThruText(boolean arg0) {
        setTextFlag(STRIKE_THRU_TEXT_FLAG, arg0);
    }

    public void setStrokeCap(Paint.Cap arg0) {
        mStrokeCap = arg0;
    }

    public void setStrokeJoin(Paint.Join arg0) {
        mStrokeJoin = arg0;
    }

    public void setStrokeMiter(float arg0) {
        mStrokeMiter = arg0;
    }

    public void setStrokeWidth(float arg0) {
        // AOSP Paint.java:1294-1296 (mStrokeWidth state, "> 0" = strokeWidth).
        mStrokeWidth = arg0;
    }

    public void setStyle(Paint.Style arg0) {
        // AOSP Paint.java:1169-1171.
        mStyle = arg0;
    }

    public void setSubpixelText(boolean arg0) {
        // AOSP Paint.java:995-997 / Paint.cpp setSubpixelText: set or clear
        // the SUBPIXEL_TEXT_FLAG bit (it also drives the cached font).
        if (arg0) {
            setFlags(getFlags() | SUBPIXEL_TEXT_FLAG);
        } else {
            setFlags(getFlags() & ~SUBPIXEL_TEXT_FLAG);
        }
    }

    /** AOSP Paint.setTextAlign: the alignment used by drawText. */
    public void setTextAlign(Paint.Align align) {
        if (align == null) {
            throw new NullPointerException("align must not be null");
        }
        mTextAlign = align;
    }

    /** AOSP Paint.setTextLocale: replace the locale list with one locale. */
    public void setTextLocale(Locale locale) {
        if (locale == null) {
            throw new IllegalArgumentException("locale cannot be null");
        }
        mTextLocales = new LocaleList(locale);
    }

    /** AOSP Paint.setTextLocales: requires a non-empty locale list. */
    public void setTextLocales(LocaleList locales) {
        if (locales == null || locales.isEmpty()) {
            throw new IllegalArgumentException("locales cannot be null or empty");
        }
        mTextLocales = locales;
    }

    public void setTextScaleX(float arg0) {
        mTextScaleX = arg0;
    }

    public void setTextSize(float arg0) {
        // AOSP Paint.java:1951 (nSetTextSize native there; plain field).
        mTextSize = arg0;
    }

    public void setTextSkewX(float arg0) {
        mTextSkewX = arg0;
    }

    public Typeface setTypeface(Typeface arg0) {
        Typeface previous = mTypeface;
        mTypeface = arg0;
        return previous;
     }

    public void setUnderlineText(boolean arg0) {
        setTextFlag(UNDERLINE_TEXT_FLAG, arg0);
    }

    public void setWordSpacing(float arg0) {
        mWordSpacing = arg0;
    }

    public Xfermode setXfermode(Xfermode arg0) {
        // AOSP Paint.java:1390-1392: swap the transfer mode, answer the old.
        // Xfermode and BlendMode are two views of one native blend state, so
        // a PorterDuff transfer mode also updates the blend-mode view.
        Xfermode previous = mXfermode;
        mXfermode = arg0;
        if (arg0 == null) {
            mBlendMode = BlendMode.SRC_OVER;
        } else if (arg0 instanceof PorterDuffXfermode) {
            mBlendMode = blendModeOf(
                    ((PorterDuffXfermode) arg0).tartineMode());
        }
        return previous;
    }

    /** Maps a legacy {@link PorterDuff.Mode} onto the API 29 blend modes. */
    private static BlendMode blendModeOf(PorterDuff.Mode mode) {
        if (mode == null) {
            return BlendMode.SRC_OVER;
        }
        switch (mode) {
            case ADD:
                return BlendMode.PLUS;
            case CLEAR:
                return BlendMode.CLEAR;
            case DARKEN:
                return BlendMode.DARKEN;
            case DST:
                return BlendMode.DST;
            case DST_ATOP:
                return BlendMode.DST_ATOP;
            case DST_IN:
                return BlendMode.DST_IN;
            case DST_OUT:
                return BlendMode.DST_OUT;
            case DST_OVER:
                return BlendMode.DST_OVER;
            case LIGHTEN:
                return BlendMode.LIGHTEN;
            case MULTIPLY:
                return BlendMode.MULTIPLY;
            case OVERLAY:
                return BlendMode.OVERLAY;
            case SCREEN:
                return BlendMode.SCREEN;
            case SRC:
                return BlendMode.SRC;
            case SRC_ATOP:
                return BlendMode.SRC_ATOP;
            case SRC_IN:
                return BlendMode.SRC_IN;
            case SRC_OUT:
                return BlendMode.SRC_OUT;
            case SRC_OVER:
                return BlendMode.SRC_OVER;
            case XOR:
                return BlendMode.XOR;
            default:
                return BlendMode.SRC_OVER;
        }
    }
        public static enum Align {
            CENTER, LEFT, RIGHT;
        }
        public static enum Cap {
            BUTT, ROUND, SQUARE;
        }
        public static class FontMetrics {

        public float ascent;
        public float bottom;
        public float descent;
        public float leading;
        public float top;

        public FontMetrics() {
        }

        public boolean equals(Object arg0) {
            // AOSP Paint.java:2320-2372 FontMetrics.equals: identity, then
            // every metric field.
            if (this == arg0) return true;
            if (!(arg0 instanceof Paint.FontMetrics)) return false;
            Paint.FontMetrics that =
                    (Paint.FontMetrics) arg0;
            return that.top == top && that.ascent == ascent
                    && that.descent == descent && that.bottom == bottom
                    && that.leading == leading;
        }

        public int hashCode() {
            // AOSP Paint.java FontMetrics.hashCode: Objects.hash over the
            // five metric fields.
            return Objects.hash(top, ascent, descent, bottom, leading);
        }

        public String toString() {
            // AOSP Paint.java FontMetrics.toString.
            return "FontMetrics{"
                    + "top=" + top
                    + ", ascent=" + ascent
                    + ", descent=" + descent
                    + ", bottom=" + bottom
                    + ", leading=" + leading
                    + '}';
        }
        }
        public static class FontMetricsInt {

        public int ascent;
        public int bottom;
        public int descent;
        public int leading;
        public int top;

        public FontMetricsInt() {
            // AOSP Paint.java:2540-2585 FontMetricsInt: implicit public
            // no-arg constructor; fields default to 0.
        }

        public boolean equals(Object arg0) {
            // AOSP Paint.java FontMetricsInt.equals.
            if (this == arg0) return true;
            if (!(arg0 instanceof Paint.FontMetricsInt)) {
                return false;
            }
            Paint.FontMetricsInt that =
                    (Paint.FontMetricsInt) arg0;
            return top == that.top && ascent == that.ascent
                    && descent == that.descent && bottom == that.bottom
                    && leading == that.leading;
        }

        public int hashCode() {
            // AOSP Paint.java FontMetricsInt.hashCode.
            return Objects.hash(top, ascent, descent, bottom, leading);
        }

        public void set(Paint.FontMetrics arg0) {
            // AOSP Paint.java FontMetricsInt.set(FontMetrics): floor/round/
            // ceil conversion matching GraphicsJNI::set_metrics_int.
            top = (int) Math.floor(arg0.top);
            ascent = Math.round(arg0.ascent);
            descent = Math.round(arg0.descent);
            bottom = (int) Math.ceil(arg0.bottom);
            leading = Math.round(arg0.leading);
        }

        public void set(Paint.FontMetricsInt arg0) {
            // AOSP Paint.java FontMetricsInt.set(FontMetricsInt): field copy.
            top = arg0.top;
            ascent = arg0.ascent;
            descent = arg0.descent;
            bottom = arg0.bottom;
            leading = arg0.leading;
        }

        public String toString() {
            // AOSP Paint.java FontMetricsInt.toString.
            return "FontMetricsInt: top=" + top + " ascent=" + ascent
                    + " descent=" + descent + " bottom=" + bottom
                    + " leading=" + leading;
        }
        }
        public static enum Join {
            BEVEL, MITER, ROUND;
        }
        public static enum Style {
            // AOSP Paint.java: FILL, STROKE, FILL_AND_STROKE (ordinal order
            // is part of the contract: STROKE is 1).
            FILL, STROKE, FILL_AND_STROKE;
        }
    }
