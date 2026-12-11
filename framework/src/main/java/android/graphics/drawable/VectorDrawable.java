package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.ComplexColor;
import android.content.res.GradientColor;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.Xml;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code VectorDrawable}: a viewport-sized collection of filled or
 * stroked paths. Geometry is parsed once during inflation; drawing maps the
 * viewport onto the current bounds and replays it through {@link Canvas}.
 * A path fill or stroke may name a gradient resource, in which case the
 * parsed {@link GradientColor} shader paints it in viewport coordinates.
 * Groups, clipping paths, animations and trim-path animation are not needed
 * by the static widget vectors currently supported by the shell.
 */
public class VectorDrawable extends Drawable {

    private static final int ATTR_WIDTH = 0x01010159;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_ALPHA = 0x0101031F;
    private static final int ATTR_VIEWPORT_WIDTH = 0x01010402;
    private static final int ATTR_VIEWPORT_HEIGHT = 0x01010403;
    private static final int ATTR_FILL_COLOR = 0x01010404;
    private static final int ATTR_PATH_DATA = 0x01010405;
    private static final int ATTR_STROKE_COLOR = 0x01010406;
    private static final int ATTR_STROKE_WIDTH = 0x01010407;
    private static final int ATTR_STROKE_ALPHA = 0x010104CB;
    private static final int ATTR_FILL_ALPHA = 0x010104CC;
    private static final int ATTR_FILL_TYPE = 0x0101051E;

    private static final class VectorPath {
        private final Path path;
        private final ComplexColor fillColors;
        private final ComplexColor strokeColors;
        private final Shader fillShader;
        private final Shader strokeShader;
        private final int fillColor;
        private final int strokeColor;
        private final float strokeWidth;
        private final float fillAlpha;
        private final float strokeAlpha;

        private VectorPath(Path path, ComplexColor fillColors,
                ComplexColor strokeColors, int fillColor, int strokeColor,
                float strokeWidth, float fillAlpha, float strokeAlpha) {
            this.path = path;
            this.fillColors = fillColors;
            this.strokeColors = strokeColors;
            this.fillShader = fillColors instanceof GradientColor
                    ? ((GradientColor) fillColors).getShader() : null;
            this.strokeShader = strokeColors instanceof GradientColor
                    ? ((GradientColor) strokeColors).getShader() : null;
            this.fillColor = fillColor;
            this.strokeColor = strokeColor;
            this.strokeWidth = strokeWidth;
            this.fillAlpha = fillAlpha;
            this.strokeAlpha = strokeAlpha;
        }
    }

    private final List<VectorPath> mPaths = new ArrayList<>();
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private PorterDuffColorFilter mTintFilter;
    private ColorStateList mTintFilterList;
    private int[] mTintFilterState;
    private int mWidth = -1;
    private int mHeight = -1;
    private float mViewportWidth;
    private float mViewportHeight;
    private int mAlpha = 255;

    public VectorDrawable() {
        mStrokePaint.setStyle(Paint.Style.STROKE);
    }

    /**
     * Tartine: builds a static vector when the platform drawable id has no
     * compiled resource entry behind it. The path data and viewport are the
     * AOSP asset's own values; this is the same inflation result an XML
     * {@code <vector>} would produce.
     */
    public static VectorDrawable fromPathData(int width, int height,
            float viewportWidth, float viewportHeight, int fillColor,
            String... pathData) {
        VectorDrawable drawable = new VectorDrawable();
        drawable.mWidth = width;
        drawable.mHeight = height;
        drawable.mViewportWidth = viewportWidth;
        drawable.mViewportHeight = viewportHeight;
        for (String data : pathData) {
            drawable.mPaths.add(new VectorPath(VectorPathParser.parse(data),
                    null, null, fillColor, 0, 0.0f, 1.0f, 1.0f));
        }
        return drawable;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty() || mViewportWidth <= 0.0f
                || mViewportHeight <= 0.0f) {
            return;
        }
        ColorFilter filter = effectiveColorFilter();
        mFillPaint.setColorFilter(filter);
        mStrokePaint.setColorFilter(filter);
        int saveCount = canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / mViewportWidth,
                bounds.height() / mViewportHeight);
        for (VectorPath vector : mPaths) {
            drawFill(canvas, vector);
            drawStroke(canvas, vector);
        }
        canvas.restoreToCount(saveCount);
    }

    /** Paints one path's fill, solid or gradient. */
    private void drawFill(Canvas canvas, VectorPath vector) {
        int color = stateColor(vector.fillColors, vector.fillColor);
        if (vector.fillShader != null) {
            int alpha = combinedAlpha(vector.fillAlpha);
            if (alpha != 0) {
                mFillPaint.setShader(vector.fillShader);
                mFillPaint.setColor(0xFF000000);
                mFillPaint.setAlpha(alpha);
                canvas.drawPath(vector.path, mFillPaint);
            }
            return;
        }
        int fill = withAlpha(color, vector.fillAlpha);
        if ((fill >>> 24) != 0) {
            mFillPaint.setShader(null);
            mFillPaint.setColor(fill);
            canvas.drawPath(vector.path, mFillPaint);
        }
    }

    /** Paints one path's stroke, solid or gradient. */
    private void drawStroke(Canvas canvas, VectorPath vector) {
        if (vector.strokeWidth <= 0.0f) {
            return;
        }
        int color = stateColor(vector.strokeColors, vector.strokeColor);
        if (vector.strokeShader != null) {
            int alpha = combinedAlpha(vector.strokeAlpha);
            if (alpha != 0) {
                mStrokePaint.setShader(vector.strokeShader);
                mStrokePaint.setColor(0xFF000000);
                mStrokePaint.setAlpha(alpha);
                mStrokePaint.setStrokeWidth(vector.strokeWidth);
                canvas.drawPath(vector.path, mStrokePaint);
            }
            return;
        }
        int stroke = withAlpha(color, vector.strokeAlpha);
        if ((stroke >>> 24) != 0) {
            mStrokePaint.setShader(null);
            mStrokePaint.setColor(stroke);
            mStrokePaint.setStrokeWidth(vector.strokeWidth);
            canvas.drawPath(vector.path, mStrokePaint);
        }
    }

    /** Resolves a stateful complex color against the drawable state. */
    private int stateColor(ComplexColor colors, int fallback) {
        if (colors instanceof ColorStateList) {
            return ((ColorStateList) colors).getColorForState(getState(),
                    fallback);
        }
        return colors == null ? fallback : colors.getDefaultColor();
    }

    /**
     * AOSP draw resolves the user color filter first and otherwise builds an
     * SRC_IN filter from the tint list; a shader fill is tinted by the same
     * filter.
     */
    private ColorFilter effectiveColorFilter() {
        ColorFilter user = getColorFilter();
        if (user != null) {
            return user;
        }
        ColorStateList tint = getTintList();
        if (tint == null) {
            return null;
        }
        int[] state = getState();
        if (mTintFilter == null || mTintFilterList != tint
                || !Arrays.equals(mTintFilterState, state)) {
            mTintFilter = new PorterDuffColorFilter(
                    tint.getColorForState(state, 0), PorterDuff.Mode.SRC_IN);
            mTintFilterList = tint;
            mTintFilterState = state == null ? null : state.clone();
        }
        return mTintFilter;
    }

    /** The drawable-wide alpha times one path's own alpha (0..255). */
    private int combinedAlpha(float pathAlpha) {
        float opacity = Math.max(0.0f, Math.min(1.0f, pathAlpha));
        return Math.round(opacity * mAlpha);
    }

    /** Combines the path's own alpha with the drawable-wide alpha. */
    private int withAlpha(int color, float pathAlpha) {
        int alpha = Math.round((color >>> 24) * combinedAlpha(pathAlpha) / 255.0f);
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    @Override
    public int getIntrinsicWidth() {
        return mWidth;
    }

    @Override
    public int getIntrinsicHeight() {
        return mHeight;
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Override
    public void setAlpha(int alpha) {
        mAlpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        super.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public void setTintList(ColorStateList tint) {
        super.setTintList(tint);
        mTintFilter = null;
        mTintFilterList = null;
        mTintFilterState = null;
        invalidateSelf();
    }

    @Override
    public boolean isStateful() {
        ColorStateList tint = getTintList();
        if (super.isStateful() || tint != null && tint.isStateful()) {
            return true;
        }
        for (VectorPath vector : mPaths) {
            if (vector.fillColors != null && vector.fillColors.isStateful()
                    || vector.strokeColors != null
                            && vector.strokeColors.isStateful()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onStateChange(int[] stateSet) {
        ColorStateList tint = getTintList();
        return tint != null && tint.isStateful()
                || hasStatefulPaths();
    }

    private boolean hasStatefulPaths() {
        for (VectorPath vector : mPaths) {
            if (vector.fillColors != null && vector.fillColors.isStateful()
                    || vector.strokeColors != null
                            && vector.strokeColors.isStateful()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        mPaths.clear();
        TypedArray root = obtainAttributes(resources, theme, attrs,
                new int[] {ATTR_WIDTH, ATTR_HEIGHT, ATTR_ALPHA,
                        ATTR_VIEWPORT_WIDTH, ATTR_VIEWPORT_HEIGHT});
        try {
            mWidth = root.getDimensionPixelSize(0, mWidth);
            mHeight = root.getDimensionPixelSize(1, mHeight);
            mAlpha = Math.round(root.getFloat(2, 1.0f) * 255.0f);
            mViewportWidth = root.getFloat(3, 0.0f);
            mViewportHeight = root.getFloat(4, 0.0f);
        } finally {
            root.recycle();
        }

        int rootDepth = parser.getDepth();
        int event;
        while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG
                    && parser.getDepth() <= rootDepth) {
                break;
            }
            if (event == XmlPullParser.START_TAG
                    && "path".equals(parser.getName())) {
                inflatePath(resources, parser, theme);
            }
        }
    }

    /** Reads one static {@code <path>} child. */
    private void inflatePath(Resources resources, XmlPullParser parser,
            Resources.Theme theme) {
        AttributeSet attrs = Xml.asAttributeSet(parser);
        TypedArray a = obtainAttributes(resources, theme, attrs,
                new int[] {ATTR_PATH_DATA, ATTR_FILL_COLOR, ATTR_STROKE_COLOR,
                        ATTR_STROKE_WIDTH, ATTR_FILL_ALPHA, ATTR_STROKE_ALPHA,
                        ATTR_FILL_TYPE});
        try {
            int pathDataId = a.getResourceId(0, 0);
            String pathData = pathDataId == 0 ? a.getString(0)
                    : resources.getString(pathDataId);
            if (pathData == null || pathData.isEmpty()) {
                return;
            }
            Path path = VectorPathParser.parse(pathData);
            if (a.getInt(6, 0) == 1) {
                path.setFillType(Path.FillType.EVEN_ODD);
            }
            ComplexColor fillColors = a.getComplexColor(1);
            ComplexColor strokeColors = a.getComplexColor(2);
            int fillColor = fillColors != null ? fillColors.getDefaultColor()
                    : a.hasValue(1) ? a.getColor(1, 0) : 0;
            int strokeColor = strokeColors != null
                    ? strokeColors.getDefaultColor()
                    : a.hasValue(2) ? a.getColor(2, 0) : 0;
            mPaths.add(new VectorPath(path, fillColors, strokeColors,
                    fillColor, strokeColor, a.getFloat(3, 0.0f),
                    a.getFloat(4, 1.0f), a.getFloat(5, 1.0f)));
        } finally {
            a.recycle();
        }
    }

    private static TypedArray obtainAttributes(Resources resources,
            Resources.Theme theme, AttributeSet attrs, int[] ids) {
        return theme == null ? resources.obtainAttributes(attrs, ids)
                : theme.obtainStyledAttributes(attrs, ids, 0, 0);
    }
}
