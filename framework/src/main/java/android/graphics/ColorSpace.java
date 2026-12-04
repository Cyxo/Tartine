package android.graphics;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/**
 * Ported from AOSP {@code android.graphics.ColorSpace} (API 36): the Java half
 * of the platform color management API. The native SkColorSpace handle is
 * omitted; the transform math, transfer functions and named color spaces are
 * kept in Java so guests can convert and inspect colors without a renderer.
 */
public abstract class ColorSpace {

    /**
     * Standard CIE 1931 2 degree illuminant A, encoded in xyY.
     */
    public static final float[] ILLUMINANT_A = { 0.44757f, 0.40745f };
    /**
     * Standard CIE 1931 2 degree illuminant B, encoded in xyY.
     */
    public static final float[] ILLUMINANT_B = { 0.34842f, 0.35161f };
    /**
     * Standard CIE 1931 2 degree illuminant C, encoded in xyY.
     */
    public static final float[] ILLUMINANT_C = { 0.31006f, 0.31616f };
    /**
     * Standard CIE 1931 2 degree illuminant D50, encoded in xyY.
     */
    public static final float[] ILLUMINANT_D50 = { 0.34567f, 0.35850f };
    /**
     * Standard CIE 1931 2 degree illuminant D55, encoded in xyY.
     */
    public static final float[] ILLUMINANT_D55 = { 0.33242f, 0.34743f };
    /**
     * Standard CIE 1931 2 degree illuminant D60, encoded in xyY.
     */
    public static final float[] ILLUMINANT_D60 = { 0.32168f, 0.33767f };
    /**
     * Standard CIE 1931 2 degree illuminant D65, encoded in xyY.
     */
    public static final float[] ILLUMINANT_D65 = { 0.31271f, 0.32902f };
    /**
     * Standard CIE 1931 2 degree illuminant D75, encoded in xyY.
     */
    public static final float[] ILLUMINANT_D75 = { 0.29902f, 0.31485f };
    /**
     * Standard CIE 1931 2 degree illuminant E, encoded in xyY.
     */
    public static final float[] ILLUMINANT_E = { 0.33333f, 0.33333f };

    /** The minimum ID value a color space can have. */
    public static final int MIN_ID = -1;
    /** The maximum ID value a color space can have. */
    public static final int MAX_ID = 63;

    private static final float[] SRGB_PRIMARIES = { 0.640f, 0.330f, 0.300f, 0.600f, 0.150f, 0.060f };
    private static final float[] NTSC_1953_PRIMARIES = { 0.67f, 0.33f, 0.21f, 0.71f, 0.14f, 0.08f };
    private static final float[] DCI_P3_PRIMARIES =
            { 0.680f, 0.320f, 0.265f, 0.690f, 0.150f, 0.060f };
    private static final float[] BT2020_PRIMARIES =
            { 0.708f, 0.292f, 0.170f, 0.797f, 0.131f, 0.046f };
    /** A gray color space does not have meaningful primaries, so use this set. */
    private static final float[] GRAY_PRIMARIES = { 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f };

    private static final float[] ILLUMINANT_D50_XYZ = { 0.964212f, 1.0f, 0.825188f };

    private static final Rgb.TransferParameters SRGB_TRANSFER_PARAMETERS =
            new Rgb.TransferParameters(1 / 1.055, 0.055 / 1.055, 1 / 12.92, 0.04045, 2.4);

    private static final Rgb.TransferParameters SMPTE_170M_TRANSFER_PARAMETERS =
            new Rgb.TransferParameters(1 / 1.099, 0.099 / 1.099, 1 / 4.5, 0.081, 1 / 0.45);

    // HLG transfer with an SDR whitepoint of 203 nits.
    private static final Rgb.TransferParameters BT2020_HLG_TRANSFER_PARAMETERS =
            new Rgb.TransferParameters(2.0, 2.0, 1 / 0.17883277, 0.28466892, 0.55991073,
                    -0.685490157, Rgb.TransferParameters.TYPE_HLGISH);

    // PQ transfer with an SDR whitepoint of 203 nits.
    private static final Rgb.TransferParameters BT2020_PQ_TRANSFER_PARAMETERS =
            new Rgb.TransferParameters(-1.555223, 1.860454, 32 / 2523.0, 2413 / 128.0,
                    -2392 / 128.0, 8192 / 1305.0, Rgb.TransferParameters.TYPE_PQISH);

    // Named spaces keyed by Named.ordinal(), which doubles as their ID.
    private static final Map<Integer, ColorSpace> sNamedColorSpaceMap = new HashMap<>();

    private final String mName;
    private final Model mModel;
    private final int mId;

    static {
        put(Named.SRGB, new Rgb(
                "sRGB IEC61966-2.1",
                SRGB_PRIMARIES,
                ILLUMINANT_D65,
                null,
                SRGB_TRANSFER_PARAMETERS,
                Named.SRGB.ordinal()));
        put(Named.LINEAR_SRGB, new Rgb(
                "sRGB IEC61966-2.1 (Linear)",
                SRGB_PRIMARIES,
                ILLUMINANT_D65,
                1.0,
                0.0f, 1.0f,
                Named.LINEAR_SRGB.ordinal()));
        put(Named.EXTENDED_SRGB, new Rgb(
                "scRGB-nl IEC 61966-2-2:2003",
                SRGB_PRIMARIES,
                ILLUMINANT_D65,
                null,
                x -> absRcpResponse(x, 1 / 1.055, 0.055 / 1.055, 1 / 12.92, 0.04045, 2.4),
                x -> absResponse(x, 1 / 1.055, 0.055 / 1.055, 1 / 12.92, 0.04045, 2.4),
                -0.799f, 2.399f,
                SRGB_TRANSFER_PARAMETERS,
                Named.EXTENDED_SRGB.ordinal()));
        put(Named.LINEAR_EXTENDED_SRGB, new Rgb(
                "scRGB IEC 61966-2-2:2003",
                SRGB_PRIMARIES,
                ILLUMINANT_D65,
                1.0,
                -0.5f, 7.499f,
                Named.LINEAR_EXTENDED_SRGB.ordinal()));
        put(Named.BT709, new Rgb(
                "Rec. ITU-R BT.709-5",
                SRGB_PRIMARIES,
                ILLUMINANT_D65,
                null,
                SMPTE_170M_TRANSFER_PARAMETERS,
                Named.BT709.ordinal()));
        put(Named.BT2020, new Rgb(
                "Rec. ITU-R BT.2020-1",
                BT2020_PRIMARIES,
                ILLUMINANT_D65,
                null,
                new Rgb.TransferParameters(1 / 1.0993, 0.0993 / 1.0993, 1 / 4.5, 0.08145, 1 / 0.45),
                Named.BT2020.ordinal()));
        put(Named.DCI_P3, new Rgb(
                "SMPTE RP 431-2-2007 DCI (P3)",
                DCI_P3_PRIMARIES,
                new float[] { 0.314f, 0.351f },
                2.6,
                0.0f, 1.0f,
                Named.DCI_P3.ordinal()));
        put(Named.DISPLAY_P3, new Rgb(
                "Display P3",
                DCI_P3_PRIMARIES,
                ILLUMINANT_D65,
                null,
                SRGB_TRANSFER_PARAMETERS,
                Named.DISPLAY_P3.ordinal()));
        put(Named.NTSC_1953, new Rgb(
                "NTSC (1953)",
                NTSC_1953_PRIMARIES,
                ILLUMINANT_C,
                null,
                SMPTE_170M_TRANSFER_PARAMETERS,
                Named.NTSC_1953.ordinal()));
        put(Named.SMPTE_C, new Rgb(
                "SMPTE-C RGB",
                new float[] { 0.630f, 0.340f, 0.310f, 0.595f, 0.155f, 0.070f },
                ILLUMINANT_D65,
                null,
                SMPTE_170M_TRANSFER_PARAMETERS,
                Named.SMPTE_C.ordinal()));
        put(Named.ADOBE_RGB, new Rgb(
                "Adobe RGB (1998)",
                new float[] { 0.64f, 0.33f, 0.21f, 0.71f, 0.15f, 0.06f },
                ILLUMINANT_D65,
                2.2,
                0.0f, 1.0f,
                Named.ADOBE_RGB.ordinal()));
        put(Named.PRO_PHOTO_RGB, new Rgb(
                "ROMM RGB ISO 22028-2:2013",
                new float[] { 0.7347f, 0.2653f, 0.1596f, 0.8404f, 0.0366f, 0.0001f },
                ILLUMINANT_D50,
                null,
                new Rgb.TransferParameters(1.0, 0.0, 1 / 16.0, 0.031248, 1.8),
                Named.PRO_PHOTO_RGB.ordinal()));
        put(Named.ACES, new Rgb(
                "SMPTE ST 2065-1:2012 ACES",
                new float[] { 0.73470f, 0.26530f, 0.0f, 1.0f, 0.00010f, -0.0770f },
                ILLUMINANT_D60,
                1.0,
                -65504.0f, 65504.0f,
                Named.ACES.ordinal()));
        put(Named.ACESCG, new Rgb(
                "Academy S-2014-004 ACEScg",
                new float[] { 0.713f, 0.293f, 0.165f, 0.830f, 0.128f, 0.044f },
                ILLUMINANT_D60,
                1.0,
                -65504.0f, 65504.0f,
                Named.ACESCG.ordinal()));
        put(Named.CIE_XYZ, new Xyz("Generic XYZ", Named.CIE_XYZ.ordinal()));
        put(Named.CIE_LAB, new Lab("Generic L*a*b*", Named.CIE_LAB.ordinal()));
        put(Named.BT2020_HLG, new Rgb(
                "Hybrid Log Gamma encoding",
                BT2020_PRIMARIES,
                ILLUMINANT_D65,
                null,
                x -> transferHlgOetf(BT2020_HLG_TRANSFER_PARAMETERS, x),
                x -> transferHlgEotf(BT2020_HLG_TRANSFER_PARAMETERS, x),
                0.0f, 1.0f,
                BT2020_HLG_TRANSFER_PARAMETERS,
                Named.BT2020_HLG.ordinal()));
        put(Named.BT2020_PQ, new Rgb(
                "Perceptual Quantizer encoding",
                BT2020_PRIMARIES,
                ILLUMINANT_D65,
                null,
                x -> transferSt2048Oetf(BT2020_PQ_TRANSFER_PARAMETERS, x),
                x -> transferSt2048Eotf(BT2020_PQ_TRANSFER_PARAMETERS, x),
                0.0f, 1.0f,
                BT2020_PQ_TRANSFER_PARAMETERS,
                Named.BT2020_PQ.ordinal()));
        put(Named.OK_LAB, new OkLab("Oklab", Named.OK_LAB.ordinal()));
    }

    private static void put(Named name, ColorSpace colorSpace) {
        sNamedColorSpaceMap.put(name.ordinal(), colorSpace);
    }

    /*package*/ ColorSpace(String name, Model model, int id) {
        if (name == null || name.length() < 1) {
            throw new IllegalArgumentException("The name of a color space cannot be null and "
                    + "must contain at least 1 character");
        }
        if (model == null) {
            throw new IllegalArgumentException("A color space must have a model");
        }
        if (id < MIN_ID || id > MAX_ID) {
            throw new IllegalArgumentException("The id must be between " + MIN_ID
                    + " and " + MAX_ID);
        }
        mName = name;
        mModel = model;
        mId = id;
    }

    /** Scratch mirror constructor (SkeletonGen). */
    protected ColorSpace() {
        mName = "";
        mModel = Model.RGB;
        mId = MIN_ID;
    }

    /**
     * Returns an instance of {@link ColorSpace} identified by the specified
     * name. Always returns the same instance for a given name.
     */
    public static ColorSpace get(Named name) {
        ColorSpace colorSpace = sNamedColorSpaceMap.get(name.ordinal());
        if (colorSpace == null) {
            return sNamedColorSpaceMap.get(Named.SRGB.ordinal());
        }
        return colorSpace;
    }

    /** Returns the name of this color space. */
    public String getName() {
        return mName;
    }

    /** Returns the ID of this color space. */
    public int getId() {
        return mId;
    }

    /** Returns the color model of this color space. */
    public Model getModel() {
        return mModel;
    }

    /** Returns the number of components of this color space's model. */
    public int getComponentCount() {
        return mModel.getComponentCount();
    }

    /** Whether this color space is the sRGB color space (or equivalent). */
    public boolean isSrgb() {
        return false;
    }

    /** Whether this color space is a wide-gamut color space. */
    public abstract boolean isWideGamut();

    /** The minimum valid value for the specified component. */
    public abstract float getMinValue(int component);

    /** The maximum valid value for the specified component. */
    public abstract float getMaxValue(int component);

    /** Converts a 3-component color value to CIE XYZ. */
    public float[] toXyz(float r, float g, float b) {
        return toXyz(new float[] { r, g, b });
    }

    /** Converts a color value to CIE XYZ. */
    public abstract float[] toXyz(float[] v);

    /** Converts CIE XYZ values to this color space's model. */
    public float[] fromXyz(float x, float y, float z) {
        float[] xyz = new float[3];
        xyz[0] = x;
        xyz[1] = y;
        xyz[2] = z;
        return fromXyz(xyz);
    }

    /** Converts CIE XYZ values to this color space's model. */
    public abstract float[] fromXyz(float[] v);

    @Override
    public String toString() {
        return mName + " (id=" + mId + ", model=" + mModel + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ColorSpace that = (ColorSpace) o;
        return mId == that.mId && mName.equals(that.mName) && mModel == that.mModel;
    }

    @Override
    public int hashCode() {
        int result = mName.hashCode();
        result = 31 * result + mModel.hashCode();
        result = 31 * result + mId;
        return result;
    }

    public static ColorSpace adapt(ColorSpace arg0, float[] arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->adapt(Landroid/graphics/ColorSpace;[F)"
                + "Landroid/graphics/ColorSpace;");
    }

    public static ColorSpace adapt(ColorSpace arg0, float[] arg1, Adaptation arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->adapt(Landroid/graphics/ColorSpace;[F"
                + "Landroid/graphics/ColorSpace$Adaptation;)Landroid/graphics/ColorSpace;");
    }

    /** Computes the chromaticity coordinates of a correlated color temperature. */
    public static float[] cctToXyz(int cct) {
        if (cct < 1) {
            throw new IllegalArgumentException("Temperature must be greater than 0");
        }
        final float icct = 1e3f / cct;
        final float icct2 = icct * icct;
        final float x = cct <= 4000.0f
                ? 0.179910f + 0.8776956f * icct - 0.2343589f * icct2
                        - 0.2661239f * icct2 * icct
                : 0.240390f + 0.2226347f * icct + 2.1070379f * icct2
                        - 3.0258469f * icct2 * icct;
        final float x2 = x * x;
        final float y = cct <= 2222.0f
                ? -0.20219683f + 2.18555832f * x - 1.34811020f * x2 - 1.1063814f * x2 * x
                : cct <= 4000.0f
                ? -0.16748867f + 2.09137015f * x - 1.37418593f * x2 - 0.9549476f * x2 * x
                : -0.37001483f + 3.75112997f * x - 5.8733867f * x2 + 3.0817580f * x2 * x;
        return xyYToXyz(new float[] { x, y });
    }

    /** Computes a von Kries chromatic adaptation transform. */
    public static float[] chromaticAdaptation(Adaptation adaptation,
            float[] srcWhitePoint, float[] dstWhitePoint) {
        if ((srcWhitePoint.length != 2 && srcWhitePoint.length != 3)
                || (dstWhitePoint.length != 2 && dstWhitePoint.length != 3)) {
            throw new IllegalArgumentException("A white point array must have 2 or 3 floats");
        }
        float[] srcXyz = srcWhitePoint.length == 3
                ? Arrays.copyOf(srcWhitePoint, 3) : xyYToXyz(srcWhitePoint);
        float[] dstXyz = dstWhitePoint.length == 3
                ? Arrays.copyOf(dstWhitePoint, 3) : xyYToXyz(dstWhitePoint);
        if (compare(srcXyz, dstXyz)) {
            return new float[] {
                1.0f, 0.0f, 0.0f,
                0.0f, 1.0f, 0.0f,
                0.0f, 0.0f, 1.0f
            };
        }
        return chromaticAdaptation(adaptation.mTransform, srcXyz, dstXyz);
    }

    private static float[] chromaticAdaptation(float[] matrix,
            float[] srcWhitePoint, float[] dstWhitePoint) {
        float[] srcLms = mul3x3Float3(matrix, srcWhitePoint);
        float[] dstLms = mul3x3Float3(matrix, dstWhitePoint);
        float[] lms = {
            dstLms[0] / srcLms[0], dstLms[1] / srcLms[1], dstLms[2] / srcLms[2]
        };
        return mul3x3(inverse3x3(matrix), mul3x3Diag(lms, matrix));
    }

    public static Connector connect(ColorSpace arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->connect(Landroid/graphics/ColorSpace;)"
                + "Landroid/graphics/ColorSpace$Connector;");
    }

    public static Connector connect(ColorSpace arg0, ColorSpace arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->connect(Landroid/graphics/ColorSpace;"
                + "Landroid/graphics/ColorSpace;)Landroid/graphics/ColorSpace$Connector;");
    }

    public static Connector connect(ColorSpace arg0, ColorSpace arg1, RenderIntent arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->connect(Landroid/graphics/ColorSpace;"
                + "Landroid/graphics/ColorSpace;Landroid/graphics/ColorSpace$RenderIntent;)"
                + "Landroid/graphics/ColorSpace$Connector;");
    }

    public static Connector connect(ColorSpace arg0, RenderIntent arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->connect(Landroid/graphics/ColorSpace;"
                + "Landroid/graphics/ColorSpace$RenderIntent;)"
                + "Landroid/graphics/ColorSpace$Connector;");
    }

    public int getDataSpace() {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->getDataSpace()I");
    }

    public static ColorSpace getFromDataSpace(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->getFromDataSpace(I)"
                + "Landroid/graphics/ColorSpace;");
    }

    /** Returns a named color space matching a transform, or null. */
    public static ColorSpace match(float[] arg0, Rgb.TransferParameters arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/graphics/ColorSpace;->match([FLandroid/graphics/ColorSpace$Rgb"
                + "$TransferParameters;)Landroid/graphics/ColorSpace;");
    }

    private static double absRcpResponse(double x, double a, double b, double c,
            double d, double g) {
        return Math.copySign(rcpResponse(x < 0.0 ? -x : x, a, b, c, d, g), x);
    }

    private static double absResponse(double x, double a, double b, double c,
            double d, double g) {
        return Math.copySign(response(x < 0.0 ? -x : x, a, b, c, d, g), x);
    }

    private static double transferHlgOetf(Rgb.TransferParameters params, double x) {
        double sign = x < 0 ? -1.0 : 1.0;
        x *= sign;
        final double r = 1.0 / params.a;
        final double g = 1.0 / params.b;
        final double a = 1.0 / params.c;
        final double b = params.d;
        final double c = params.e;
        final double k = params.f + 1.0;
        x /= k;
        return sign * (x <= 1 ? r * Math.pow(x, g) : a * Math.log(x - b) + c);
    }

    private static double transferHlgEotf(Rgb.TransferParameters params, double x) {
        double sign = x < 0 ? -1.0 : 1.0;
        x *= sign;
        final double r = params.a;
        final double g = params.b;
        final double a = params.c;
        final double b = params.d;
        final double c = params.e;
        final double k = params.f + 1.0;
        return k * sign * (x * r <= 1 ? Math.pow(x * r, g) : Math.exp((x - c) * a) + b);
    }

    private static double transferSt2048Oetf(Rgb.TransferParameters params, double x) {
        double sign = x < 0 ? -1.0 : 1.0;
        x *= sign;
        double a = -params.a;
        double b = params.d;
        double c = 1.0 / params.f;
        double d = params.b;
        double e = -params.e;
        double f = 1.0 / params.c;
        double tmp = Math.max(a + b * Math.pow(x, c), 0);
        return sign * Math.pow(tmp / (d + e * Math.pow(x, c)), f);
    }

    private static double transferSt2048Eotf(Rgb.TransferParameters pq, double x) {
        double sign = x < 0 ? -1.0 : 1.0;
        x *= sign;
        double tmp = Math.max(pq.a + pq.b * Math.pow(x, pq.c), 0);
        return sign * Math.pow(tmp / (pq.d + pq.e * Math.pow(x, pq.c)), pq.f);
    }

    private static double rcpResponse(double x, double a, double b, double c,
            double d, double g) {
        return x >= d * c ? (Math.pow(x, 1.0 / g) - b) / a : x / c;
    }

    private static double response(double x, double a, double b, double c,
            double d, double g) {
        return x >= d ? Math.pow(a * x + b, g) : c * x;
    }

    private static double rcpResponse(double x, double a, double b, double c,
            double d, double e, double f, double g) {
        return x >= d * c ? (Math.pow(x - e, 1.0 / g) - b) / a : (x - f) / c;
    }

    private static double response(double x, double a, double b, double c,
            double d, double e, double f, double g) {
        return x >= d ? Math.pow(a * x + b, g) + e : c * x + f;
    }

    /** Compares two float arrays with a precision of 1e-3. */
    private static boolean compare(float[] a, float[] b) {
        if (a == b) {
            return true;
        }
        for (int i = 0; i < a.length; i++) {
            if (Float.compare(a[i], b[i]) != 0 && Math.abs(a[i] - b[i]) > 1e-3f) {
                return false;
            }
        }
        return true;
    }

    private static float[] inverse3x3(float[] m) {
        float a = m[0];
        float b = m[3];
        float c = m[6];
        float d = m[1];
        float e = m[4];
        float f = m[7];
        float g = m[2];
        float h = m[5];
        float i = m[8];

        float aa = e * i - f * h;
        float bb = f * g - d * i;
        float cc = d * h - e * g;
        float det = a * aa + b * bb + c * cc;

        float[] inverted = new float[m.length];
        inverted[0] = aa / det;
        inverted[1] = bb / det;
        inverted[2] = cc / det;
        inverted[3] = (c * h - b * i) / det;
        inverted[4] = (a * i - c * g) / det;
        inverted[5] = (b * g - a * h) / det;
        inverted[6] = (b * f - c * e) / det;
        inverted[7] = (c * d - a * f) / det;
        inverted[8] = (a * e - b * d) / det;
        return inverted;
    }

    private static float[] mul3x3(float[] lhs, float[] rhs) {
        float[] r = new float[9];
        r[0] = lhs[0] * rhs[0] + lhs[3] * rhs[1] + lhs[6] * rhs[2];
        r[1] = lhs[1] * rhs[0] + lhs[4] * rhs[1] + lhs[7] * rhs[2];
        r[2] = lhs[2] * rhs[0] + lhs[5] * rhs[1] + lhs[8] * rhs[2];
        r[3] = lhs[0] * rhs[3] + lhs[3] * rhs[4] + lhs[6] * rhs[5];
        r[4] = lhs[1] * rhs[3] + lhs[4] * rhs[4] + lhs[7] * rhs[5];
        r[5] = lhs[2] * rhs[3] + lhs[5] * rhs[4] + lhs[8] * rhs[5];
        r[6] = lhs[0] * rhs[6] + lhs[3] * rhs[7] + lhs[6] * rhs[8];
        r[7] = lhs[1] * rhs[6] + lhs[4] * rhs[7] + lhs[7] * rhs[8];
        r[8] = lhs[2] * rhs[6] + lhs[5] * rhs[7] + lhs[8] * rhs[8];
        return r;
    }

    private static float[] mul3x3Float3(float[] lhs, float[] rhs) {
        float r0 = rhs[0];
        float r1 = rhs[1];
        float r2 = rhs[2];
        rhs[0] = lhs[0] * r0 + lhs[3] * r1 + lhs[6] * r2;
        rhs[1] = lhs[1] * r0 + lhs[4] * r1 + lhs[7] * r2;
        rhs[2] = lhs[2] * r0 + lhs[5] * r1 + lhs[8] * r2;
        return rhs;
    }

    private static float[] mul3x3Diag(float[] lhs, float[] rhs) {
        return new float[] {
            lhs[0] * rhs[0], lhs[1] * rhs[1], lhs[2] * rhs[2],
            lhs[0] * rhs[3], lhs[1] * rhs[4], lhs[2] * rhs[5],
            lhs[0] * rhs[6], lhs[1] * rhs[7], lhs[2] * rhs[8]
        };
    }

    private static float[] xyYToXyz(float[] xyY) {
        return new float[] { xyY[0] / xyY[1], 1.0f, (1 - xyY[0] - xyY[1]) / xyY[1] };
    }

    /** CIE XYZ color space with a D50 white point. */
    private static final class Xyz extends ColorSpace {

        private Xyz(String name, int id) {
            super(name, Model.XYZ, id);
        }

        @Override
        public boolean isWideGamut() {
            return true;
        }

        @Override
        public float getMinValue(int component) {
            return -2.0f;
        }

        @Override
        public float getMaxValue(int component) {
            return 2.0f;
        }

        @Override
        public float[] toXyz(float[] v) {
            v[0] = clamp(v[0]);
            v[1] = clamp(v[1]);
            v[2] = clamp(v[2]);
            return v;
        }

        @Override
        public float[] fromXyz(float[] v) {
            v[0] = clamp(v[0]);
            v[1] = clamp(v[1]);
            v[2] = clamp(v[2]);
            return v;
        }

        private static float clamp(float x) {
            return x < -2.0f ? -2.0f : x > 2.0f ? 2.0f : x;
        }
    }

    /** CIE L*a*b* color space; its PCS is CIE XYZ with a D50 white point. */
    private static final class Lab extends ColorSpace {

        private static final float A = 216.0f / 24389.0f;
        private static final float B = 841.0f / 108.0f;
        private static final float C = 4.0f / 29.0f;
        private static final float D = 6.0f / 29.0f;

        private Lab(String name, int id) {
            super(name, Model.LAB, id);
        }

        @Override
        public boolean isWideGamut() {
            return true;
        }

        @Override
        public float getMinValue(int component) {
            return component == 0 ? 0.0f : -128.0f;
        }

        @Override
        public float getMaxValue(int component) {
            return component == 0 ? 100.0f : 128.0f;
        }

        @Override
        public float[] toXyz(float[] v) {
            v[0] = clamp(v[0], 0.0f, 100.0f);
            v[1] = clamp(v[1], -128.0f, 128.0f);
            v[2] = clamp(v[2], -128.0f, 128.0f);

            float fy = (v[0] + 16.0f) / 116.0f;
            float fx = fy + (v[1] * 0.002f);
            float fz = fy - (v[2] * 0.005f);
            float x = fx > D ? fx * fx * fx : (1.0f / B) * (fx - C);
            float y = fy > D ? fy * fy * fy : (1.0f / B) * (fy - C);
            float z = fz > D ? fz * fz * fz : (1.0f / B) * (fz - C);

            v[0] = x * ILLUMINANT_D50_XYZ[0];
            v[1] = y * ILLUMINANT_D50_XYZ[1];
            v[2] = z * ILLUMINANT_D50_XYZ[2];
            return v;
        }

        @Override
        public float[] fromXyz(float[] v) {
            float x = v[0] / ILLUMINANT_D50_XYZ[0];
            float y = v[1] / ILLUMINANT_D50_XYZ[1];
            float z = v[2] / ILLUMINANT_D50_XYZ[2];

            float fx = x > A ? (float) Math.pow(x, 1.0 / 3.0) : B * x + C;
            float fy = y > A ? (float) Math.pow(y, 1.0 / 3.0) : B * y + C;
            float fz = z > A ? (float) Math.pow(z, 1.0 / 3.0) : B * z + C;

            float l = 116.0f * fy - 16.0f;
            float a = 500.0f * (fx - fy);
            float b = 200.0f * (fy - fz);

            v[0] = clamp(l, 0.0f, 100.0f);
            v[1] = clamp(a, -128.0f, 128.0f);
            v[2] = clamp(b, -128.0f, 128.0f);
            return v;
        }
    }

    /** Oklab color space, using a D65 white point. */
    private static final class OkLab extends ColorSpace {

        private static final float[] M1_TMP = {
            0.8189330101f, 0.0329845436f, 0.0482003018f,
            0.3618667424f, 0.9293118715f, 0.2643662691f,
            -0.1288597137f, 0.0361456387f, 0.6338517070f
        };

        private static final float[] M1 = mul3x3(M1_TMP,
                chromaticAdaptation(Adaptation.BRADFORD, ILLUMINANT_D50, ILLUMINANT_D65));

        private static final float[] M2 = {
            0.2104542553f, 1.9779984951f, 0.0259040371f,
            0.7936177850f, -2.4285922050f, 0.7827717662f,
            -0.0040720468f, 0.4505937099f, -0.8086757660f
        };

        private static final float[] INVERSE_M1 = inverse3x3(M1);
        private static final float[] INVERSE_M2 = inverse3x3(M2);

        private OkLab(String name, int id) {
            super(name, Model.LAB, id);
        }

        @Override
        public boolean isWideGamut() {
            return true;
        }

        @Override
        public float getMinValue(int component) {
            return component == 0 ? 0.0f : -0.5f;
        }

        @Override
        public float getMaxValue(int component) {
            return component == 0 ? 1.0f : 0.5f;
        }

        @Override
        public float[] toXyz(float[] v) {
            v[0] = clamp(v[0], 0.0f, 1.0f);
            v[1] = clamp(v[1], -0.5f, 0.5f);
            v[2] = clamp(v[2], -0.5f, 0.5f);

            mul3x3Float3(INVERSE_M2, v);
            v[0] = v[0] * v[0] * v[0];
            v[1] = v[1] * v[1] * v[1];
            v[2] = v[2] * v[2] * v[2];
            mul3x3Float3(INVERSE_M1, v);
            return v;
        }

        @Override
        public float[] fromXyz(float[] v) {
            mul3x3Float3(M1, v);
            v[0] = (float) Math.cbrt(v[0]);
            v[1] = (float) Math.cbrt(v[1]);
            v[2] = (float) Math.cbrt(v[2]);
            mul3x3Float3(M2, v);
            return v;
        }
    }

    private static float clamp(float x, float min, float max) {
        return x < min ? min : x > max ? max : x;
    }

    public enum Adaptation {
        BRADFORD(new float[] {
            0.8951f, -0.7502f, 0.0389f,
            0.2664f, 1.7135f, -0.0685f,
            -0.1614f, 0.0367f, 1.0296f
        }),
        CIECAT02(new float[] {
            0.7328f, -0.7036f, 0.0030f,
            0.4296f, 1.6975f, 0.0136f,
            -0.1624f, 0.0061f, 0.9834f
        }),
        VON_KRIES(new float[] {
            0.40024f, -0.22630f, 0.00000f,
            0.70760f, 1.16532f, 0.00000f,
            -0.08081f, 0.04570f, 0.91822f
        });

        final float[] mTransform;

        Adaptation(float[] transform) {
            mTransform = transform;
        }
    }

    public static class Connector {

        public ColorSpace getDestination() {
            throw new UnsupportedOperationException("Tartine: not implemented: "
                    + "Landroid/graphics/ColorSpace$Connector;->getDestination()"
                    + "Landroid/graphics/ColorSpace;");
        }

        public RenderIntent getRenderIntent() {
            throw new UnsupportedOperationException("Tartine: not implemented: "
                    + "Landroid/graphics/ColorSpace$Connector;->getRenderIntent()"
                    + "Landroid/graphics/ColorSpace$RenderIntent;");
        }

        public ColorSpace getSource() {
            throw new UnsupportedOperationException("Tartine: not implemented: "
                    + "Landroid/graphics/ColorSpace$Connector;->getSource()"
                    + "Landroid/graphics/ColorSpace;");
        }

        public float[] transform(float arg0, float arg1, float arg2) {
            throw new UnsupportedOperationException("Tartine: not implemented: "
                    + "Landroid/graphics/ColorSpace$Connector;->transform(FFF)[F");
        }

        public float[] transform(float[] arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: "
                    + "Landroid/graphics/ColorSpace$Connector;->transform([F)[F");
        }
    }

    public enum Model {
        XYZ(3),
        LAB(3),
        RGB(3),
        CMYK(4);

        private final int mComponentCount;

        Model(int componentCount) {
            mComponentCount = componentCount;
        }

        public int getComponentCount() {
            return mComponentCount;
        }
    }

    public enum Named {
        SRGB,
        LINEAR_SRGB,
        EXTENDED_SRGB,
        LINEAR_EXTENDED_SRGB,
        BT709,
        BT2020,
        DCI_P3,
        DISPLAY_P3,
        NTSC_1953,
        SMPTE_C,
        ADOBE_RGB,
        PRO_PHOTO_RGB,
        ACES,
        ACESCG,
        CIE_XYZ,
        CIE_LAB,
        BT2020_HLG,
        BT2020_PQ,
        OK_LAB
    }

    public enum RenderIntent {
        ABSOLUTE, PERCEPTUAL, RELATIVE, SATURATION;
    }

    public static class Rgb extends ColorSpace {

        /**
         * Parameters for the ICC parametric curve type 4, as defined in
         * ICC.1:2004-10 section 10.15.
         */
        public static class TransferParameters {

            private static final double TYPE_PQISH = -2.0;
            private static final double TYPE_HLGISH = -3.0;

            /** Variable a in the EOTF. */
            public double a;
            /** Variable b in the EOTF. */
            public double b;
            /** Variable c in the EOTF. */
            public double c;
            /** Variable d in the EOTF. */
            public double d;
            /** Variable e in the EOTF. */
            public double e;
            /** Variable f in the EOTF. */
            public double f;
            /** Variable g in the EOTF. */
            public double g;

            /** Scratch mirror constructor (SkeletonGen). */
            public TransferParameters() {
            }

            public TransferParameters(double a, double b, double c, double d, double g) {
                this(a, b, c, d, 0.0, 0.0, g);
            }

            public TransferParameters(double a, double b, double c, double d,
                    double e, double f, double g) {
                if (Double.isNaN(a) || Double.isNaN(b) || Double.isNaN(c)
                        || Double.isNaN(d) || Double.isNaN(e) || Double.isNaN(f)
                        || Double.isNaN(g)) {
                    throw new IllegalArgumentException("Parameters cannot be NaN");
                }
                if (!isSpecialG(g)) {
                    if (!(d >= 0.0 && d <= 1.0f + Math.ulp(1.0f))) {
                        throw new IllegalArgumentException(
                                "Parameter d must be in the range [0..1], was " + d);
                    }
                    if (d == 0.0 && (a == 0.0 || g == 0.0)) {
                        throw new IllegalArgumentException(
                                "Parameter a or g is zero, the transfer function is constant");
                    }
                    if (d >= 1.0 && c == 0.0) {
                        throw new IllegalArgumentException(
                                "Parameter c is zero, the transfer function is constant");
                    }
                    if ((a == 0.0 || g == 0.0) && c == 0.0) {
                        throw new IllegalArgumentException("Parameter a or g is zero,"
                                + " and c is zero, the transfer function is constant");
                    }
                    if (c < 0.0) {
                        throw new IllegalArgumentException(
                                "The transfer function must be increasing");
                    }
                    if (a < 0.0 || g < 0.0) {
                        throw new IllegalArgumentException(
                                "The transfer function must be positive or increasing");
                    }
                }
                this.a = a;
                this.b = b;
                this.c = c;
                this.d = d;
                this.e = e;
                this.f = f;
                this.g = g;
            }

            private static boolean isSpecialG(double g) {
                return g == TYPE_PQISH || g == TYPE_HLGISH;
            }

            private boolean isHlgish() {
                return g == TYPE_HLGISH;
            }

            private boolean isPqish() {
                return g == TYPE_PQISH;
            }

            @Override
            public boolean equals(Object o) {
                if (this == o) {
                    return true;
                }
                if (o == null || getClass() != o.getClass()) {
                    return false;
                }
                TransferParameters that = (TransferParameters) o;
                return Double.compare(that.a, a) == 0
                        && Double.compare(that.b, b) == 0
                        && Double.compare(that.c, c) == 0
                        && Double.compare(that.d, d) == 0
                        && Double.compare(that.e, e) == 0
                        && Double.compare(that.f, f) == 0
                        && Double.compare(that.g, g) == 0;
            }

            @Override
            public int hashCode() {
                long temp = Double.doubleToLongBits(a);
                int result = (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(b);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(c);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(d);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(e);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(f);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                temp = Double.doubleToLongBits(g);
                result = 31 * result + (int) (temp ^ (temp >>> 32));
                return result;
            }
        }

        private float[] mWhitePoint;
        private float[] mPrimaries;
        private float[] mTransform;
        private float[] mInverseTransform;

        private DoubleUnaryOperator mOetf;
        private DoubleUnaryOperator mEotf;
        private DoubleUnaryOperator mClampedOetf;
        private DoubleUnaryOperator mClampedEotf;

        private float mMin;
        private float mMax;

        private boolean mIsWideGamut;
        private boolean mIsSrgb;
        private TransferParameters mTransferParameters;

        /** Scratch mirror constructor (SkeletonGen). */
        public Rgb() {
        }

        public Rgb(String name, float[] toXYZ, TransferParameters function) {
            this(name, isGray(toXYZ) ? GRAY_PRIMARIES : computePrimaries(toXYZ),
                    computeWhitePoint(toXYZ), isGray(toXYZ) ? toXYZ : null,
                    function, MIN_ID);
        }

        public Rgb(String name, float[] toXYZ, double gamma) {
            this(name, computePrimaries(toXYZ), computeWhitePoint(toXYZ),
                    gamma, 0.0f, 1.0f, MIN_ID);
        }

        public Rgb(String name, float[] primaries, float[] whitePoint,
                TransferParameters function) {
            this(name, primaries, whitePoint, null, function, MIN_ID);
        }

        public Rgb(String name, float[] primaries, float[] whitePoint, double gamma) {
            this(name, primaries, whitePoint, gamma, 0.0f, 1.0f, MIN_ID);
        }

        public Rgb(String name, float[] primaries, float[] whitePoint,
                DoubleUnaryOperator oetf, DoubleUnaryOperator eotf,
                float min, float max) {
            this(name, primaries, whitePoint, null, oetf, eotf, min, max, null, MIN_ID);
        }

        public Rgb(String name, float[] toXYZ,
                DoubleUnaryOperator oetf, DoubleUnaryOperator eotf) {
            this(name, computePrimaries(toXYZ), computeWhitePoint(toXYZ), null,
                    oetf, eotf, 0.0f, 1.0f, null, MIN_ID);
        }

        private Rgb(String name, float[] primaries, float[] whitePoint,
                float[] transform, TransferParameters function, int id) {
            this(name, primaries, whitePoint, transform,
                    generateOetf(function), generateEotf(function),
                    0.0f, 1.0f, function, id);
        }

        private Rgb(String name, float[] primaries, float[] whitePoint,
                double gamma, float min, float max, int id) {
            this(name, primaries, whitePoint, null,
                    gamma == 1.0 ? DoubleUnaryOperator.identity()
                            : x -> Math.pow(x < 0.0 ? 0.0 : x, 1 / gamma),
                    gamma == 1.0 ? DoubleUnaryOperator.identity()
                            : x -> Math.pow(x < 0.0 ? 0.0 : x, gamma),
                    min, max, new TransferParameters(1.0, 0.0, 0.0, 0.0, gamma), id);
        }

        private Rgb(String name, float[] primaries, float[] whitePoint,
                float[] transform, DoubleUnaryOperator oetf, DoubleUnaryOperator eotf,
                float min, float max, TransferParameters transferParameters, int id) {
            super(name, Model.RGB, id);

            if (primaries == null || (primaries.length != 6 && primaries.length != 9)) {
                throw new IllegalArgumentException("The color space's primaries must be "
                        + "defined as an array of 6 floats in xyY or 9 floats in XYZ");
            }
            if (whitePoint == null || (whitePoint.length != 2 && whitePoint.length != 3)) {
                throw new IllegalArgumentException("The color space's white point must be "
                        + "defined as an array of 2 floats in xyY or 3 float in XYZ");
            }
            if (oetf == null || eotf == null) {
                throw new IllegalArgumentException("The transfer functions of a color space "
                        + "cannot be null");
            }
            if (min >= max) {
                throw new IllegalArgumentException("Invalid range: min=" + min + ", max=" + max
                        + "; min must be strictly < max");
            }

            mWhitePoint = xyWhitePoint(whitePoint);
            mPrimaries = xyPrimaries(primaries);

            if (transform == null) {
                mTransform = computeXyzMatrix(mPrimaries, mWhitePoint);
            } else {
                if (transform.length != 9) {
                    throw new IllegalArgumentException("Transform must have 9 entries! Has "
                            + transform.length);
                }
                mTransform = transform;
            }
            mInverseTransform = inverse3x3(mTransform);

            mOetf = oetf;
            mEotf = eotf;
            mMin = min;
            mMax = max;
            mClampedOetf = oetf.andThen(this::clamp);
            mClampedEotf = ((DoubleUnaryOperator) this::clamp).andThen(eotf);
            mTransferParameters = transferParameters;
            mIsWideGamut = isWideGamut(mPrimaries, min, max);
            mIsSrgb = isSrgb(mPrimaries, mWhitePoint, oetf, eotf, min, max, id);
        }

        private static DoubleUnaryOperator generateOetf(TransferParameters function) {
            if (function.isHlgish()) {
                return x -> transferHlgOetf(function, x);
            } else if (function.isPqish()) {
                return x -> transferSt2048Oetf(function, x);
            } else if (function.e == 0.0 && function.f == 0.0) {
                return x -> rcpResponse(x, function.a, function.b,
                        function.c, function.d, function.g);
            } else {
                return x -> rcpResponse(x, function.a, function.b, function.c,
                        function.d, function.e, function.f, function.g);
            }
        }

        private static DoubleUnaryOperator generateEotf(TransferParameters function) {
            if (function.isHlgish()) {
                return x -> transferHlgEotf(function, x);
            } else if (function.isPqish()) {
                return x -> transferSt2048Eotf(function, x);
            } else if (function.e == 0.0 && function.f == 0.0) {
                return x -> response(x, function.a, function.b,
                        function.c, function.d, function.g);
            } else {
                return x -> response(x, function.a, function.b, function.c,
                        function.d, function.e, function.f, function.g);
            }
        }

        public float[] getWhitePoint(float[] whitePoint) {
            whitePoint[0] = mWhitePoint[0];
            whitePoint[1] = mWhitePoint[1];
            return whitePoint;
        }

        public float[] getWhitePoint() {
            return Arrays.copyOf(mWhitePoint, mWhitePoint.length);
        }

        public float[] getPrimaries(float[] primaries) {
            System.arraycopy(mPrimaries, 0, primaries, 0, mPrimaries.length);
            return primaries;
        }

        public float[] getPrimaries() {
            return Arrays.copyOf(mPrimaries, mPrimaries.length);
        }

        public float[] getTransform(float[] transform) {
            System.arraycopy(mTransform, 0, transform, 0, mTransform.length);
            return transform;
        }

        public float[] getTransform() {
            return Arrays.copyOf(mTransform, mTransform.length);
        }

        public float[] getInverseTransform(float[] inverseTransform) {
            System.arraycopy(mInverseTransform, 0, inverseTransform, 0,
                    mInverseTransform.length);
            return inverseTransform;
        }

        public float[] getInverseTransform() {
            return Arrays.copyOf(mInverseTransform, mInverseTransform.length);
        }

        public DoubleUnaryOperator getOetf() {
            return mClampedOetf;
        }

        public DoubleUnaryOperator getEotf() {
            return mClampedEotf;
        }

        public TransferParameters getTransferParameters() {
            if (mTransferParameters != null
                    && !mTransferParameters.equals(BT2020_PQ_TRANSFER_PARAMETERS)
                    && !mTransferParameters.equals(BT2020_HLG_TRANSFER_PARAMETERS)) {
                return mTransferParameters;
            }
            return null;
        }

        @Override
        public boolean isSrgb() {
            return mIsSrgb;
        }

        @Override
        public boolean isWideGamut() {
            return mIsWideGamut;
        }

        @Override
        public float getMinValue(int component) {
            return mMin;
        }

        @Override
        public float getMaxValue(int component) {
            return mMax;
        }

        public float[] toLinear(float r, float g, float b) {
            return toLinear(new float[] { r, g, b });
        }

        public float[] toLinear(float[] v) {
            v[0] = (float) mClampedEotf.applyAsDouble(v[0]);
            v[1] = (float) mClampedEotf.applyAsDouble(v[1]);
            v[2] = (float) mClampedEotf.applyAsDouble(v[2]);
            return v;
        }

        public float[] fromLinear(float r, float g, float b) {
            return fromLinear(new float[] { r, g, b });
        }

        public float[] fromLinear(float[] v) {
            v[0] = (float) mClampedOetf.applyAsDouble(v[0]);
            v[1] = (float) mClampedOetf.applyAsDouble(v[1]);
            v[2] = (float) mClampedOetf.applyAsDouble(v[2]);
            return v;
        }

        @Override
        public float[] toXyz(float[] v) {
            v[0] = (float) mClampedEotf.applyAsDouble(v[0]);
            v[1] = (float) mClampedEotf.applyAsDouble(v[1]);
            v[2] = (float) mClampedEotf.applyAsDouble(v[2]);
            return mul3x3Float3(mTransform, v);
        }

        @Override
        public float[] fromXyz(float[] v) {
            mul3x3Float3(mInverseTransform, v);
            v[0] = (float) mClampedOetf.applyAsDouble(v[0]);
            v[1] = (float) mClampedOetf.applyAsDouble(v[1]);
            v[2] = (float) mClampedOetf.applyAsDouble(v[2]);
            return v;
        }

        private double clamp(double x) {
            return x < mMin ? mMin : x > mMax ? mMax : x;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            if (!super.equals(o)) {
                return false;
            }
            Rgb rgb = (Rgb) o;
            if (Float.compare(rgb.mMin, mMin) != 0
                    || Float.compare(rgb.mMax, mMax) != 0
                    || !Arrays.equals(mWhitePoint, rgb.mWhitePoint)
                    || !Arrays.equals(mPrimaries, rgb.mPrimaries)) {
                return false;
            }
            if (mTransferParameters != null) {
                return mTransferParameters.equals(rgb.mTransferParameters);
            } else if (rgb.mTransferParameters == null) {
                return true;
            }
            return mOetf.equals(rgb.mOetf) && mEotf.equals(rgb.mEotf);
        }

        @Override
        public int hashCode() {
            int result = super.hashCode();
            result = 31 * result + Arrays.hashCode(mWhitePoint);
            result = 31 * result + Arrays.hashCode(mPrimaries);
            result = 31 * result + (mMin != +0.0f ? Float.floatToIntBits(mMin) : 0);
            result = 31 * result + (mMax != +0.0f ? Float.floatToIntBits(mMax) : 0);
            result = 31 * result + (mTransferParameters != null
                    ? mTransferParameters.hashCode() : 0);
            if (mTransferParameters == null) {
                result = 31 * result + mOetf.hashCode();
                result = 31 * result + mEotf.hashCode();
            }
            return result;
        }

        private static boolean isSrgb(float[] primaries, float[] whitePoint,
                DoubleUnaryOperator oetf, DoubleUnaryOperator eotf,
                float min, float max, int id) {
            if (id == 0) {
                return true;
            }
            if (!ColorSpace.compare(primaries, SRGB_PRIMARIES)
                    || !ColorSpace.compare(whitePoint, ILLUMINANT_D65)) {
                return false;
            }
            if (min != 0.0f || max != 1.0f) {
                return false;
            }
            Rgb srgb = (Rgb) get(Named.SRGB);
            for (double x = 0.0; x <= 1.0; x += 1 / 255.0) {
                if (!compare(x, oetf, srgb.mOetf) || !compare(x, eotf, srgb.mEotf)) {
                    return false;
                }
            }
            return true;
        }

        private static boolean compare(double point, DoubleUnaryOperator a,
                DoubleUnaryOperator b) {
            double rA = a.applyAsDouble(point);
            double rB = b.applyAsDouble(point);
            return Math.abs(rA - rB) <= 1e-3;
        }

        private static boolean isGray(float[] toXYZ) {
            return toXYZ.length == 9 && toXYZ[1] == 0 && toXYZ[2] == 0 && toXYZ[3] == 0
                    && toXYZ[5] == 0 && toXYZ[6] == 0 && toXYZ[7] == 0;
        }

        private static boolean isWideGamut(float[] primaries, float min, float max) {
            return (area(primaries) / area(NTSC_1953_PRIMARIES) > 0.9f
                    && contains(primaries, SRGB_PRIMARIES)) || (min < 0.0f && max > 1.0f);
        }

        private static float area(float[] primaries) {
            float rx = primaries[0];
            float ry = primaries[1];
            float gx = primaries[2];
            float gy = primaries[3];
            float bx = primaries[4];
            float by = primaries[5];
            float det = rx * gy + ry * bx + gx * by - gy * bx - ry * gx - rx * by;
            float r = 0.5f * det;
            return r < 0.0f ? -r : r;
        }

        private static float cross(float ax, float ay, float bx, float by) {
            return ax * by - ay * bx;
        }

        private static boolean contains(float[] p1, float[] p2) {
            float[] p0 = new float[] {
                p1[0] - p2[0], p1[1] - p2[1],
                p1[2] - p2[2], p1[3] - p2[3],
                p1[4] - p2[4], p1[5] - p2[5],
            };
            if (cross(p0[0], p0[1], p2[0] - p2[4], p2[1] - p2[5]) < 0
                    || cross(p2[0] - p2[2], p2[1] - p2[3], p0[0], p0[1]) < 0) {
                return false;
            }
            if (cross(p0[2], p0[3], p2[2] - p2[0], p2[3] - p2[1]) < 0
                    || cross(p2[2] - p2[4], p2[3] - p2[5], p0[2], p0[3]) < 0) {
                return false;
            }
            if (cross(p0[4], p0[5], p2[4] - p2[2], p2[5] - p2[3]) < 0
                    || cross(p2[4] - p2[0], p2[5] - p2[1], p0[4], p0[5]) < 0) {
                return false;
            }
            return true;
        }

        private static float[] computePrimaries(float[] toXYZ) {
            float[] r = mul3x3Float3(toXYZ, new float[] { 1.0f, 0.0f, 0.0f });
            float[] g = mul3x3Float3(toXYZ, new float[] { 0.0f, 1.0f, 0.0f });
            float[] b = mul3x3Float3(toXYZ, new float[] { 0.0f, 0.0f, 1.0f });

            float rSum = r[0] + r[1] + r[2];
            float gSum = g[0] + g[1] + g[2];
            float bSum = b[0] + b[1] + b[2];

            return new float[] {
                r[0] / rSum, r[1] / rSum,
                g[0] / gSum, g[1] / gSum,
                b[0] / bSum, b[1] / bSum,
            };
        }

        private static float[] computeWhitePoint(float[] toXYZ) {
            float[] w = mul3x3Float3(toXYZ, new float[] { 1.0f, 1.0f, 1.0f });
            float sum = w[0] + w[1] + w[2];
            return new float[] { w[0] / sum, w[1] / sum };
        }

        private static float[] xyPrimaries(float[] primaries) {
            float[] xyPrimaries = new float[6];
            if (primaries.length == 9) {
                float sum = primaries[0] + primaries[1] + primaries[2];
                xyPrimaries[0] = primaries[0] / sum;
                xyPrimaries[1] = primaries[1] / sum;
                sum = primaries[3] + primaries[4] + primaries[5];
                xyPrimaries[2] = primaries[3] / sum;
                xyPrimaries[3] = primaries[4] / sum;
                sum = primaries[6] + primaries[7] + primaries[8];
                xyPrimaries[4] = primaries[6] / sum;
                xyPrimaries[5] = primaries[7] / sum;
            } else {
                System.arraycopy(primaries, 0, xyPrimaries, 0, 6);
            }
            return xyPrimaries;
        }

        private static float[] xyWhitePoint(float[] whitePoint) {
            float[] xyWhitePoint = new float[2];
            if (whitePoint.length == 3) {
                float sum = whitePoint[0] + whitePoint[1] + whitePoint[2];
                xyWhitePoint[0] = whitePoint[0] / sum;
                xyWhitePoint[1] = whitePoint[1] / sum;
            } else {
                System.arraycopy(whitePoint, 0, xyWhitePoint, 0, 2);
            }
            return xyWhitePoint;
        }

        private static float[] computeXyzMatrix(float[] primaries, float[] whitePoint) {
            float rx = primaries[0];
            float ry = primaries[1];
            float gx = primaries[2];
            float gy = primaries[3];
            float bx = primaries[4];
            float by = primaries[5];
            float wx = whitePoint[0];
            float wy = whitePoint[1];

            float oneRxRy = (1 - rx) / ry;
            float oneGxGy = (1 - gx) / gy;
            float oneBxBy = (1 - bx) / by;
            float oneWxWy = (1 - wx) / wy;

            float rxRy = rx / ry;
            float gxGy = gx / gy;
            float bxBy = bx / by;
            float wxWy = wx / wy;

            float byWeight =
                    ((oneWxWy - oneRxRy) * (gxGy - rxRy)
                            - (wxWy - rxRy) * (oneGxGy - oneRxRy))
                    / ((oneBxBy - oneRxRy) * (gxGy - rxRy)
                            - (bxBy - rxRy) * (oneGxGy - oneRxRy));
            float gyWeight = (wxWy - rxRy - byWeight * (bxBy - rxRy)) / (gxGy - rxRy);
            float ryWeight = 1 - gyWeight - byWeight;

            float ryRy = ryWeight / ry;
            float gyGy = gyWeight / gy;
            float byBy = byWeight / by;

            return new float[] {
                ryRy * rx, ryWeight, ryRy * (1 - rx - ry),
                gyGy * gx, gyWeight, gyGy * (1 - gx - gy),
                byBy * bx, byWeight, byBy * (1 - bx - by)
            };
        }
    }
}
