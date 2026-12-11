package android.content.res;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.StateSet;
import android.util.TypedValue;
import android.util.Xml;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;

/**
 * Tartine: a color that varies by view state, mirroring AOSP
 * {@code android.content.res.ColorStateList}. The desktop shell resolves
 * {@code <selector>} resources through {@link #createFromXml}; callers that
 * only need one color (the common case for enabled views) get the selector's
 * default item.
 */
public class ColorStateList extends ComplexColor implements Parcelable {

    /** {@code android.R.attr.color}. */
    private static final int ATTR_COLOR = 0x010100d0;
    /** {@code android.R.attr.alpha}. */
    private static final int ATTR_ALPHA = 0x0101031f;

    public static Parcelable.Creator CREATOR;

    private final int[][] mStateSpecs;
    private final int[] mColors;
    private final int mDefaultColor;

    /**
     * AOSP {@code ColorStateList(int[][], int[])} /
     * {@code onColorsChanged}: the default color is the first entry, then the
     * last entry with an empty (match-any) state spec wins, so a trailing
     * bare {@code <item android:color=.../>} is the default.
     */
    public ColorStateList(int[][] states, int[] colors) {
        mStateSpecs = states;
        mColors = colors;
        mDefaultColor = defaultColorOf(states, colors);
    }

    private static int defaultColorOf(int[][] states, int[] colors) {
        if (colors == null || colors.length == 0) {
            return 0;
        }
        int defaultColor = colors[0];
        for (int i = colors.length - 1; i > 0; i--) {
            if (i < states.length
                    && (states[i] == null || states[i].length == 0)) {
                defaultColor = colors[i];
                break;
            }
        }
        return defaultColor;
    }

    public static ColorStateList createFromXml(Resources resources, XmlPullParser parser) {
        return createFromXml(resources, parser, null);
    }

    /**
     * AOSP {@code ColorStateList.createFromXml}: reads a {@code <selector>}
     * of {@code <item android:state_*=... android:color=... android:alpha=...>}
     * entries, keeping each item's state spec so
     * {@link #getColorForState(int[], int)} picks the right entry. Color and
     * alpha references resolve through the installed app's table; an
     * {@code android:color="?attr/..."} theme reference resolves against the
     * caller's theme, which is what Material's {@code ?colorOnSurface}-style
     * text colors rely on.
     */
    public static ColorStateList createFromXml(Resources resources, XmlPullParser parser,
            Resources.Theme theme) {
        int event = parser.getEventType();
        while (event != XmlPullParser.START_TAG
                && event != XmlPullParser.END_DOCUMENT) {
            event = parser.next();
        }
        if (event == XmlPullParser.END_DOCUMENT) {
            return valueOf(0);
        }
        int outerDepth = parser.getDepth();
        List<int[]> states = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG
                    && parser.getDepth() <= outerDepth) {
                break;
            }
            if (event != XmlPullParser.START_TAG
                    || !"item".equals(parser.getName())) {
                continue;
            }
            int color = resolveColor(resources, parser, theme);
            float alpha = resolveAlpha(resources, parser);
            if (alpha != 1.0f) {
                // AOSP modulateColor multiplies the base alpha channel.
                int baseAlpha = color >>> 24;
                int channel = Math.max(0, Math.min(255,
                        (int) (baseAlpha * alpha + 0.5f)));
                color = (color & 0x00FFFFFF) | (channel << 24);
            }
            states.add(resolveStates(parser));
            colors.add(color);
        }
        if (colors.isEmpty()) {
            return valueOf(0);
        }
        int[] resolved = new int[colors.size()];
        for (int i = 0; i < resolved.length; i++) {
            resolved[i] = colors.get(i);
        }
        return new ColorStateList(states.toArray(new int[0][]), resolved);
    }

    /**
     * The {@code android:state_*} spec of one {@code <item>}: a positive id
     * for {@code true}, its negation for {@code false}, matching how
     * {@code View.getDrawableState} publishes states.
     */
    private static int[] resolveStates(XmlPullParser parser) {
        if (!(parser instanceof AttributeSet attrs)) {
            return StateSet.WILD_CARD;
        }
        int[] spec = new int[attrs.getAttributeCount()];
        int count = 0;
        for (int i = 0; i < attrs.getAttributeCount(); i++) {
            int attr = attrs.getAttributeNameResource(i);
            if (isStateAttribute(attr)) {
                spec[count++] = attrs.getAttributeBooleanValue(i, false)
                        ? attr : -attr;
            }
        }
        return StateSet.trimStateSet(spec, count);
    }

    /** AOSP's {@code android.R.attr.state_*} set used by selectors. */
    private static boolean isStateAttribute(int attr) {
        return attr == StateSet.STATE_FOCUSED
                || attr == StateSet.STATE_WINDOW_FOCUSED
                || attr == StateSet.STATE_ENABLED
                || attr == StateSet.STATE_CHECKABLE
                || attr == StateSet.STATE_CHECKED
                || attr == StateSet.STATE_SELECTED
                || attr == StateSet.STATE_ACTIVATED
                || attr == StateSet.STATE_HOVERED
                || attr == StateSet.STATE_DRAG_CAN_ACCEPT
                || attr == StateSet.STATE_DRAG_HOVERED
                || attr == StateSet.STATE_PRESSED;
    }

    /** Reads an item's {@code android:color}, following references. */
    private static int resolveColor(Resources resources, XmlPullParser parser,
            Resources.Theme theme) {
        AttributeSet attrs = Xml.asAttributeSet(parser);
        for (int i = 0; i < attrs.getAttributeCount(); i++) {
            if (!"color".equals(attrs.getAttributeName(i))) {
                continue;
            }
            int resId = attrs.getAttributeResourceValue(i, 0);
            if (resId != 0) {
                return resources.getColor(resId, theme);
            }
            if (attrs instanceof XmlResourceParserImpl xml) {
                int type = xml.attributeValueType(i);
                if (type == TypedValue.TYPE_ATTRIBUTE) {
                    return theme == null ? 0
                            : resolveThemeColor(resources, theme,
                                    xml.attributeValueData(i));
                }
                // A compiled #rgb/#argb literal is a color-int Res_value, not
                // text; only an inner-string value reaches the textual branch.
                if (type >= TypedValue.TYPE_FIRST_COLOR_INT
                        && type <= TypedValue.TYPE_LAST_COLOR_INT) {
                    return xml.attributeValueData(i);
                }
            }
            String text = attrs.getAttributeValue(i);
            if (text != null && text.startsWith("#")) {
                return Resources.parseColorText(text);
            }
        }
        return 0;
    }

    /** Resolves a {@code ?attr} color against the caller's theme. */
    static int resolveThemeColor(Resources resources, Resources.Theme theme,
            int attrId) {
        TypedValue value = new TypedValue();
        if (!theme.resolveAttribute(attrId, value, true)) {
            return 0;
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data;
        }
        if (value.resourceId != 0) {
            return resources.getColor(value.resourceId, theme);
        }
        if (value.type == TypedValue.TYPE_STRING && value.string != null) {
            return Resources.parseColorText(value.string.toString());
        }
        return value.data;
    }

    /** Reads an item's {@code android:alpha} (a float or dimen reference). */
    private static float resolveAlpha(Resources resources, XmlPullParser parser) {
        AttributeSet attrs = Xml.asAttributeSet(parser);
        for (int i = 0; i < attrs.getAttributeCount(); i++) {
            if (!"alpha".equals(attrs.getAttributeName(i))) {
                continue;
            }
            int resId = attrs.getAttributeResourceValue(i, 0);
            if (resId != 0) {
                return resolveFloat(resources, resId, 1.0f);
            }
            // A compiled inline alpha is a float Res_value; getAttributeValue
            // would stringify its bit pattern.
            float inline = attrs.getAttributeFloatValue(i, Float.NaN);
            if (!Float.isNaN(inline)) {
                return inline;
            }
            String text = attrs.getAttributeValue(i);
            if (text != null) {
                try {
                    return Float.parseFloat(text);
                } catch (NumberFormatException ignored) {
                    return 1.0f;
                }
            }
        }
        return 1.0f;
    }

    /** Resolves a float-valued resource (type float, int or dimension). */
    private static float resolveFloat(Resources resources, int resId,
            float defaultValue) {
        TypedValue value = new TypedValue();
        try {
            resources.getValue(resId, value, true);
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_FLOAT) {
            return Float.intBitsToFloat(value.data);
        }
        if (value.type == TypedValue.TYPE_DIMENSION
                || value.type == TypedValue.TYPE_FRACTION) {
            return TypedValue.complexToFloat(value.data);
        }
        if (value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT) {
            return value.data;
        }
        return defaultValue;
    }

    public int describeContents() {
        return 0;
    }

    public int getChangingConfigurations() {
        return 0;
    }

    public int getColorForState(int[] stateSet, int defaultColor) {
        if (mColors == null || mColors.length == 0) {
            return defaultColor;
        }
        if (mStateSpecs != null) {
            for (int i = 0; i < mStateSpecs.length && i < mColors.length; i++) {
                if (StateSet.stateSetMatches(mStateSpecs[i], stateSet)) {
                    return mColors[i];
                }
            }
        }
        return defaultColor;
    }

    public int getDefaultColor() {
        return mDefaultColor;
    }

    public boolean isOpaque() {
        if (mColors == null || mColors.length == 0) {
            return true;
        }
        for (int color : mColors) {
            if ((color >>> 24) != 0xFF) {
                return false;
            }
        }
        return true;
    }

    /**
     * AOSP {@code isStateful}: only the first spec matters — a trailing
     * match-any item does not make the list stateful.
     */
    public boolean isStateful() {
        return mStateSpecs != null && mStateSpecs.length >= 1
                && mStateSpecs[0].length > 0;
    }

    /**
     * The shell resolves {@code ?attr} color references through the caller's
     * theme while inflating, so a list never keeps unresolved theme attrs.
     */
    @Override
    public boolean canApplyTheme() {
        return false;
    }

    public String toString() {
        return "ColorStateList{color=0x" + Integer.toHexString(mDefaultColor) + "}";
    }

    /** AOSP valueOf(int): a single-color, non-stateful list. */
    public static ColorStateList valueOf(int color) {
        return new ColorStateList(new int[][] {new int[0]}, new int[] {color});
    }

    public ColorStateList withAlpha(int alpha) {
        if (mColors == null) {
            return valueOf((alpha << 24));
        }
        int[] colors = new int[mColors.length];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = (mColors[i] & 0x00FFFFFF) | (alpha << 24);
        }
        return new ColorStateList(mStateSpecs, colors);
    }

    public ColorStateList withLStar(float lStar) {
        return this;
    }

    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(mDefaultColor);
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public ColorStateList() {
        this(new int[][] {new int[0]}, new int[] {0});
    }
}
