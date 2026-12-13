package android.content.res;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import tartine.fw.ResValue;

/**
 * Tartine: a view of styled attribute values, mirroring AOSP
 * {@code android.content.res.TypedArray}. Built by
 * {@link Resources.Theme#obtainStyledAttributes} from either an element's
 * attributes or a style/theme, one entry per requested attribute id; the
 * index list keeps only the entries that resolved, and {@code hasValue}
 * reports whether the attribute was defined anywhere in the lookup chain.
 */
public class TypedArray implements AutoCloseable {

    private final Resources mResources;
    private final Resources.Theme mTheme;
    private final int[] mAttrIds;
    private final ResValue[] mValues;
    /**
     * Styleable positions that resolved to a value, in attribute order.
     * AOSP fills the same list in {@code mIndices} while applying the style:
     * {@code getIndexCount} is the number of <em>present</em> attributes and
     * {@code getIndex(at)} maps back to the styleable slot (a layout that
     * sets three of a widget's fifty attributes reports three).
     */
    private final int[] mPresent;

    TypedArray(Resources resources, Resources.Theme theme, int[] attrIds,
            ResValue[] values) {
        mResources = resources;
        mTheme = theme;
        mAttrIds = attrIds;
        mValues = values;
        int count = 0;
        for (ResValue value : values) {
            if (value != null) {
                count++;
            }
        }
        mPresent = new int[count];
        int at = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] != null) {
                mPresent[at++] = i;
            }
        }
    }

    private ResValue valueAt(int index) {
        if (index < 0 || index >= mValues.length) {
            throw new IndexOutOfBoundsException("index " + index);
        }
        return mValues[index];
    }

    public void close() {
        // values are plain host records; nothing to release
    }

    public void recycle() {
        // values are plain host records; nothing to release
    }

    public int length() {
        return mValues.length;
    }

    public int getIndex(int at) {
        return mPresent[at];
    }

    public int getIndexCount() {
        return mPresent.length;
    }

    /**
     * AOSP {@code TypedArray#hasValue}: true when the attribute carries a
     * value whose type is not {@code TYPE_NULL}. An explicit {@code @empty}
     * compiles to {@code TYPE_NULL}/{@code DATA_NULL_EMPTY}, so it is
     * <em>present</em> but has no value; callers that must tell "explicitly
     * emptied" apart from "unset" use {@link #hasValueOrEmpty}. Material's
     * {@code MaterialButtonHelper} relies on exactly this distinction: its
     * style sets {@code android:background="@empty"} to signal "let me own the
     * background", which must not read as an app-supplied background.
     */
    public boolean hasValue(int at) {
        ResValue value = valueAt(at);
        return value != null && value.type != TypedValue.TYPE_NULL;
    }

    /**
     * AOSP {@code TypedArray#hasValueOrEmpty}: like {@link #hasValue} but also
     * true for an explicit {@code @empty} ({@code TYPE_NULL} with
     * {@code DATA_NULL_EMPTY}).
     */
    public boolean hasValueOrEmpty(int at) {
        ResValue value = valueAt(at);
        return value != null && (value.type != TypedValue.TYPE_NULL
                || value.data == TypedValue.DATA_NULL_EMPTY);
    }

    public int getType(int at) {
        ResValue value = valueAt(at);
        return value == null ? TypedValue.TYPE_NULL : value.type;
    }

    public TypedValue peekValue(int at) {
        ResValue value = valueAt(at);
        return value == null ? null : toTypedValue(value);
    }

    public boolean getValue(int at, TypedValue out) {
        ResValue value = valueAt(at);
        if (value == null) {
            return false;
        }
        out.setTo(toTypedValue(resolveColorReference(value)));
        return true;
    }

    /**
     * A reference to a flat color resolves to its final ARGB value here, the
     * way AOSP's typed array presents it to color/vector readers. A reference
     * to a selector/gradient XML (or any non-color resource) stays a reference
     * so callers can still load it by id.
     */
    private ResValue resolveColorReference(ResValue value) {
        if (value.type != TypedValue.TYPE_REFERENCE || value.data == 0
                || mResources == null) {
            return value;
        }
        ResValue resolved = mResources.resolveHostValue(value.data);
        if (resolved != null
                && resolved.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && resolved.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return resolved;
        }
        return value;
    }

    private static TypedValue toTypedValue(ResValue value) {
        TypedValue out = new TypedValue();
        out.type = value.type;
        out.data = value.data;
        out.string = value.string;
        out.resourceId = value.sourceId;
        return out;
    }

    public boolean getBoolean(int at, boolean defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_INT_BOOLEAN) {
            return value.data != 0;
        }
        return coerce(value, defaultValue ? "true" : "false").equals("true");
    }

    public int getInt(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT) {
            return value.data;
        }
        try {
            return Integer.parseInt(coerce(value, ""));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public int getInteger(int at, int defaultValue) {
        return getInt(at, defaultValue);
    }

    public float getFloat(int at, float defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_FLOAT) {
            return Float.intBitsToFloat(value.data);
        }
        if (value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT) {
            return value.data;
        }
        try {
            return Float.parseFloat(coerce(value, ""));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public String getString(int at) {
        ResValue value = valueAt(at);
        if (value == null) {
            return null;
        }
        if (value.type == TypedValue.TYPE_STRING) {
            return value.string;
        }
        // XML references are resolved by AssetManager before AOSP exposes
        // the styled value. The host retains the reference so getResourceId
        // can report it, so string readers follow it explicitly here (for
        // example CoordinatorLayout's @string/bottom_sheet_behavior).
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getString(value.data);
        }
        return TypedValue.coerceToString(value.type, value.data);
    }

    public CharSequence getText(int at) {
        return getString(at);
    }

    public CharSequence[] getTextArray(int at) {
        return null;
    }

    public String getNonResourceString(int at) {
        ResValue value = valueAt(at);
        return value != null && value.type != TypedValue.TYPE_REFERENCE
                ? getString(at) : null;
    }

    public String getPositionDescription() {
        return "TypedArray";
    }

    public int getResourceId(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_REFERENCE) {
            return value.data;
        }
        // AOSP resolves a ?attr/... value through the theme and reports the
        // referenced resource, which is how textAppearance="?attr/foo" and
        // drawable/color attributes read their style or asset.
        if (value.type == TypedValue.TYPE_ATTRIBUTE) {
            if (mTheme != null) {
                TypedValue resolved = new TypedValue();
                if (mTheme.resolveAttribute(value.data, resolved, true)) {
                    if (resolved.resourceId != 0) {
                        return resolved.resourceId;
                    }
                    if (resolved.type == TypedValue.TYPE_REFERENCE) {
                        return resolved.data;
                    }
                }
            }
            return defaultValue;
        }
        return value.sourceId != 0 ? value.sourceId : defaultValue;
    }

    public int getSourceResourceId(int at, int defaultValue) {
        return defaultValue;
    }

    public Resources getResources() {
        return mResources;
    }

    public int getChangingConfigurations() {
        return 0;
    }

    public int getColor(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data;
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE && mResources != null
                && mTheme != null) {
            return ColorStateList.resolveThemeColor(mResources, mTheme,
                    value.data);
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getColor(value.data, mTheme);
        }
        if (value.type == TypedValue.TYPE_STRING && value.string != null) {
            if (value.string.startsWith("#")) {
                return Resources.parseColorText(value.string);
            }
            if (value.string.endsWith(".xml") && value.sourceId != 0
                    && mResources != null) {
                return mResources.getColor(value.sourceId, mTheme);
            }
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_NULL) {
            return defaultValue;
        }
        return value.data;
    }

    /**
     * AOSP {@code TypedArray#getComplexColor}: resolves an inline color, a
     * color/list reference, or a {@code <selector>}/{@code <gradient>} XML
     * resource into its complex-color model. Vector path fills and strokes
     * use this to reach a gradient's shader; callers that only need an ARGB
     * value keep using {@link #getColor(int, int)}.
     */
    public ComplexColor getComplexColor(int at) {
        ResValue value = valueAt(at);
        if (value == null) {
            return null;
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE) {
            if (mResources == null || mTheme == null) {
                throw new UnsupportedOperationException(
                        "Failed to resolve attribute at index " + at
                                + ", theme=" + mTheme);
            }
            TypedValue resolved = new TypedValue();
            if (!mTheme.resolveAttribute(value.data, resolved, true)) {
                return null;
            }
            return mResources.loadComplexColor(resolved,
                    resolved.resourceId, mTheme);
        }
        if (mResources == null) {
            return ColorStateList.valueOf(value.data);
        }
        if (value.type == TypedValue.TYPE_REFERENCE) {
            return mResources.loadComplexColor(value.data, mTheme);
        }
        return mResources.loadComplexColor(toTypedValue(value),
                value.sourceId, mTheme);
    }

    public ColorStateList getColorStateList(int at) {
        ResValue value = valueAt(at);
        if (value == null) {
            return null;
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE && mResources != null
                && mTheme != null) {
            return ColorStateList.valueOf(ColorStateList.resolveThemeColor(
                    mResources, mTheme, value.data));
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getColorStateList(value.data, mTheme);
        }
        if (value.type == TypedValue.TYPE_STRING && value.string != null) {
            if (value.string.startsWith("#")) {
                return ColorStateList.valueOf(
                        Resources.parseColorText(value.string));
            }
            if (value.string.endsWith(".xml") && value.sourceId != 0
                    && mResources != null) {
                return mResources.getColorStateList(value.sourceId, mTheme);
            }
        }
        return ColorStateList.valueOf(value.data);
    }

    public Drawable getDrawable(int at) {
        ResValue value = valueAt(at);
        if (value == null || mResources == null) {
            return null;
        }
        if (value.type == TypedValue.TYPE_ATTRIBUTE) {
            return drawableForAttribute(value.data);
        }
        if (value.type == TypedValue.TYPE_REFERENCE) {
            return mResources.getDrawable(value.data, mTheme);
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return new android.graphics.drawable.ColorDrawable(value.data);
        }
        if (value.type == TypedValue.TYPE_STRING && value.sourceId != 0) {
            return mResources.getDrawable(value.sourceId, mTheme);
        }
        return null;
    }

    /**
     * AOSP resolves a {@code ?attr} value through the caller's theme before
     * loading the drawable; without this, Material theme backgrounds defined
     * as {@code ?attr/colorSurface} come back as a missing drawable.
     */
    private Drawable drawableForAttribute(int attrId) {
        if (mTheme == null) {
            return null;
        }
        TypedValue resolved = new TypedValue();
        if (!mTheme.resolveAttribute(attrId, resolved, true)) {
            return null;
        }
        if (resolved.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && resolved.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return new android.graphics.drawable.ColorDrawable(resolved.data);
        }
        if (resolved.type == TypedValue.TYPE_REFERENCE) {
            return mResources.getDrawable(resolved.data, mTheme);
        }
        if (resolved.type == TypedValue.TYPE_STRING
                && resolved.resourceId != 0) {
            return mResources.getDrawable(resolved.resourceId, mTheme);
        }
        return null;
    }

    public Typeface getFont(int at) {
        return null;
    }

    public float getDimension(int at, float defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_DIMENSION) {
            return TypedValue.complexToDimension(value.data, metrics());
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getDimension(value.data);
        }
        if (value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT) {
            return value.data;
        }
        return defaultValue;
    }

    public int getDimensionPixelOffset(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_DIMENSION) {
            return TypedValue.complexToDimensionPixelOffset(value.data, metrics());
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getDimensionPixelOffset(value.data);
        }
        return value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT ? value.data : defaultValue;
    }

    public int getDimensionPixelSize(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_DIMENSION) {
            return TypedValue.complexToDimensionPixelSize(value.data, metrics());
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getDimensionPixelSize(value.data);
        }
        return value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT ? value.data : defaultValue;
    }

    public int getLayoutDimension(int at, int defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_DIMENSION) {
            return TypedValue.complexToDimensionPixelSize(value.data, metrics());
        }
        if (value.type == TypedValue.TYPE_REFERENCE && mResources != null) {
            return mResources.getDimensionPixelSize(value.data);
        }
        return value.type >= TypedValue.TYPE_FIRST_INT
                && value.type <= TypedValue.TYPE_LAST_INT ? value.data : defaultValue;
    }

    public int getLayoutDimension(int at, String name) {
        return getLayoutDimension(at, 0);
    }

    public float getFraction(int at, int base, int pbase, float defaultValue) {
        ResValue value = valueAt(at);
        if (value == null) {
            return defaultValue;
        }
        if (value.type == TypedValue.TYPE_FRACTION) {
            return TypedValue.complexToFraction(value.data, base, pbase);
        }
        return defaultValue;
    }

    private android.util.DisplayMetrics metrics() {
        return mResources == null ? new android.util.DisplayMetrics()
                : mResources.getDisplayMetrics();
    }

    private static String coerce(ResValue value, String fallback) {
        if (value.string != null) {
            return value.string;
        }
        String text = TypedValue.coerceToString(value.type, value.data);
        return text == null ? fallback : text;
    }

    public String toString() {
        return "TypedArray{attrs=" + mAttrIds.length + "}";
    }
}
