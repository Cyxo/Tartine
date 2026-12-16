package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.util.TypedValue;
import java.util.Arrays;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code GradientDrawable}, reduced to the attributes a compiled
 * {@code <shape>} drawable carries: shape, solid color, gradient, corner
 * radii, stroke, padding and explicit size.
 *
 * <p>Linear, radial and sweep gradients create the matching framework shader
 * on each draw (the geometry depends on the current bounds), so the renderer
 * paints the real ramp instead of an approximated solid color.
 */
public class GradientDrawable extends Drawable {

    public static final int LINE = 2;
    public static final int OVAL = 1;
    public static final int RECTANGLE = 0;
    public static final int RING = 3;

    public static final int LINEAR_GRADIENT = 0;
    public static final int RADIAL_GRADIENT = 1;
    public static final int SWEEP_GRADIENT = 2;

    private static final int ATTR_SHAPE = 0x0101019A;
    private static final int ATTR_USE_LEVEL = 0x0101019F;
    private static final int ATTR_COLOR = 0x010101A5;
    private static final int ATTR_RADIUS = 0x010101A8;
    private static final int ATTR_TOP_LEFT_RADIUS = 0x010101A9;
    private static final int ATTR_TOP_RIGHT_RADIUS = 0x010101AA;
    private static final int ATTR_BOTTOM_LEFT_RADIUS = 0x010101AB;
    private static final int ATTR_BOTTOM_RIGHT_RADIUS = 0x010101AC;
    private static final int ATTR_WIDTH = 0x01010159;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_LEFT = 0x010101AD;
    private static final int ATTR_TOP = 0x010101AE;
    private static final int ATTR_RIGHT = 0x010101AF;
    private static final int ATTR_BOTTOM = 0x010101B0;
    private static final int ATTR_START_COLOR = 0x0101019D;
    private static final int ATTR_END_COLOR = 0x0101019E;
    private static final int ATTR_CENTER_COLOR = 0x0101020B;
    private static final int ATTR_ANGLE = 0x010101A0;
    private static final int ATTR_GRADIENT_TYPE = 0x010101A1;
    private static final int ATTR_CENTER_X = 0x010101A2;
    private static final int ATTR_CENTER_Y = 0x010101A3;
    private static final int ATTR_GRADIENT_RADIUS = 0x010101A4;
    private static final int ATTR_OFFSET = 0x01010514;

    /** Radius units, matching AOSP's {@code GradientState}. */
    private static final int RADIUS_TYPE_PIXELS = 0;
    private static final int RADIUS_TYPE_FRACTION = 1;
    private static final int RADIUS_TYPE_FRACTION_PARENT = 2;

    /** AOSP gradient orientations, in the order its angle switch uses. */
    private static final int ORIENTATION_TOP_BOTTOM = 0;
    private static final int ORIENTATION_TR_BL = 1;
    private static final int ORIENTATION_RIGHT_LEFT = 2;
    private static final int ORIENTATION_BR_TL = 3;
    private static final int ORIENTATION_BOTTOM_TOP = 4;
    private static final int ORIENTATION_BL_TR = 5;
    private static final int ORIENTATION_LEFT_RIGHT = 6;
    private static final int ORIENTATION_TL_BR = 7;

    private int mShape = RECTANGLE;
    private int mGradientType = LINEAR_GRADIENT;
    private int mSolidColor;
    private ColorStateList mSolidColors;
    private int mStartColor;
    private int mEndColor;
    private int mCenterColor;
    private boolean mHasCenterColor;
    private int[] mGradientColors;
    private float[] mGradientPositions;
    private boolean mUseLevel;
    private float mGradientRadius = 0.5f;
    private int mGradientRadiusType = RADIUS_TYPE_PIXELS;
    private float mGradientAngle;
    private float mCenterX = 0.5f;
    private float mCenterY = 0.5f;
    private int mAlpha = 255;
    private float mCornerRadius;
    private final float[] mCornerRadii = new float[8];
    private int mStrokeWidth;
    private int mStrokeColor;
    private float mStrokeDashWidth;
    private float mStrokeDashGap;
    private int mWidth = -1;
    private int mHeight = -1;
    private final Rect mPadding = new Rect();
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GradientDrawable() {
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        if (mShape == LINE) {
            drawLine(canvas, bounds);
            return;
        }
        int fill = fillColor();
        boolean rounded = isRounded();
        if (hasGradient()) {
            mFillPaint.setShader(createGradientShader(bounds));
            // AOSP colors the fill paint black so alpha modulation does not
            // double-apply a stop color; the shader supplies the pixels.
            mFillPaint.setColor(0xFF000000);
            mFillPaint.setStyle(Paint.Style.FILL);
            drawShape(canvas, bounds, rounded, mFillPaint);
        } else if ((fill >>> 24) != 0) {
            mFillPaint.setShader(null);
            mFillPaint.setColor(fill);
            mFillPaint.setStyle(Paint.Style.FILL);
            drawShape(canvas, bounds, rounded, mFillPaint);
        }
        if (mStrokeWidth > 0 && (mStrokeColor >>> 24) != 0) {
            mStrokePaint.setColor(mStrokeColor);
            mStrokePaint.setStyle(Paint.Style.STROKE);
            mStrokePaint.setStrokeWidth(mStrokeWidth);
            // AOSP insets the stroked rect by half the stroke width
            // (GradientDrawable.ensureValidRect), so the whole stroke fits
            // inside the drawable bounds. Without it the outer half is clipped
            // and a ring looks cut off at its extremes.
            drawShape(canvas, bounds, rounded, mStrokeWidth / 2.0f,
                    mStrokePaint);
        }
    }

    /** Paints the shape outline with the given paint. */
    private void drawShape(Canvas canvas, Rect bounds, boolean rounded,
            Paint paint) {
        drawShape(canvas, bounds, rounded, 0f, paint);
    }

    private void drawShape(Canvas canvas, Rect bounds, boolean rounded,
            float inset, Paint paint) {
        float left = bounds.left + inset;
        float top = bounds.top + inset;
        float right = bounds.right - inset;
        float bottom = bounds.bottom - inset;
        if (mShape == OVAL || mShape == RING) {
            canvas.drawRoundRect(left, top, right, bottom,
                    (right - left) / 2.0f, (bottom - top) / 2.0f, paint);
        } else if (rounded) {
            drawRounded(canvas, left, top, right, bottom, paint);
        } else {
            canvas.drawRect(left, top, right, bottom, paint);
        }
    }

    private void drawLine(Canvas canvas, Rect bounds) {
        int color = (mStrokeColor >>> 24) != 0 ? mStrokeColor : fillColor();
        float thickness = mStrokeWidth > 0 ? mStrokeWidth : 1.0f;
        if ((color >>> 24) == 0) {
            return;
        }
        mFillPaint.setColor(color);
        mFillPaint.setStyle(Paint.Style.FILL);
        float centerY = (bounds.top + bounds.bottom) / 2.0f;
        canvas.drawRect(bounds.left, centerY - thickness / 2.0f, bounds.right,
                centerY + thickness / 2.0f, mFillPaint);
    }

    private boolean isRounded() {
        if (mCornerRadius > 0) {
            return true;
        }
        for (float radius : mCornerRadii) {
            if (radius > 0) {
                return true;
            }
        }
        return false;
    }

    /** A uniform radius uses the native rrect; per-corner radii need a path. */
    private void drawRounded(Canvas canvas, float left, float top, float right,
            float bottom, Paint paint) {
        float width = right - left;
        float height = bottom - top;
        if (mCornerRadius > 0) {
            float radius = Math.min(mCornerRadius,
                    Math.min(width, height) / 2.0f);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius,
                    paint);
            return;
        }
        Path path = new Path();
        path.addRoundRect(left, top, right, bottom, mCornerRadii,
                Path.Direction.CW);
        canvas.drawPath(path, paint);
    }

    /** Whether a configured two-or-more-stop gradient should paint. */
    private boolean hasGradient() {
        return mGradientColors != null && mGradientColors.length >= 2;
    }

    /**
     * Builds the shader for the current bounds, mirroring AOSP's
     * {@code ensureValidRect}: the linear axis comes from the angle
     * orientation, the radial/sweep center from the normalized center
     * coordinates.
     */
    private Shader createGradientShader(Rect bounds) {
        int[] colors = gradientColors();
        float[] positions = mGradientPositions;
        if (mGradientType == RADIAL_GRADIENT) {
            float centerX = bounds.left + bounds.width() * mCenterX;
            float centerY = bounds.top + bounds.height() * mCenterY;
            float radius = mGradientRadius;
            if (mGradientRadiusType == RADIUS_TYPE_FRACTION) {
                float width = mWidth >= 0 ? mWidth : bounds.width();
                float height = mHeight >= 0 ? mHeight : bounds.height();
                radius *= Math.min(width, height);
            } else if (mGradientRadiusType == RADIUS_TYPE_FRACTION_PARENT) {
                radius *= Math.min(bounds.width(), bounds.height());
            }
            if (mUseLevel) {
                radius *= getLevel() / 10000.0f;
            }
            if (radius <= 0.0f) {
                radius = 0.001f;
            }
            // AOSP ignores explicit positions for a shape radial gradient.
            return new RadialGradient(centerX, centerY, radius, colors, null,
                    Shader.TileMode.CLAMP);
        }
        if (mGradientType == SWEEP_GRADIENT) {
            float centerX = bounds.left + bounds.width() * mCenterX;
            float centerY = bounds.top + bounds.height() * mCenterY;
            if (mUseLevel) {
                colors = levelSweepColors(colors);
                positions = levelSweepPositions(colors.length);
            }
            return new SweepGradient(centerX, centerY, colors, positions);
        }
        return createLinearShader(bounds, colors, positions);
    }

    /** Builds the angle-oriented linear ramp AOSP draws for a shape. */
    private Shader createLinearShader(Rect bounds, int[] colors,
            float[] positions) {
        float level = mUseLevel ? getLevel() / 10000.0f : 1.0f;
        float left = bounds.left;
        float top = bounds.top;
        float right = bounds.right;
        float bottom = bounds.bottom;
        float x0;
        float y0;
        float x1;
        float y1;
        switch (orientation()) {
            case ORIENTATION_LEFT_RIGHT:
                x0 = left;
                y0 = top;
                x1 = level * right;
                y1 = y0;
                break;
            case ORIENTATION_BL_TR:
                x0 = left;
                y0 = bottom;
                x1 = level * right;
                y1 = top;
                break;
            case ORIENTATION_BOTTOM_TOP:
                x0 = left;
                y0 = bottom;
                x1 = x0;
                y1 = level * top;
                break;
            case ORIENTATION_BR_TL:
                x0 = right;
                y0 = bottom;
                x1 = level * left;
                y1 = top;
                break;
            case ORIENTATION_RIGHT_LEFT:
                x0 = right;
                y0 = top;
                x1 = level * left;
                y1 = y0;
                break;
            case ORIENTATION_TR_BL:
                x0 = right;
                y0 = top;
                x1 = level * left;
                y1 = bottom;
                break;
            case ORIENTATION_TL_BR:
                x0 = left;
                y0 = top;
                x1 = level * right;
                y1 = bottom;
                break;
            default: // ORIENTATION_TOP_BOTTOM
                x0 = left;
                y0 = top;
                x1 = x0;
                y1 = level * bottom;
                break;
        }
        return new LinearGradient(x0, y0, x1, y1, colors, positions,
                Shader.TileMode.CLAMP);
    }

    /** Maps the stored angle to AOSP's orientation buckets. */
    private int orientation() {
        int angle = ((int) mGradientAngle % 360 + 360) % 360;
        switch (angle) {
            case 0:
                return ORIENTATION_LEFT_RIGHT;
            case 45:
                return ORIENTATION_BL_TR;
            case 90:
                return ORIENTATION_BOTTOM_TOP;
            case 135:
                return ORIENTATION_BR_TL;
            case 180:
                return ORIENTATION_RIGHT_LEFT;
            case 225:
                return ORIENTATION_TR_BL;
            case 315:
                return ORIENTATION_TL_BR;
            default:
                return ORIENTATION_TOP_BOTTOM;
        }
    }

    /** The configured stops with the drawable alpha folded into each one. */
    private int[] gradientColors() {
        int[] colors = mGradientColors.clone();
        if (mAlpha != 255) {
            for (int i = 0; i < colors.length; i++) {
                int alpha = (colors[i] >>> 24) * mAlpha / 255;
                colors[i] = (colors[i] & 0x00FFFFFF) | (alpha << 24);
            }
        }
        return colors;
    }

    /** AOSP sweep useLevel: duplicate the last stop so the level gap is solid. */
    private int[] levelSweepColors(int[] colors) {
        int[] leveled = Arrays.copyOf(colors, colors.length + 1);
        leveled[colors.length] = colors[colors.length - 1];
        return leveled;
    }

    /** AOSP sweep useLevel: compress the stop offsets by the level. */
    private float[] levelSweepPositions(int length) {
        int stops = length - 1;
        float fraction = 1.0f / (stops - 1);
        float level = getLevel() / 10000.0f;
        float[] positions = new float[length];
        for (int i = 0; i < stops; i++) {
            positions[i] = i * fraction * level;
        }
        positions[stops] = 1.0f;
        return positions;
    }

    private int fillColor() {
        int base = mSolidColors != null
                ? mSolidColors.getColorForState(getState(), mSolidColor)
                : mSolidColor;
        if (getTintList() != null) {
            return getTintList().getColorForState(getState(), base);
        }
        if ((base >>> 24) == 0 && mStartColor != 0) {
            return mStartColor;
        }
        return base;
    }

    @Override
    public int getAlpha() {
        return fillColor() >>> 24;
    }

    @Override
    public void setAlpha(int alpha) {
        mAlpha = alpha & 0xFF;
        int color = fillColor();
        mSolidColor = (color & 0x00FFFFFF) | (mAlpha << 24);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        super.setColorFilter(colorFilter);
        mFillPaint.setColorFilter(colorFilter);
        mStrokePaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        int alpha = fillColor() >>> 24;
        if (alpha == 255) {
            return PixelFormat.OPAQUE;
        }
        if (alpha == 0) {
            return PixelFormat.TRANSPARENT;
        }
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public boolean getPadding(Rect padding) {
        padding.set(mPadding);
        return !mPadding.isEmpty();
    }

    @Override
    public int getIntrinsicWidth() {
        return mWidth;
    }

    @Override
    public int getIntrinsicHeight() {
        return mHeight;
    }

    public int getShape() {
        return mShape;
    }

    public void setShape(int shape) {
        mShape = shape;
        invalidateSelf();
    }

    public void setColor(int argb) {
        mSolidColor = argb;
        mSolidColors = null;
        invalidateSelf();
    }

    public void setColor(ColorStateList colorStateList) {
        mSolidColors = colorStateList;
        mSolidColor = colorStateList == null ? 0
                : colorStateList.getDefaultColor();
        invalidateSelf();
    }

    public ColorStateList getColor() {
        return mSolidColors;
    }

    public void setCornerRadius(float radius) {
        mCornerRadius = Math.max(0.0f, radius);
        Arrays.fill(mCornerRadii, 0.0f);
        invalidateSelf();
    }

    public float getCornerRadius() {
        return mCornerRadius;
    }

    public void setCornerRadii(float[] radii) {
        if (radii == null) {
            Arrays.fill(mCornerRadii, 0.0f);
            mCornerRadius = 0.0f;
        } else {
            System.arraycopy(radii, 0, mCornerRadii, 0,
                    Math.min(radii.length, mCornerRadii.length));
        }
        invalidateSelf();
    }

    public float[] getCornerRadii() {
        return mCornerRadii.clone();
    }

    public void setStroke(int width, int color) {
        mStrokeWidth = width;
        mStrokeColor = color;
        invalidateSelf();
    }

    public void setStroke(int width, int color, float dashWidth,
            float dashGap) {
        setStroke(width, color);
        mStrokeDashWidth = dashWidth;
        mStrokeDashGap = dashGap;
    }

    public void setStroke(int width, ColorStateList colorStateList) {
        setStroke(width, colorStateList == null ? 0
                : colorStateList.getDefaultColor());
    }

    public int getStrokeWidth() {
        return mStrokeWidth;
    }

    public ColorStateList getStrokeColor() {
        return ColorStateList.valueOf(mStrokeColor);
    }

    public void setSize(int width, int height) {
        mWidth = width;
        mHeight = height;
    }

    public void setGradientType(int gradient) {
        mGradientType = gradient;
        invalidateSelf();
    }

    public int getGradientType() {
        return mGradientType;
    }

    public void setGradientRadius(float gradientRadius) {
        mGradientRadius = gradientRadius;
        invalidateSelf();
    }

    public void setGradientCenter(float x, float y) {
        mCenterX = x;
        mCenterY = y;
        invalidateSelf();
    }

    public void setUseLevel(boolean useLevel) {
        mUseLevel = useLevel;
        invalidateSelf();
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        android.content.res.TypedArray root = resources.obtainAttributes(attrs,
                new int[] {ATTR_SHAPE, ATTR_USE_LEVEL, ATTR_WIDTH, ATTR_HEIGHT,
                        ATTR_COLOR});
        try {
            mShape = root.getInt(0, mShape);
            mUseLevel = root.getBoolean(1, mUseLevel);
            int width = root.getDimensionPixelSize(2, -1);
            int height = root.getDimensionPixelSize(3, -1);
            if (width >= 0) {
                mWidth = width;
            }
            if (height >= 0) {
                mHeight = height;
            }
            int color = root.getColor(4, 0);
            if (color != 0) {
                mSolidColor = color;
            }
        } finally {
            root.recycle();
        }
        final int rootDepth = parser.getDepth();
        int type;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (type == XmlPullParser.END_TAG
                    && parser.getDepth() == rootDepth) {
                break;
            }
            if (type != XmlPullParser.START_TAG) {
                continue;
            }
            String tag = parser.getName();
            AttributeSet childAttrs = parser instanceof AttributeSet
                    ? (AttributeSet) parser : null;
            inflateChild(resources, theme, tag, childAttrs);
        }
    }

    private void inflateChild(Resources resources, Resources.Theme theme,
            String tag, AttributeSet attrs) {
        if ("solid".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_COLOR});
            try {
                mSolidColor = a.getColor(0, mSolidColor);
                mSolidColors = a.getColorStateList(0);
            } finally {
                a.recycle();
            }
        } else if ("corners".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_RADIUS, ATTR_TOP_LEFT_RADIUS,
                            ATTR_TOP_RIGHT_RADIUS, ATTR_BOTTOM_LEFT_RADIUS,
                            ATTR_BOTTOM_RIGHT_RADIUS});
            try {
                float radius = a.getDimension(0, 0.0f);
                if (radius > 0) {
                    mCornerRadius = radius;
                }
                float topLeft = a.getDimension(1, radius);
                float topRight = a.getDimension(2, radius);
                float bottomLeft = a.getDimension(3, radius);
                float bottomRight = a.getDimension(4, radius);
                mCornerRadii[0] = topLeft;
                mCornerRadii[1] = topLeft;
                mCornerRadii[2] = topRight;
                mCornerRadii[3] = topRight;
                mCornerRadii[4] = bottomRight;
                mCornerRadii[5] = bottomRight;
                mCornerRadii[6] = bottomLeft;
                mCornerRadii[7] = bottomLeft;
            } finally {
                a.recycle();
            }
        } else if ("stroke".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_WIDTH, ATTR_COLOR});
            try {
                mStrokeWidth = a.getDimensionPixelSize(0, mStrokeWidth);
                mStrokeColor = a.getColor(1, mStrokeColor);
            } finally {
                a.recycle();
            }
        } else if ("padding".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_LEFT, ATTR_TOP, ATTR_RIGHT,
                            ATTR_BOTTOM});
            try {
                mPadding.left = a.getDimensionPixelSize(0, 0);
                mPadding.top = a.getDimensionPixelSize(1, 0);
                mPadding.right = a.getDimensionPixelSize(2, 0);
                mPadding.bottom = a.getDimensionPixelSize(3, 0);
            } finally {
                a.recycle();
            }
        } else if ("size".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_WIDTH, ATTR_HEIGHT});
            try {
                mWidth = a.getDimensionPixelSize(0, mWidth);
                mHeight = a.getDimensionPixelSize(1, mHeight);
            } finally {
                a.recycle();
            }
        } else if ("gradient".equals(tag)) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_START_COLOR, ATTR_END_COLOR,
                            ATTR_CENTER_COLOR, ATTR_ANGLE, ATTR_GRADIENT_TYPE,
                            ATTR_GRADIENT_RADIUS, ATTR_CENTER_X, ATTR_CENTER_Y,
                            ATTR_USE_LEVEL});
            try {
                mStartColor = a.getColor(0, mStartColor);
                mEndColor = a.getColor(1, mEndColor);
                mCenterColor = a.getColor(2, 0);
                mHasCenterColor = a.hasValue(2);
                int angle = (int) a.getFloat(3, mGradientAngle);
                mGradientAngle = ((angle % 360) + 360) % 360;
                mGradientType = a.getInt(4, mGradientType);
                mCenterX = getFloatOrFraction(a, 6, mCenterX);
                mCenterY = getFloatOrFraction(a, 7, mCenterY);
                readGradientRadius(resources, a);
                mUseLevel = a.getBoolean(8, mUseLevel);
                if (mHasCenterColor) {
                    mGradientColors = new int[] {mStartColor, mCenterColor,
                            mEndColor};
                    float middle = mCenterX != 0.5f ? mCenterX : mCenterY;
                    mGradientPositions = new float[] {0.0f, middle, 1.0f};
                } else {
                    mGradientColors = new int[] {mStartColor, mEndColor};
                    mGradientPositions = null;
                }
            } finally {
                a.recycle();
            }
        }
    }

    /** AOSP center attributes accept a float or a fraction of the bounds. */
    private static float getFloatOrFraction(
            android.content.res.TypedArray a, int index, float defaultValue) {
        TypedValue value = a.peekValue(index);
        if (value == null) {
            return defaultValue;
        }
        return value.type == TypedValue.TYPE_FRACTION
                ? value.getFraction(1.0f, 1.0f) : value.getFloat();
    }

    /** Reads the gradient radius, preserving whether it is pixels or a fraction. */
    private void readGradientRadius(Resources resources,
            android.content.res.TypedArray a) {
        TypedValue value = a.peekValue(5);
        if (value == null) {
            return;
        }
        if (value.type == TypedValue.TYPE_FRACTION) {
            mGradientRadius = value.getFraction(1.0f, 1.0f);
            mGradientRadiusType = value.getComplexUnit()
                    == TypedValue.COMPLEX_UNIT_FRACTION_PARENT
                    ? RADIUS_TYPE_FRACTION_PARENT : RADIUS_TYPE_FRACTION;
        } else if (value.type == TypedValue.TYPE_DIMENSION) {
            mGradientRadius = value.getDimension(resources.getDisplayMetrics());
            mGradientRadiusType = RADIUS_TYPE_PIXELS;
        } else {
            mGradientRadius = value.getFloat();
            mGradientRadiusType = RADIUS_TYPE_PIXELS;
        }
    }
}
