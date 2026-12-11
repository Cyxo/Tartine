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
import android.graphics.PathMeasure;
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
 * AOSP {@code VectorDrawable}: a viewport-sized tree of {@code <group>},
 * {@code <path>} and {@code <clip-path>} elements. Geometry is parsed once
 * during inflation; drawing maps the viewport onto the current bounds and
 * replays the tree through {@link Canvas}, honoring group transforms,
 * clip paths, trim ranges, stroke caps/joins and a path gradient's shader.
 *
 * <p>The root {@code android:tint}/{@code android:tintMode} applies as a
 * draw-time color filter (AOSP's SRC_IN default), so icons whose artwork is
 * black but tinted white render correctly on a dark menu.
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
    private static final int ATTR_TRIM_START = 0x01010408;
    private static final int ATTR_TRIM_END = 0x01010409;
    private static final int ATTR_TRIM_OFFSET = 0x0101040A;
    private static final int ATTR_STROKE_LINE_CAP = 0x0101040B;
    private static final int ATTR_STROKE_LINE_JOIN = 0x0101040C;
    private static final int ATTR_STROKE_MITER_LIMIT = 0x0101040D;
    private static final int ATTR_STROKE_ALPHA = 0x010104CB;
    private static final int ATTR_FILL_ALPHA = 0x010104CC;
    private static final int ATTR_FILL_TYPE = 0x0101051E;
    private static final int ATTR_TINT = 0x01010121;
    private static final int ATTR_TINT_MODE = 0x010103FB;
    private static final int ATTR_AUTO_MIRRORED = 0x010103EA;
    // <group> transform attributes.
    private static final int ATTR_ROTATION = 0x01010326;
    private static final int ATTR_PIVOT_X = 0x010101B5;
    private static final int ATTR_PIVOT_Y = 0x010101B6;
    private static final int ATTR_SCALE_X = 0x01010324;
    private static final int ATTR_SCALE_Y = 0x01010325;
    private static final int ATTR_TRANSLATE_X = 0x0101045A;
    private static final int ATTR_TRANSLATE_Y = 0x0101045B;

    private static final int[] ROOT_ATTRS = {ATTR_WIDTH, ATTR_HEIGHT,
            ATTR_ALPHA, ATTR_VIEWPORT_WIDTH, ATTR_VIEWPORT_HEIGHT, ATTR_TINT,
            ATTR_TINT_MODE, ATTR_AUTO_MIRRORED};
    private static final int[] PATH_ATTRS = {ATTR_PATH_DATA, ATTR_FILL_COLOR,
            ATTR_STROKE_COLOR, ATTR_STROKE_WIDTH, ATTR_FILL_ALPHA,
            ATTR_STROKE_ALPHA, ATTR_FILL_TYPE, ATTR_TRIM_START, ATTR_TRIM_END,
            ATTR_TRIM_OFFSET, ATTR_STROKE_LINE_CAP, ATTR_STROKE_LINE_JOIN,
            ATTR_STROKE_MITER_LIMIT};
    private static final int[] CLIP_ATTRS = {ATTR_PATH_DATA};
    private static final int[] GROUP_ATTRS = {ATTR_ROTATION, ATTR_PIVOT_X,
            ATTR_PIVOT_Y, ATTR_SCALE_X, ATTR_SCALE_Y, ATTR_TRANSLATE_X,
            ATTR_TRANSLATE_Y};

    private static final int LINE_CAP_BUTT = 0;
    private static final int LINE_CAP_ROUND = 1;
    private static final int LINE_CAP_SQUARE = 2;
    private static final int LINE_JOIN_MITER = 0;
    private static final int LINE_JOIN_ROUND = 1;
    private static final int LINE_JOIN_BEVEL = 2;

    /** A node in the vector tree: a group, a path or a clip path. */
    private abstract static class Node {
        abstract void draw(Canvas canvas, Paint fill, Paint stroke, int alpha,
                int[] state);

        boolean isStateful() {
            return false;
        }
    }

    /** A transformed container; children draw in its coordinate space. */
    private static final class Group extends Node {
        private final List<Node> children = new ArrayList<>();
        private float rotation;
        private float pivotX;
        private float pivotY;
        private float scaleX = 1.0f;
        private float scaleY = 1.0f;
        private float translateX;
        private float translateY;

        @Override
        void draw(Canvas canvas, Paint fill, Paint stroke, int alpha, int[] state) {
            if (rotation == 0.0f && scaleX == 1.0f && scaleY == 1.0f
                    && translateX == 0.0f && translateY == 0.0f) {
                for (Node child : children) {
                    child.draw(canvas, fill, stroke, alpha, state);
                }
                return;
            }
            int save = canvas.save();
            canvas.translate(translateX + pivotX, translateY + pivotY);
            canvas.rotate(rotation);
            canvas.scale(scaleX, scaleY);
            canvas.translate(-pivotX, -pivotY);
            for (Node child : children) {
                child.draw(canvas, fill, stroke, alpha, state);
            }
            canvas.restoreToCount(save);
        }

        @Override
        boolean isStateful() {
            for (Node child : children) {
                if (child.isStateful()) {
                    return true;
                }
            }
            return false;
        }
    }

    /** A clip path: intersects the group's clip for following siblings. */
    private static final class ClipPathNode extends Node {
        private final Path path;

        private ClipPathNode(Path path) {
            this.path = path;
        }

        @Override
        void draw(Canvas canvas, Paint fill, Paint stroke, int alpha, int[] state) {
            canvas.clipPath(path);
        }
    }

    /** One filled/stroked path with its paint state. */
    private static final class PathNode extends Node {
        private final Path path;
        private final Path.FillType fillType;
        private final ComplexColor fillColors;
        private final ComplexColor strokeColors;
        private final Shader fillShader;
        private final Shader strokeShader;
        private final int fillColor;
        private final int strokeColor;
        private final float strokeWidth;
        private final float fillAlpha;
        private final float strokeAlpha;
        private final float trimStart;
        private final float trimEnd;
        private final float trimOffset;
        private final Paint.Cap cap;
        private final Paint.Join join;
        private final float miterLimit;

        private PathNode(Path path, Path.FillType fillType, ComplexColor fillColors,
                ComplexColor strokeColors, int fillColor, int strokeColor,
                float strokeWidth, float fillAlpha, float strokeAlpha,
                float trimStart, float trimEnd, float trimOffset, Paint.Cap cap,
                Paint.Join join, float miterLimit) {
            this.path = path;
            this.fillType = fillType;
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
            this.trimStart = trimStart;
            this.trimEnd = trimEnd;
            this.trimOffset = trimOffset;
            this.cap = cap;
            this.join = join;
            this.miterLimit = miterLimit;
        }

        @Override
        void draw(Canvas canvas, Paint fill, Paint stroke, int alpha, int[] state) {
            Path painted = trimmed();
            drawFill(canvas, fill, painted, alpha, state);
            drawStroke(canvas, stroke, painted, alpha, state);
        }

        private Path trimmed() {
            if (trimStart == 0.0f && trimEnd == 1.0f && trimOffset == 0.0f) {
                return path;
            }
            PathMeasure measure = new PathMeasure(path, false);
            float length = measure.getLength();
            if (length <= 0.0f) {
                return path;
            }
            float start = wrap(trimOffset + trimStart);
            float end = wrap(trimOffset + trimEnd);
            Path result = new Path();
            result.setFillType(fillType);
            if (start <= end) {
                measure.getSegment(start * length, end * length, result, true);
            } else {
                measure.getSegment(start * length, length, result, true);
                measure.getSegment(0.0f, end * length, result, true);
            }
            return result;
        }

        private static float wrap(float fraction) {
            float value = fraction % 1.0f;
            return value < 0.0f ? value + 1.0f : value;
        }

        private void drawFill(Canvas canvas, Paint paint, Path painted, int alpha,
                int[] state) {
            int color = stateColor(fillColors, fillColor, state);
            if (fillShader != null) {
                int applied = combinedAlpha(fillAlpha, alpha);
                if (applied != 0) {
                    paint.setShader(fillShader);
                    paint.setColor(0xFF000000);
                    paint.setAlpha(applied);
                    canvas.drawPath(painted, paint);
                }
                return;
            }
            int value = withAlpha(color, fillAlpha, alpha);
            if ((value >>> 24) != 0) {
                paint.setShader(null);
                paint.setColor(value);
                canvas.drawPath(painted, paint);
            }
        }

        private void drawStroke(Canvas canvas, Paint paint, Path painted, int alpha,
                int[] state) {
            if (strokeWidth <= 0.0f) {
                return;
            }
            int color = stateColor(strokeColors, strokeColor, state);
            int applied = strokeShader != null ? combinedAlpha(strokeAlpha, alpha)
                    : withAlpha(color, strokeAlpha, alpha);
            if (strokeShader != null) {
                if (applied == 0) {
                    return;
                }
                paint.setShader(strokeShader);
                paint.setColor(0xFF000000);
                paint.setAlpha(applied);
            } else {
                if ((applied >>> 24) == 0) {
                    return;
                }
                paint.setShader(null);
                paint.setColor(applied);
            }
            paint.setStrokeWidth(strokeWidth);
            paint.setStrokeCap(cap);
            paint.setStrokeJoin(join);
            paint.setStrokeMiter(miterLimit);
            canvas.drawPath(painted, paint);
        }

        private static int stateColor(ComplexColor colors, int fallback,
                int[] state) {
            if (colors instanceof ColorStateList) {
                return ((ColorStateList) colors).getColorForState(state, fallback);
            }
            return colors == null ? fallback : colors.getDefaultColor();
        }

        @Override
        boolean isStateful() {
            return fillColors != null && fillColors.isStateful()
                    || strokeColors != null && strokeColors.isStateful();
        }
    }

    private Group mRoot = new Group();
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private PorterDuffColorFilter mTintFilter;
    private ColorStateList mTintFilterList;
    private int[] mTintFilterState;
    private PorterDuff.Mode mTintMode = PorterDuff.Mode.SRC_IN;
    private int mWidth = -1;
    private int mHeight = -1;
    private float mViewportWidth;
    private float mViewportHeight;
    private int mAlpha = 255;
    private boolean mAutoMirrored;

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
            Path path = VectorPathParser.parse(data);
            drawable.mRoot.children.add(new PathNode(path,
                    Path.FillType.WINDING, null, null, fillColor, 0, 0.0f,
                    1.0f, 1.0f, 0.0f, 1.0f, 0.0f, Paint.Cap.BUTT,
                    Paint.Join.MITER, 4.0f));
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
        mRoot.draw(canvas, mFillPaint, mStrokePaint, mAlpha, getState());
        canvas.restoreToCount(saveCount);
    }

    /**
     * AOSP draw resolves the user color filter first and otherwise builds a
     * filter from the tint list and tint mode (SRC_IN by default).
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
                    tint.getColorForState(state, 0), mTintMode);
            mTintFilterList = tint;
            mTintFilterState = state == null ? null : state.clone();
        }
        return mTintFilter;
    }

    private static int combinedAlpha(float pathAlpha, int alpha) {
        float opacity = Math.max(0.0f, Math.min(1.0f, pathAlpha));
        return Math.round(opacity * alpha);
    }

    private static int withAlpha(int color, float pathAlpha, int alpha) {
        int combined = combinedAlpha(pathAlpha, alpha);
        int value = Math.round((color >>> 24) * combined / 255.0f);
        return (color & 0x00FFFFFF) | (value << 24);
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
    public boolean isAutoMirrored() {
        return mAutoMirrored;
    }

    @Override
    public void setAutoMirrored(boolean mirrored) {
        mAutoMirrored = mirrored;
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
        return super.isStateful() || tint != null && tint.isStateful()
                || mRoot.isStateful();
    }

    @Override
    protected boolean onStateChange(int[] stateSet) {
        ColorStateList tint = getTintList();
        return tint != null && tint.isStateful() || mRoot.isStateful();
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        mRoot = new Group();
        TypedArray root = obtainAttributes(resources, theme, attrs,
                ROOT_ATTRS);
        try {
            mWidth = root.getDimensionPixelSize(0, mWidth);
            mHeight = root.getDimensionPixelSize(1, mHeight);
            mAlpha = Math.round(root.getFloat(2, 1.0f) * 255.0f);
            mViewportWidth = root.getFloat(3, 0.0f);
            mViewportHeight = root.getFloat(4, 0.0f);
            ColorStateList tint = root.getColorStateList(5);
            if (tint != null) {
                super.setTintList(tint);
            }
            int tintMode = root.getInt(6, -1);
            if (tintMode >= 0) {
                mTintMode = parseTintMode(tintMode);
            }
            mAutoMirrored = root.getBoolean(7, false);
        } finally {
            root.recycle();
        }
        inflateChildren(resources, parser, theme, mRoot);
    }

    /**
     * Parses the children of the current element (the vector root or a
     * {@code <group>}) until its end tag, recursing into nested groups.
     */
    private void inflateChildren(Resources resources, XmlPullParser parser,
            Resources.Theme theme, Group group) {
        int groupDepth = parser.getDepth();
        int event;
        while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG
                    && parser.getDepth() <= groupDepth) {
                break;
            }
            if (event != XmlPullParser.START_TAG) {
                continue;
            }
            String name = parser.getName();
            if ("path".equals(name)) {
                PathNode path = inflatePath(resources, parser, theme);
                if (path != null) {
                    group.children.add(path);
                }
            } else if ("clip-path".equals(name)) {
                Path clip = inflateClip(resources, parser, theme);
                if (clip != null) {
                    group.children.add(new ClipPathNode(clip));
                }
            } else if ("group".equals(name)) {
                Group child = new Group();
                inflateGroup(resources, parser, theme, child);
                inflateChildren(resources, parser, theme, child);
                group.children.add(child);
            }
        }
    }

    /** Reads one {@code <group>} element's transform attributes. */
    private void inflateGroup(Resources resources, XmlPullParser parser,
            Resources.Theme theme, Group group) {
        TypedArray a = obtainAttributes(resources, theme,
                Xml.asAttributeSet(parser), GROUP_ATTRS);
        try {
            group.rotation = a.getFloat(0, 0.0f);
            group.pivotX = a.getFloat(1, 0.0f);
            group.pivotY = a.getFloat(2, 0.0f);
            group.scaleX = a.getFloat(3, 1.0f);
            group.scaleY = a.getFloat(4, 1.0f);
            group.translateX = a.getFloat(5, 0.0f);
            group.translateY = a.getFloat(6, 0.0f);
        } finally {
            a.recycle();
        }
    }

    /** Reads one {@code <clip-path>} element into a path, or null. */
    private Path inflateClip(Resources resources, XmlPullParser parser,
            Resources.Theme theme) {
        TypedArray a = obtainAttributes(resources, theme,
                Xml.asAttributeSet(parser), CLIP_ATTRS);
        try {
            String data = pathData(a, 0, resources);
            return data == null || data.isEmpty() ? null
                    : VectorPathParser.parse(data);
        } finally {
            a.recycle();
        }
    }

    /** Reads one static {@code <path>} child. */
    private PathNode inflatePath(Resources resources, XmlPullParser parser,
            Resources.Theme theme) {
        TypedArray a = obtainAttributes(resources, theme,
                Xml.asAttributeSet(parser), PATH_ATTRS);
        try {
            String data = pathData(a, 0, resources);
            if (data == null || data.isEmpty()) {
                return null;
            }
            Path path = VectorPathParser.parse(data);
            Path.FillType fillType = a.getInt(6, 0) == 1
                    ? Path.FillType.EVEN_ODD : Path.FillType.WINDING;
            path.setFillType(fillType);
            ComplexColor fillColors = a.getComplexColor(1);
            ComplexColor strokeColors = a.getComplexColor(2);
            int fillColor = fillColors != null ? fillColors.getDefaultColor()
                    : a.hasValue(1) ? a.getColor(1, 0) : 0;
            int strokeColor = strokeColors != null
                    ? strokeColors.getDefaultColor()
                    : a.hasValue(2) ? a.getColor(2, 0) : 0;
            return new PathNode(path, fillType, fillColors, strokeColors,
                    fillColor, strokeColor, a.getFloat(3, 0.0f),
                    a.getFloat(4, 1.0f), a.getFloat(5, 1.0f),
                    a.getFloat(7, 0.0f), a.getFloat(8, 1.0f),
                    a.getFloat(9, 0.0f), cap(a.getInt(10, LINE_CAP_BUTT)),
                    join(a.getInt(11, LINE_JOIN_MITER)),
                    a.getFloat(12, 4.0f));
        } finally {
            a.recycle();
        }
    }

    private static String pathData(TypedArray a, int index, Resources resources) {
        int pathDataId = a.getResourceId(index, 0);
        return pathDataId == 0 ? a.getString(index) : resources.getString(pathDataId);
    }

    /** AOSP tintMode enum -> Porter-Duff mode (SRC_IN default). */
    private static PorterDuff.Mode parseTintMode(int mode) {
        switch (mode) {
            case 3:
                return PorterDuff.Mode.SRC_OVER;
            case 5:
                return PorterDuff.Mode.SRC_IN;
            case 9:
                return PorterDuff.Mode.SRC_ATOP;
            case 12:
                return PorterDuff.Mode.ADD;
            case 13:
                return PorterDuff.Mode.MULTIPLY;
            case 14:
                return PorterDuff.Mode.SCREEN;
            case 15:
                return PorterDuff.Mode.OVERLAY;
            default:
                return PorterDuff.Mode.SRC_IN;
        }
    }

    private static Paint.Cap cap(int cap) {
        switch (cap) {
            case LINE_CAP_ROUND:
                return Paint.Cap.ROUND;
            case LINE_CAP_SQUARE:
                return Paint.Cap.SQUARE;
            default:
                return Paint.Cap.BUTT;
        }
    }

    private static Paint.Join join(int join) {
        switch (join) {
            case LINE_JOIN_ROUND:
                return Paint.Join.ROUND;
            case LINE_JOIN_BEVEL:
                return Paint.Join.BEVEL;
            default:
                return Paint.Join.MITER;
        }
    }

    private static TypedArray obtainAttributes(Resources resources,
            Resources.Theme theme, AttributeSet attrs, int[] ids) {
        return theme == null ? resources.obtainAttributes(attrs, ids)
                : theme.obtainStyledAttributes(attrs, ids, 0, 0);
    }
}
