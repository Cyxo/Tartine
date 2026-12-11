package android.content.res;

import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.Xml;
import java.io.IOException;
import java.util.Arrays;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/**
 * AOSP {@code GradientColor}: a complex color defined by a root
 * {@code <gradient>} XML resource, referenced from a vector path's
 * {@code android:fillColor} or {@code android:strokeColor}. The gradient
 * geometry is expressed in the vector's viewport coordinates.
 *
 * <p>The compiled resource is the aapt-extracted {@code <gradient>} element:
 * its attributes select the linear/radial/sweep shader and the color stops
 * come either from {@code start/center/endColor} or from
 * {@code <item android:color android:offset>} children.
 */
public class GradientColor extends ComplexColor {

    /** {@code android.R.styleable.GradientColor} order. */
    private static final int[] GRADIENT_ATTRS = {
            0x0101019D, // startColor
            0x0101020B, // centerColor
            0x0101019E, // endColor
            0x010101A1, // type
            0x010101A4, // gradientRadius
            0x010101A2, // centerX
            0x010101A3, // centerY
            0x01010510, // startX
            0x01010511, // startY
            0x01010512, // endX
            0x01010513, // endY
            0x01010201, // tileMode
    };

    /** {@code android.R.styleable.GradientColorItem} order. */
    private static final int[] ITEM_ATTRS = {
            0x01010514, // offset
            0x010101A5, // color
    };

    private static final int TILE_MODE_CLAMP = 0;
    private static final int TILE_MODE_REPEAT = 1;
    private static final int TILE_MODE_MIRROR = 2;

    private int mGradientType = GradientDrawable.LINEAR_GRADIENT;
    private float mCenterX;
    private float mCenterY;
    private float mStartX;
    private float mStartY;
    private float mEndX;
    private float mEndY;
    private int mStartColor;
    private int mCenterColor;
    private int mEndColor;
    private boolean mHasCenterColor;
    private int mTileMode = TILE_MODE_CLAMP;
    private float mGradientRadius;
    private int[] mItemColors;
    private float[] mItemOffsets;
    private int mDefaultColor;
    private Shader mShader;

    private GradientColor() {
    }

    /**
     * AOSP {@code createFromXml}: advances to the root start tag and inflates
     * the gradient.
     */
    public static GradientColor createFromXml(Resources resources,
            XmlResourceParser parser, Resources.Theme theme)
            throws XmlPullParserException, IOException {
        int type;
        while ((type = parser.next()) != XmlPullParser.START_TAG
                && type != XmlPullParser.END_DOCUMENT) {
            // Seek to the root start tag.
        }
        if (type != XmlPullParser.START_TAG) {
            throw new XmlPullParserException("No start tag found");
        }
        return createFromXmlInner(resources, parser,
                Xml.asAttributeSet(parser), theme);
    }

    /** AOSP {@code createFromXmlInner}: the parser is at the root tag. */
    public static GradientColor createFromXmlInner(Resources resources,
            XmlPullParser parser, AttributeSet attrs, Resources.Theme theme)
            throws XmlPullParserException, IOException {
        String name = parser.getName();
        if (!"gradient".equals(name)) {
            throw new XmlPullParserException(parser.getPositionDescription()
                    + ": invalid gradient color tag " + name);
        }
        GradientColor gradientColor = new GradientColor();
        gradientColor.inflate(resources, parser, attrs, theme);
        return gradientColor;
    }

    private void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme)
            throws XmlPullParserException, IOException {
        TypedArray a = obtainAttributes(resources, theme, attrs,
                GRADIENT_ATTRS);
        try {
            mStartColor = a.getColor(0, mStartColor);
            mHasCenterColor = a.hasValue(1);
            mCenterColor = a.getColor(1, mCenterColor);
            mEndColor = a.getColor(2, mEndColor);
            mGradientType = a.getInt(3, mGradientType);
            mGradientRadius = a.getFloat(4, mGradientRadius);
            mCenterX = a.getFloat(5, mCenterX);
            mCenterY = a.getFloat(6, mCenterY);
            mStartX = a.getFloat(7, mStartX);
            mStartY = a.getFloat(8, mStartY);
            mEndX = a.getFloat(9, mEndX);
            mEndY = a.getFloat(10, mEndY);
            mTileMode = a.getInt(11, mTileMode);
        } finally {
            a.recycle();
        }
        validateXmlContent();
        inflateChildElements(resources, parser, attrs, theme);
        onColorsChange();
    }

    /** Rejects a radial gradient without the radius it cannot paint. */
    private void validateXmlContent() throws XmlPullParserException {
        if (mGradientRadius <= 0 && mGradientType == GradientDrawable.RADIAL_GRADIENT) {
            throw new XmlPullParserException("<gradient> tag requires "
                    + "'gradientRadius' attribute with radial type");
        }
    }

    /** Reads the optional {@code <item android:color android:offset>} stops. */
    private void inflateChildElements(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme)
            throws XmlPullParserException, IOException {
        int innerDepth = parser.getDepth() + 1;
        int type;
        int depth;
        float[] offsets = new float[8];
        int[] colors = new int[8];
        int count = 0;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT
                && ((depth = parser.getDepth()) >= innerDepth
                        || type != XmlPullParser.END_TAG)) {
            if (type != XmlPullParser.START_TAG || depth > innerDepth
                    || !"item".equals(parser.getName())) {
                continue;
            }
            TypedArray a = obtainAttributes(resources, theme,
                    Xml.asAttributeSet(parser), ITEM_ATTRS);
            boolean hasOffset = a.hasValue(0);
            boolean hasColor = a.hasValue(1);
            try {
                if (!hasColor || !hasOffset) {
                    throw new XmlPullParserException(parser.getPositionDescription()
                            + ": <item> tag requires a 'color' attribute and a "
                            + "'offset' attribute!");
                }
                if (count == offsets.length) {
                    offsets = Arrays.copyOf(offsets, count * 2);
                    colors = Arrays.copyOf(colors, count * 2);
                }
                offsets[count] = a.getFloat(0, 0.0f);
                colors[count] = a.getColor(1, 0);
                count++;
            } finally {
                a.recycle();
            }
        }
        if (count > 0) {
            mItemOffsets = Arrays.copyOf(offsets, count);
            mItemColors = Arrays.copyOf(colors, count);
        }
    }

    /**
     * AOSP {@code onColorsChange}: explicit items win over start/center/end
     * colors, then the selected gradient type builds the shader.
     */
    private void onColorsChange() {
        int[] colors;
        float[] offsets;
        if (mItemColors != null) {
            colors = mItemColors.clone();
            offsets = mItemOffsets.clone();
        } else if (mHasCenterColor) {
            colors = new int[] {mStartColor, mCenterColor, mEndColor};
            offsets = new float[] {0.0f, 0.5f, 1.0f};
        } else {
            colors = new int[] {mStartColor, mEndColor};
            offsets = null;
        }
        if (mGradientType == GradientDrawable.LINEAR_GRADIENT) {
            mShader = new LinearGradient(mStartX, mStartY, mEndX, mEndY, colors,
                    offsets, parseTileMode(mTileMode));
        } else if (mGradientType == GradientDrawable.RADIAL_GRADIENT) {
            mShader = new RadialGradient(mCenterX, mCenterY, mGradientRadius,
                    colors, offsets, parseTileMode(mTileMode));
        } else {
            mShader = new SweepGradient(mCenterX, mCenterY, colors, offsets);
        }
        mDefaultColor = colors[0];
    }

    /**
     * AOSP {@code Resources.obtainAttributes(Resources, Theme, AttributeSet,
     * int[])}: resolves {@code ?attr} color references through the caller's
     * theme when one is supplied.
     */
    private static TypedArray obtainAttributes(Resources resources,
            Resources.Theme theme, AttributeSet attrs, int[] ids) {
        return theme == null ? resources.obtainAttributes(attrs, ids)
                : theme.obtainStyledAttributes(attrs, ids, 0, 0);
    }

    private static Shader.TileMode parseTileMode(int tileMode) {
        switch (tileMode) {
            case TILE_MODE_REPEAT:
                return Shader.TileMode.REPEAT;
            case TILE_MODE_MIRROR:
                return Shader.TileMode.MIRROR;
            default:
                return Shader.TileMode.CLAMP;
        }
    }

    /** The shader handed to the vector path's fill or stroke paint. */
    public Shader getShader() {
        return mShader;
    }

    @Override
    public int getDefaultColor() {
        return mDefaultColor;
    }

    @Override
    public boolean isGradient() {
        return true;
    }

    @Override
    public boolean canApplyTheme() {
        return false;
    }

    @Override
    public String toString() {
        return "GradientColor[type=" + mGradientType + "]";
    }
}
