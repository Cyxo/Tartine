package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.SpannableStringBuilder;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.KeyListener;
import android.text.method.MovementMethod;
import android.text.method.TransformationMethod;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import java.util.ArrayList;
import java.util.List;

/**
 * AOSP {@code android.widget.TextView}, ported for the label/button/banner
 * surfaces layout XML uses: styled text measured through
 * {@link StaticLayout}, gravity alignment, max-lines/ellipsis truncation,
 * hint text, compound drawable slots and the state-aware text color.
 *
 * <p>Editable subclasses keep their mutable {@link Editable} identity while
 * replacements run the filter and watcher chain and invalidate text layout.
 * Transformation methods and editor actions are not ported; compound
 * drawables use their caller-supplied bounds and decide their own
 * rasterisation.
 */
public class TextView extends View {

    /** AOSP TextView.BufferType: how the text content is stored. */
    public enum BufferType {
        NORMAL, SPANNABLE, EDITABLE
    }

    private static final int ATTR_TEXT = 0x0101014F;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int ATTR_TEXT_COLOR_PRIMARY = 0x01010036;
    private static final int ATTR_TEXT_COLOR_HINT = 0x0101009A;
    private static final int ATTR_TEXT_SIZE = 0x01010095;
    private static final int ATTR_TEXT_STYLE = 0x01010097;
    private static final int ATTR_TEXT_APPEARANCE = 0x01010034;
    private static final int ATTR_TEXT_ALL_CAPS = 0x0101038C;
    private static final int ATTR_HINT = 0x01010150;
    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int ATTR_MAX_WIDTH = 0x0101011F;
    private static final int ATTR_MAX_LINES = 0x01010153;
    private static final int ATTR_LINES = 0x01010154;
    private static final int ATTR_SINGLE_LINE = 0x0101015D;
    private static final int ATTR_INCLUDE_FONT_PADDING = 0x0101015F;
    private static final int ATTR_ELLIPSIZE = 0x010100AB;
    private static final int ATTR_LINE_SPACING_EXTRA = 0x01010217;
    private static final int ATTR_LINE_SPACING_MULTIPLIER = 0x01010218;
    private static final int ATTR_LETTER_SPACING = 0x010104B6;
    private static final int ATTR_DRAWABLE_PADDING = 0x01010171;

    private static final int TEXT_VIEW_STYLE = 0x01010084;

    /** AOSP TextView.NO_FILTERS: the shared empty filter chain. */
    private static final InputFilter[] NO_FILTERS = new InputFilter[0];

    private CharSequence mText = "";
    private InputFilter[] mFilters = NO_FILTERS;

    /**
     * AOSP TextView.mHighlightColor / mHighlightPaint: the themed
     * textColorHighlight (the framework default is #6633B5E5) paints the
     * selection box and the caret. Compose text fields draw their own
     * selection on top of the framework Layout geometry; this pair covers
     * the XML EditText/selectable-text path.
     */
    private int mHighlightColor = 0x6633B5E5;
    private final Path mHighlightPath = new Path();
    private final Paint mHighlightPaint = new Paint();

    /** AOSP TextView.mEditableFactory: installed by editors/emoji helpers. */
    private Editable.Factory mEditableFactory = Editable.Factory.getInstance();

    /**
     * AOSP TextView.mInput's key-listener surface. The shell has no editable
     * input pipeline; the listener is staged so AndroidX's emoji wrapper can
     * read and reinstall it.
     */
    private KeyListener mKeyListener;
    private CharSequence mHint;
    private ColorStateList mTextColor;
    private ColorStateList mHintTextColor;
    private int mCurTextColor;
    private int mCurHintTextColor;
    private float mTextSize;
    private int mTextStyle;
    private Typeface mTypeface;
    private int mGravity = Gravity.TOP | Gravity.START;
    private int mMaxLines = Integer.MAX_VALUE;
    private int mMaxWidth = Integer.MAX_VALUE;
    private TextUtils.TruncateAt mEllipsize;
    private boolean mIncludeFontPadding = true;
    private boolean mAllCaps;
    private TransformationMethod mTransformationMethod;
    private MovementMethod mMovementMethod;
    private boolean mSingleLine;
    private boolean mHorizontallyScrolling;
    private float mLineSpacingExtra;
    private float mLineSpacingMultiplier = 1.0f;
    private float mLetterSpacing;
    private int mCompoundDrawablePadding;
    private final Drawable[] mCompoundDrawables = new Drawable[4];
    /** AOSP Drawables caches each compound's caller-supplied bounds size. */
    private final int[] mCompoundDrawableWidths = new int[4];
    private final int[] mCompoundDrawableHeights = new int[4];

    /**
     * AOSP TextView.mCursorDrawable. The shell paints no cursor, so the
     * drawable is stored only: Material's TextInputLayout tints it when the
     * app supplies one, and a {@code null} answer skips that step.
     */
    private Drawable mCursorDrawable;
    private TextPaint mTextPaint;
    private Layout mLayout;
    private int mLayoutWidth = -1;
    private CharSequence mError;
    private boolean mFreezesText;
    private int mSelectionStart;
    private int mSelectionEnd;
    private boolean mTextIsSelectable;
    /** Live press-drag selection anchor, -1 when no gesture is down. */
    private int mTouchSelectionAnchor = -1;
    private long mLastTapTime;
    private float mLastTapX;
    private float mLastTapY;
    private int mAutoLinkMask;
    private boolean mLinksClickable = true;
    private boolean mExplicitTextColor;
    /** True once a textAppearance supplied its own textColor. */
    private boolean mAppearanceTextColor;
    private final List<TextWatcher> mTextWatchers = new ArrayList<>();

    public TextView(Context context) {
        this(context, null, 0);
    }

    /** AOSP {@code TextView(Context, AttributeSet)} (textViewStyle def). */
    public TextView(Context context, AttributeSet attrs) {
        this(context, attrs, TEXT_VIEW_STYLE);
    }

    /**
     * AOSP {@code TextView(Context, AttributeSet, int)}: reads the text
     * appearance and the layout-facing text attributes, with the caller's
     * style attribute (for example {@code buttonStyle}) in the def-style
     * slot.
     */
    public TextView(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    /**
     * AOSP {@code TextView(Context, AttributeSet, int, int)}: the theme style
     * chain resolves through {@link Context#obtainStyledAttributes}, then
     * explicit XML attributes win.
     */
    public TextView(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mTypeface = Typeface.DEFAULT;
        float density = context.getResources().getDisplayMetrics().scaledDensity;
        mTextSize = 15.0f * (density > 0.0f ? density : 1.0f);
        mTextColor = ColorStateList.valueOf(0xFF000000);
        mCurTextColor = mTextColor.getDefaultColor();
        mCurHintTextColor = 0xFF808080;
        setWillNotDraw(false);
        // AOSP applies the text appearance first and then reads the direct
        // attributes from the same style chain: an explicit
        // android:textColor on the element (or its style) must win over the
        // appearance's color. Material buttons rely on this - a layout's
        // ?buttonBackgroundTint text color otherwise loses to the style's
        // TextAppearance.Primary.
        applyTextAppearance(context, attrs, defStyleAttr, defStyleRes);
        readAttributes(context, attrs, defStyleAttr, defStyleRes);
        updateTextColors();
    }

    /** Reads the attributes TextView itself owns. */
    private void readAttributes(Context context, AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        // A null attribute set still carries defStyleAttr/defStyleRes
        // defaults: programmatic TextViews and Buttons take text size, color
        // and gravity from their def-style slot, mirroring View's ctor.
        if (attrs == null && defStyleAttr == 0 && defStyleRes == 0) {
            return;
        }
        TypedArray a = context.obtainStyledAttributes(attrs, new int[] {
                ATTR_TEXT, ATTR_TEXT_COLOR, ATTR_TEXT_SIZE, ATTR_TEXT_STYLE,
                ATTR_HINT, ATTR_GRAVITY, ATTR_MAX_LINES, ATTR_LINES,
                ATTR_SINGLE_LINE, ATTR_INCLUDE_FONT_PADDING, ATTR_ELLIPSIZE,
                ATTR_LINE_SPACING_EXTRA, ATTR_LINE_SPACING_MULTIPLIER,
                ATTR_TEXT_ALL_CAPS, ATTR_LETTER_SPACING,
                ATTR_DRAWABLE_PADDING, ATTR_MAX_WIDTH}, defStyleAttr,
                defStyleRes);
        try {
            if (a.hasValue(0)) {
                mText = a.getText(0);
            }
            if (a.hasValue(1)) {
                mTextColor = a.getColorStateList(1);
                mExplicitTextColor = true;
            }
            if (a.hasValue(2)) {
                mTextSize = a.getDimensionPixelSize(2, (int) mTextSize);
            }
            if (a.hasValue(3)) {
                mTextStyle = a.getInt(3, Typeface.NORMAL);
            }
            if (a.hasValue(4)) {
                mHint = a.getText(4);
            }
            if (a.hasValue(5)) {
                mGravity = a.getInt(5, mGravity);
            }
            if (a.hasValue(6)) {
                mMaxLines = a.getInt(6, mMaxLines);
            } else if (a.hasValue(7)) {
                mMaxLines = a.getInt(7, mMaxLines);
            }
            if (a.getBoolean(8, false)) {
                applySingleLine(true);
            }
            mIncludeFontPadding = a.getBoolean(9, true);
            if (a.hasValue(10)) {
                switch (a.getInt(10, 0)) {
                    case 1:
                        mEllipsize = TextUtils.TruncateAt.START;
                        break;
                    case 2:
                        mEllipsize = TextUtils.TruncateAt.MIDDLE;
                        break;
                    case 3:
                        mEllipsize = TextUtils.TruncateAt.END;
                        break;
                    case 4:
                        mEllipsize = TextUtils.TruncateAt.MARQUEE;
                        break;
                    default:
                        mEllipsize = null;
                        break;
                }
            }
            mLineSpacingExtra = a.getDimension(11, 0.0f);
            mLineSpacingMultiplier = a.getFloat(12, 1.0f);
            mAllCaps = a.getBoolean(13, false);
            mLetterSpacing = a.getFloat(14, 0.0f);
            mCompoundDrawablePadding = a.getDimensionPixelSize(15, 0);
            if (a.hasValue(16)) {
                mMaxWidth = a.getDimensionPixelSize(16, mMaxWidth);
            }
        } finally {
            a.recycle();
        }
        if (!aThemeHasTextColor(context)) {
            TypedArray theme = context.obtainStyledAttributes(
                    new int[] {ATTR_TEXT_COLOR_PRIMARY});
            try {
                if (theme.hasValue(0)) {
                    mTextColor = theme.getColorStateList(0);
                }
            } finally {
                theme.recycle();
            }
        }
        TypedArray hint = context.obtainStyledAttributes(
                new int[] {ATTR_TEXT_COLOR_HINT});
        try {
            if (hint.hasValue(0)) {
                mHintTextColor = hint.getColorStateList(0);
            }
        } finally {
            hint.recycle();
        }
    }

    /** True while the explicit textColor attribute is present. */
    private boolean aThemeHasTextColor(Context context) {
        // The primary text color is applied only when the view carries no
        // explicit android:textColor and no textAppearance color. AOSP reads
        // the appearance's textColor before the direct attributes, so a
        // secondary color from textAppearanceSmall must not be replaced by
        // the theme's primary fallback here.
        return mExplicitTextColor || mAppearanceTextColor;
    }

    /** Applies an {@code android:textAppearance} style when present. */
    private void applyTextAppearance(Context context, AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        TypedArray a = context.obtainStyledAttributes(attrs,
                new int[] {ATTR_TEXT_APPEARANCE}, defStyleAttr, defStyleRes);
        int appearance = 0;
        try {
            appearance = a.getResourceId(0, 0);
        } finally {
            a.recycle();
        }
        if (appearance != 0) {
            setTextAppearance(context, appearance);
        }
    }

    /**
     * AOSP {@code TextView.setTextAppearance(int)} (API 23+): the same style
     * read, resolved against this view's context.
     */
    public void setTextAppearance(int resId) {
        setTextAppearance(getContext(), resId);
    }

    /** AOSP {@code TextView.setTextAppearance(Context, int)}. */
    @Deprecated
    public void setTextAppearance(Context context, int resId) {
        if (resId == 0) {
            return;
        }
        TypedArray a = context.obtainStyledAttributes(resId, new int[] {
                ATTR_TEXT_COLOR, ATTR_TEXT_SIZE, ATTR_TEXT_STYLE,
                ATTR_TEXT_ALL_CAPS, ATTR_LINE_SPACING_EXTRA,
                ATTR_LINE_SPACING_MULTIPLIER, ATTR_LETTER_SPACING});
        try {
            if (a.hasValue(0)) {
                mTextColor = a.getColorStateList(0);
                mAppearanceTextColor = true;
            }
            if (a.hasValue(1)) {
                mTextSize = a.getDimensionPixelSize(1, (int) mTextSize);
            }
            if (a.hasValue(2)) {
                mTextStyle = a.getInt(2, mTextStyle);
            }
            mAllCaps = a.getBoolean(3, mAllCaps);
            mLineSpacingExtra = a.getDimension(4, mLineSpacingExtra);
            mLineSpacingMultiplier = a.getFloat(5, mLineSpacingMultiplier);
            mLetterSpacing = a.getFloat(6, mLetterSpacing);
        } finally {
            a.recycle();
        }
        applyTypeface();
        updateTextColors();
        requestLayout();
        invalidate();
    }

    /** Applies the current color list against the live drawable state. */
    private void updateTextColors() {
        if (mTextColor != null) {
            mCurTextColor = mTextColor.getColorForState(getDrawableState(),
                    mTextColor.getDefaultColor());
        }
        if (mHintTextColor != null) {
            mCurHintTextColor = mHintTextColor.getColorForState(
                    getDrawableState(), mHintTextColor.getDefaultColor());
        }
        if (mTextPaint != null) {
            mTextPaint.setColor(mCurTextColor);
        }
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        updateTextColors();
        int[] state = getDrawableState();
        for (Drawable drawable : mCompoundDrawables) {
            if (drawable != null && drawable.isStateful()
                    && drawable.setState(state)) {
                invalidateDrawable(drawable);
            }
        }
        invalidate();
    }

    @Override
    protected boolean verifyDrawable(Drawable drawable) {
        for (Drawable compound : mCompoundDrawables) {
            if (compound == drawable) {
                return true;
            }
        }
        return super.verifyDrawable(drawable);
    }

    /** The shared text paint, created on first use. */
    public TextPaint getPaint() {
        if (mTextPaint == null) {
            mTextPaint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
            mTextPaint.density = getResources().getDisplayMetrics().density;
            mTextPaint.setTextSize(mTextSize);
            mTextPaint.setColor(mCurTextColor);
            applyTypeface();
        }
        return mTextPaint;
    }

    private void applyTypeface() {
        Typeface base = mTypeface == null ? Typeface.DEFAULT : mTypeface;
        if (mTextStyle != Typeface.NORMAL) {
            base = Typeface.create(base, mTextStyle);
        }
        if (mTextPaint != null) {
            mTextPaint.setTypeface(base);
        }
    }

    public CharSequence getText() {
        return mText == null ? "" : mText;
    }

    /** AOSP TextView.setMovementMethod: install and initialize the policy. */
    public final void setMovementMethod(MovementMethod movement) {
        if (mMovementMethod == movement) {
            return;
        }
        mMovementMethod = movement;
        if (movement != null) {
            if (!(mText instanceof Spannable)) {
                mText = new SpannableStringBuilder(mText);
            }
            movement.initialize(this, (Spannable) mText);
            setClickable(true);
        }
    }

    public final MovementMethod getMovementMethod() {
        return mMovementMethod;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (handleSelectionTouch(event)) {
            return true;
        }
        if (mMovementMethod != null && mText instanceof Spannable
                && mMovementMethod.onTouchEvent(this, (Spannable) mText, event)) {
            return true;
        }
        return super.onTouchEvent(event);
    }

    /**
     * AOSP Editor's touch-selection core for editable and explicitly
     * selectable text: a press places the caret (or, on a double tap, selects
     * the word under the pointer), and a press-drag extends the selection
     * from the press offset. Returns false when the event is not a selection
     * gesture so movement methods and View's click handling still see it.
     */
    private boolean handleSelectionTouch(MotionEvent event) {
        if ((!(mText instanceof Editable) && !mTextIsSelectable) || mLayout == null) {
            return false;
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (!isFocused()) {
                requestFocus();
            }
            int offset = getOffsetForPosition(event.getX(), event.getY());
            long now = event.getEventTime();
            int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
            boolean doubleTap = now - mLastTapTime <= ViewConfiguration.getDoubleTapTimeout()
                    && Math.abs(event.getX() - mLastTapX) <= slop
                    && Math.abs(event.getY() - mLastTapY) <= slop;
            mLastTapTime = doubleTap ? 0 : now;
            mLastTapX = event.getX();
            mLastTapY = event.getY();
            if (doubleTap) {
                selectWordAt(offset);
                mTouchSelectionAnchor = -1;
            } else {
                mTouchSelectionAnchor = offset;
                setSelection(offset);
            }
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE && mTouchSelectionAnchor >= 0) {
            int offset = getOffsetForPosition(event.getX(), event.getY());
            setSelection(mTouchSelectionAnchor, offset);
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (mTouchSelectionAnchor >= 0) {
                mTouchSelectionAnchor = -1;
                return true;
            }
        }
        return false;
    }

    /** Selects the word (letters, digits, underscore) around {@code offset}. */
    private void selectWordAt(int offset) {
        CharSequence text = getText();
        if (text.length() == 0) {
            setSelection(0);
            return;
        }
        int point = Math.max(0, Math.min(offset, text.length() - 1));
        int start = point;
        int end = point;
        while (start > 0 && isWordChar(text.charAt(start - 1))) {
            start--;
        }
        while (end < text.length() && isWordChar(text.charAt(end))) {
            end++;
        }
        if (start == end) {
            setSelection(point);
        } else {
            setSelection(start, end);
        }
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /**
     * AOSP TextView.getOffsetForPosition: the character offset nearest the
     * given view-local point, past the compound padding the layout is drawn
     * inside.
     */
    public int getOffsetForPosition(float x, float y) {
        if (mLayout == null) {
            return 0;
        }
        int line = mLayout.getLineForVertical((int) (y - getExtendedPaddingTop()));
        return mLayout.getOffsetForHorizontal(line,
                x - getCompoundPaddingLeft());
    }

    public void setText(CharSequence text) {
        setText(text, BufferType.NORMAL);
    }

    public void setText(int resid) {
        setText(getContext().getResources().getText(resid));
    }

    /**
     * AOSP {@code TextView.setText(CharSequence, BufferType)}: the staging
     * character store is one {@link CharSequence}; EDITABLE and SPANNABLE keep
     * the same content until the editable model is ported.
     */
    public void setText(CharSequence text, BufferType type) {
        CharSequence old = getText();
        CharSequence next = text == null ? "" : text;
        if (mFilters.length > 0) {
            // AOSP applies the filter chain while committing a text change
            // (TextView.setText -> applyFilters). The destination is the old
            // text; the filter contract wants it as a Spanned, so a plain
            // sequence is wrapped.
            Spanned dest = old instanceof Spanned
                    ? (Spanned) old : new SpannableStringBuilder(old);
            for (InputFilter filter : mFilters) {
                CharSequence out = filter.filter(next, 0, next.length(),
                        dest, 0, old.length());
                if (out != null) {
                    next = out;
                }
            }
        }
        if (mMovementMethod != null && !(next instanceof Spannable)) {
            next = new SpannableStringBuilder(next);
        }
        mText = next;
        mSelectionStart = 0;
        mSelectionEnd = mText.length();
        if (mLayoutWidth > 0) {
            rebuildLayout(mLayoutWidth);
        }
        if (!mTextWatchers.isEmpty()) {
            for (TextWatcher watcher : mTextWatchers) {
                watcher.beforeTextChanged(old, 0, old.length(),
                        mText.length());
            }
            for (TextWatcher watcher : mTextWatchers) {
                watcher.onTextChanged(mText, 0, old.length(), mText.length());
            }
            Editable editable = mText instanceof Editable
                    ? (Editable) mText : new SpannableStringBuilder(mText);
            for (TextWatcher watcher : mTextWatchers) {
                watcher.afterTextChanged(editable);
            }
        }
        requestLayout();
        invalidate();
    }

    /**
     * Replaces a range in the mutable editor buffer, applying AOSP's filter
     * chain and watcher order. Returns the committed replacement length so
     * the editor can place its caret after the filtered text.
     */
    protected final int replaceText(int start, int end, CharSequence text) {
        Editable editable = getEditableText();
        if (editable == null) {
            throw new IllegalStateException("Text is not editable");
        }
        int from = Math.max(0,
                Math.min(Math.min(start, end), editable.length()));
        int to = Math.max(from,
                Math.min(Math.max(start, end), editable.length()));
        CharSequence source = text == null ? "" : text;
        int sourceStart = 0;
        int sourceEnd = source.length();
        Spanned dest = editable instanceof Spanned
                ? (Spanned) editable : new SpannableStringBuilder(editable);
        for (InputFilter filter : mFilters) {
            CharSequence filtered = filter.filter(source, sourceStart,
                    sourceEnd, dest, from, to);
            if (filtered != null) {
                source = filtered;
                sourceStart = 0;
                sourceEnd = filtered.length();
            }
        }
        CharSequence replacement = source.subSequence(sourceStart, sourceEnd);
        int removed = to - from;
        int inserted = replacement.length();
        for (TextWatcher watcher : mTextWatchers) {
            watcher.beforeTextChanged(editable, from, removed, inserted);
        }
        editable.replace(from, to, replacement);
        if (mLayoutWidth > 0) {
            rebuildLayout(mLayoutWidth);
        }
        for (TextWatcher watcher : mTextWatchers) {
            watcher.onTextChanged(editable, from, removed, inserted);
        }
        for (TextWatcher watcher : mTextWatchers) {
            watcher.afterTextChanged(editable);
        }
        requestLayout();
        invalidate();
        return inserted;
    }

    /**
     * AOSP {@code TextView.getEditableText}: the editable store, or null when
     * the view was not built as an editable field.
     */
    public Editable getEditableText() {
        return mText instanceof Editable ? (Editable) mText : null;
    }

    /** Registers a text-change watcher. */
    public void addTextChangedListener(TextWatcher watcher) {
        if (watcher != null && !mTextWatchers.contains(watcher)) {
            mTextWatchers.add(watcher);
        }
    }

    /** Unregisters a text-change watcher. */
    public void removeTextChangedListener(TextWatcher watcher) {
        mTextWatchers.remove(watcher);
    }

    /**
     * AOSP {@code TextView.getFilters}: the chain applied on every text
     * change, or the empty shared array.
     */
    public InputFilter[] getFilters() {
        return mFilters;
    }

    /**
     * AOSP {@code TextView.setFilters}: null is rejected; the array is held
     * by reference (the editable-model filter state lands with the editable
     * buffer port).
     */
    public void setFilters(InputFilter[] filters) {
        if (filters == null) {
            throw new IllegalArgumentException();
        }
        mFilters = filters;
    }

    /**
     * AOSP {@code TextView.setEditableFactory}: installs the factory and
     * re-applies the current text so the new buffer type takes effect.
     */
    public void setEditableFactory(Editable.Factory factory) {
        mEditableFactory = factory;
        setText(mText);
    }

    /** AOSP {@code TextView.getEditableFactory}. */
    public Editable.Factory getEditableFactory() {
        return mEditableFactory;
    }

    /**
     * AOSP {@code TextView.getKeyListener} (final on the platform): the
     * staged listener, or null when no listener is installed.
     */
    public final KeyListener getKeyListener() {
        return mKeyListener;
    }

    /**
     * AOSP {@code TextView.setKeyListener}: installs the listener. The
     * platform also derives the input type and recreates the editable
     * buffer; with no input pipeline the shell stages the listener only.
     */
    public void setKeyListener(KeyListener input) {
        mKeyListener = input;
    }

    public int length() {
        return getText().length();
    }

    public void append(CharSequence text) {
        setText(getText().toString() + (text == null ? "" : text));
    }

    public CharSequence getHint() {
        return mHint;
    }

    public void setHint(CharSequence hint) {
        mHint = hint;
        invalidate();
    }

    public void setHint(int resid) {
        setHint(getContext().getResources().getText(resid));
    }

    public int getCurrentTextColor() {
        return mCurTextColor;
    }

    public ColorStateList getTextColors() {
        return mTextColor;
    }

    public void setTextColor(int color) {
        setTextColor(ColorStateList.valueOf(color));
    }

    public void setTextColor(ColorStateList colors) {
        mTextColor = colors;
        mExplicitTextColor = true;
        updateTextColors();
        invalidate();
    }

    /**
     * AOSP TextView.setTextCursorDrawable(Drawable): stores the cursor
     * drawable (no cursor raster exists yet, so nothing redraws).
     */
    public void setTextCursorDrawable(Drawable textCursorDrawable) {
        mCursorDrawable = textCursorDrawable;
    }

    /** AOSP TextView.setTextCursorDrawable(int): resolves the resource. */
    public void setTextCursorDrawable(int textCursorDrawable) {
        setTextCursorDrawable(textCursorDrawable != 0
                ? getContext().getDrawable(textCursorDrawable) : null);
    }

    /** AOSP TextView.getTextCursorDrawable, or {@code null} when unset. */
    public Drawable getTextCursorDrawable() {
        return mCursorDrawable;
    }

    public void setHintTextColor(int color) {
        mHintTextColor = ColorStateList.valueOf(color);
        updateTextColors();
        invalidate();
    }

    public void setHintTextColor(ColorStateList colors) {
        mHintTextColor = colors;
        updateTextColors();
        invalidate();
    }

    public final ColorStateList getHintTextColors() {
        return mHintTextColor;
    }

    public float getTextSize() {
        return mTextSize;
    }

    public void setTextSize(float size) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
    }

    public void setTextSize(int unit, float size) {
        mTextSize = TypedValue.applyDimension(unit, size,
                getResources().getDisplayMetrics());
        getPaint().setTextSize(mTextSize);
        rebuildLayoutIfMeasured();
    }

    public void setTypeface(Typeface tf) {
        if (mTypeface != tf) {
            mTypeface = tf;
            applyTypeface();
            rebuildLayoutIfMeasured();
        }
    }

    public void setTypeface(Typeface tf, int style) {
        mTextStyle = style;
        setTypeface(tf);
    }

    public Typeface getTypeface() {
        return mTypeface;
    }

    public int getGravity() {
        return mGravity;
    }

    public void setGravity(int gravity) {
        if (mGravity != gravity) {
            mGravity = gravity;
            rebuildLayoutIfMeasured();
        }
    }

    public void setSingleLine() {
        setSingleLine(true);
    }

    /** Whether this editor's input model accepts only one line. */
    final boolean isSingleLine() {
        return mSingleLine;
    }

    /**
     * AOSP {@code TextView.setSingleLine(boolean)}: one line, horizontally
     * scrolling, and an end ellipsis by default.
     */
    public void setSingleLine(boolean singleLine) {
        mSingleLine = singleLine;
        applySingleLine(singleLine);
    }

    private void applySingleLine(boolean singleLine) {
        if (singleLine) {
            mMaxLines = 1;
            mHorizontallyScrolling = true;
            if (mEllipsize == null) {
                mEllipsize = TextUtils.TruncateAt.END;
            }
        } else {
            mMaxLines = Integer.MAX_VALUE;
            mHorizontallyScrolling = false;
        }
        rebuildLayoutIfMeasured();
    }

    public int getMaxLines() {
        return mMaxLines;
    }

    public void setMaxLines(int maxLines) {
        mMaxLines = maxLines <= 0 ? Integer.MAX_VALUE : maxLines;
        rebuildLayoutIfMeasured();
    }

    public void setLines(int lines) {
        setMaxLines(lines);
    }

    /** AOSP TextView.setMaxWidth: constrain desired width in pixels. */
    public void setMaxWidth(int maxWidth) {
        mMaxWidth = maxWidth;
        requestLayout();
        invalidate();
    }

    /** Returns the pixel maximum, or {@link Integer#MAX_VALUE} when unset. */
    public int getMaxWidth() {
        return mMaxWidth;
    }

    public int getLineCount() {
        Layout layout = getLayout();
        return layout == null ? 0 : layout.getLineCount();
    }

    public TextUtils.TruncateAt getEllipsize() {
        return mEllipsize;
    }

    public void setEllipsize(TextUtils.TruncateAt where) {
        mEllipsize = where;
        rebuildLayoutIfMeasured();
    }

    public boolean getIncludeFontPadding() {
        return mIncludeFontPadding;
    }

    public void setIncludeFontPadding(boolean includePad) {
        mIncludeFontPadding = includePad;
        rebuildLayoutIfMeasured();
    }

    public void setAllCaps(boolean allCaps) {
        mAllCaps = allCaps;
        rebuildLayoutIfMeasured();
    }

    /** AOSP getTransformationMethod: the display filter, null by default. */
    public final TransformationMethod getTransformationMethod() {
        return mTransformationMethod;
    }

    /** AOSP setTransformationMethod: records the filter and redraws. */
    public void setTransformationMethod(TransformationMethod method) {
        if (mTransformationMethod == method) {
            return;
        }
        mTransformationMethod = method;
        rebuildLayoutIfMeasured();
    }

    public void setLineSpacing(float add, float mult) {
        mLineSpacingExtra = add;
        mLineSpacingMultiplier = mult;
        rebuildLayoutIfMeasured();
    }

    public float getLineSpacingExtra() {
        return mLineSpacingExtra;
    }

    public float getLineSpacingMultiplier() {
        return mLineSpacingMultiplier;
    }

    public float getLetterSpacing() {
        return mLetterSpacing;
    }

    public void setLetterSpacing(float letterSpacing) {
        mLetterSpacing = letterSpacing;
        rebuildLayoutIfMeasured();
    }

    public void setHorizontallyScrolling(boolean whether) {
        mHorizontallyScrolling = whether;
        rebuildLayoutIfMeasured();
    }

    public boolean getHorizontallyScrolling() {
        return mHorizontallyScrolling;
    }

    public void setTextIsSelectable(boolean selectable) {
        mTextIsSelectable = selectable;
    }

    public boolean isTextSelectable() {
        return mTextIsSelectable;
    }

    /** AOSP TextView.setHighlightColor: the selection/cursor paint color. */
    public void setHighlightColor(int color) {
        if (mHighlightColor != color) {
            mHighlightColor = color;
            invalidate();
        }
    }

    public int getHighlightColor() {
        return mHighlightColor;
    }

    public int getAutoLinkMask() {
        return mAutoLinkMask;
    }

    public void setAutoLinkMask(int mask) {
        mAutoLinkMask = mask;
    }

    public boolean getLinksClickable() {
        return mLinksClickable;
    }

    public void setLinksClickable(boolean whether) {
        mLinksClickable = whether;
    }

    public boolean getFreezesText() {
        return mFreezesText;
    }

    public void setFreezesText(boolean freezesText) {
        mFreezesText = freezesText;
    }

    public CharSequence getError() {
        return mError;
    }

    public void setError(CharSequence error) {
        mError = error;
        invalidate();
    }

    public int getSelectionStart() {
        return mSelectionStart;
    }

    public int getSelectionEnd() {
        return mSelectionEnd;
    }

    public void setSelection(int index) {
        setSelection(index, index);
    }

    public void setSelection(int start, int stop) {
        mSelectionStart = Math.max(0, Math.min(start, length()));
        mSelectionEnd = Math.max(0, Math.min(stop, length()));
        invalidate();
    }

    public void setCompoundDrawables(Drawable left, Drawable top,
            Drawable right, Drawable bottom) {
        Drawable[] drawables = {left, top, right, bottom};
        for (int i = 0; i < drawables.length; i++) {
            Drawable previous = mCompoundDrawables[i];
            if (previous != null && previous != drawables[i]) {
                previous.setCallback(null);
            }
            Drawable drawable = drawables[i];
            mCompoundDrawables[i] = drawable;
            if (drawable == null) {
                mCompoundDrawableWidths[i] = 0;
                mCompoundDrawableHeights[i] = 0;
                continue;
            }
            drawable.setCallback(this);
            drawable.setLayoutDirection(getLayoutDirection());
            if (drawable.isStateful()) {
                drawable.setState(getDrawableState());
            }
            mCompoundDrawableWidths[i] = drawable.getBounds().width();
            mCompoundDrawableHeights[i] = drawable.getBounds().height();
        }
        requestLayout();
        invalidate();
    }

    public void setCompoundDrawablesWithIntrinsicBounds(Drawable left,
            Drawable top, Drawable right, Drawable bottom) {
        setIntrinsicBounds(left);
        setIntrinsicBounds(top);
        setIntrinsicBounds(right);
        setIntrinsicBounds(bottom);
        setCompoundDrawables(left, top, right, bottom);
    }

    private static void setIntrinsicBounds(Drawable drawable) {
        if (drawable != null) {
            drawable.setBounds(0, 0, drawable.getIntrinsicWidth(),
                    drawable.getIntrinsicHeight());
        }
    }

    public void setCompoundDrawablesWithIntrinsicBounds(int left, int top,
            int right, int bottom) {
        setCompoundDrawablesWithIntrinsicBounds(
                left == 0 ? null : getResources().getDrawable(left),
                top == 0 ? null : getResources().getDrawable(top),
                right == 0 ? null : getResources().getDrawable(right),
                bottom == 0 ? null : getResources().getDrawable(bottom));
    }

    public void setCompoundDrawablesRelative(Drawable start, Drawable top,
            Drawable end, Drawable bottom) {
        setCompoundDrawables(start, top, end, bottom);
    }

    public void setCompoundDrawablesRelativeWithIntrinsicBounds(Drawable start,
            Drawable top, Drawable end, Drawable bottom) {
        setIntrinsicBounds(start);
        setIntrinsicBounds(top);
        setIntrinsicBounds(end);
        setIntrinsicBounds(bottom);
        setCompoundDrawablesRelative(start, top, end, bottom);
    }

    public Drawable[] getCompoundDrawables() {
        return mCompoundDrawables.clone();
    }

    public Drawable[] getCompoundDrawablesRelative() {
        return getCompoundDrawables();
    }

    public int getCompoundDrawablePadding() {
        return mCompoundDrawablePadding;
    }

    public void setCompoundDrawablePadding(int pad) {
        mCompoundDrawablePadding = pad;
        requestLayout();
        invalidate();
    }

    public int getCompoundPaddingLeft() {
        return getPaddingLeft() + compoundWidth(0);
    }

    public int getCompoundPaddingRight() {
        return getPaddingRight() + compoundWidth(2);
    }

    public int getCompoundPaddingTop() {
        return getPaddingTop() + compoundHeight(1);
    }

    public int getCompoundPaddingBottom() {
        return getPaddingBottom() + compoundHeight(3);
    }

    public int getCompoundPaddingStart() {
        return getCompoundPaddingLeft();
    }

    public int getCompoundPaddingEnd() {
        return getCompoundPaddingRight();
    }

    private int compoundWidth(int slot) {
        int width = mCompoundDrawableWidths[slot];
        return width > 0 ? width + mCompoundDrawablePadding : 0;
    }

    private int compoundHeight(int slot) {
        int height = mCompoundDrawableHeights[slot];
        return height > 0 ? height + mCompoundDrawablePadding : 0;
    }

    public int getTotalPaddingLeft() {
        return getCompoundPaddingLeft();
    }

    public int getTotalPaddingRight() {
        return getCompoundPaddingRight();
    }

    public int getTotalPaddingTop() {
        return getExtendedPaddingTop();
    }

    public int getTotalPaddingBottom() {
        return getCompoundPaddingBottom();
    }

    /** AOSP {@code TextView.getExtendedPaddingTop}: the text area's top. */
    public int getExtendedPaddingTop() {
        return getCompoundPaddingTop() + getVerticalOffset(true);
    }

    private int getVerticalOffset(boolean forceNormal) {
        if (mLayout == null) {
            return 0;
        }
        int innerHeight = getHeight() - getCompoundPaddingTop()
                - getCompoundPaddingBottom();
        int textHeight = mLayout.getHeight();
        if (innerHeight <= textHeight) {
            return 0;
        }
        int verticalGravity = Gravity.getAbsoluteGravity(mGravity,
                getLayoutDirection()) & Gravity.VERTICAL_GRAVITY_MASK;
        if (verticalGravity == Gravity.CENTER_VERTICAL) {
            return (innerHeight - textHeight) / 2;
        }
        if (verticalGravity == Gravity.BOTTOM) {
            return innerHeight - textHeight;
        }
        return 0;
    }

    /** The layout built for the last measure pass, or null before one. */
    public Layout getLayout() {
        return mLayout;
    }

    private void rebuildLayoutIfMeasured() {
        if (mLayoutWidth > 0) {
            rebuildLayout(mLayoutWidth);
        }
        requestLayout();
        invalidate();
    }

    private CharSequence displayText() {
        CharSequence text = getText();
        if (mTransformationMethod != null) {
            CharSequence transformed =
                    mTransformationMethod.getTransformation(text, this);
            if (transformed != null) {
                return transformed;
            }
        }
        if (!mAllCaps) {
            return text;
        }
        return text.toString().toUpperCase();
    }

    private void rebuildLayout(int width) {
        TextPaint paint = getPaint();
        paint.setTextSize(mTextSize);
        paint.setColor(mCurTextColor);
        applyTypeface();
        int alignment = Gravity.getAbsoluteGravity(mGravity,
                getLayoutDirection()) & Gravity.HORIZONTAL_GRAVITY_MASK;
        Layout.Alignment align = alignment == Gravity.CENTER_HORIZONTAL
                ? Layout.Alignment.ALIGN_CENTER
                : alignment == Gravity.RIGHT ? Layout.Alignment.ALIGN_OPPOSITE
                        : Layout.Alignment.ALIGN_NORMAL;
        CharSequence content = displayText();
        mLayoutWidth = width;
        mLayout = StaticLayout.Builder
                .obtain(content, 0, content.length(), paint, width)
                .setAlignment(align)
                .setIncludePad(mIncludeFontPadding)
                .setLineSpacing(mLineSpacingExtra, mLineSpacingMultiplier)
                .setMaxLines(mMaxLines)
                .setEllipsize(mEllipsize)
                .setEllipsizedWidth(width)
                .build();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        final int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        final int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        final int horizontalPadding = getCompoundPaddingLeft()
                + getCompoundPaddingRight();
        final int verticalPadding = getCompoundPaddingTop()
                + getCompoundPaddingBottom();

        int available = widthMode == MeasureSpec.MODE_UNSPECIFIED
                ? Integer.MAX_VALUE - horizontalPadding : widthSize;
        if (widthMode != MeasureSpec.MODE_EXACTLY) {
            available = Math.min(available, mMaxWidth);
        }
        int layoutWidth = Math.max(1, available - horizontalPadding);
        rebuildLayout(layoutWidth);
        int desiredWidth = horizontalPadding;
        for (int line = 0; line < mLayout.getLineCount(); line++) {
            desiredWidth = Math.max(desiredWidth,
                    (int) Math.ceil(mLayout.getLineMax(line))
                            + horizontalPadding);
        }
        if (widthMode == MeasureSpec.MODE_UNSPECIFIED) {
            layoutWidth = Math.max(1, desiredWidth - horizontalPadding);
            rebuildLayout(layoutWidth);
            desiredWidth = horizontalPadding;
            for (int line = 0; line < mLayout.getLineCount(); line++) {
                desiredWidth = Math.max(desiredWidth,
                        (int) Math.ceil(mLayout.getLineMax(line))
                                + horizontalPadding);
            }
        }
        desiredWidth = Math.max(desiredWidth, getSuggestedMinimumWidth());
        desiredWidth = Math.min(desiredWidth, mMaxWidth);
        final int measuredWidth = resolveSizeAndState(desiredWidth,
                widthMeasureSpec, 0);
        int desiredHeight = mLayout.getHeight() + verticalPadding;
        desiredHeight = Math.max(desiredHeight, getSuggestedMinimumHeight());
        final int measuredHeight = resolveSizeAndState(desiredHeight,
                heightMeasureSpec, 0);
        setMeasuredDimension(measuredWidth, measuredHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawCompoundDrawables(canvas);
        if (mLayout == null) {
            return;
        }
        if (TextUtils.isEmpty(getText()) && mHint != null) {
            CharSequence saved = mText;
            int savedColor = mCurTextColor;
            mText = mHint;
            mCurTextColor = mCurHintTextColor;
            applyHintLayout(canvas);
            mText = saved;
            mCurTextColor = savedColor;
            // An empty focused editor still shows its caret over the hint.
            int hintSave = canvas.save();
            canvas.translate(getCompoundPaddingLeft(), getExtendedPaddingTop());
            drawSelectionAndCursor(canvas);
            canvas.restoreToCount(hintSave);
            return;
        }
        int save = canvas.save();
        canvas.translate(getCompoundPaddingLeft(), getExtendedPaddingTop());
        drawSelectionAndCursor(canvas);
        mLayout.draw(canvas);
        canvas.restoreToCount(save);
    }

    /**
     * AOSP TextView.onDraw's selection-highlight and cursor stages: a focused
     * editable (or explicitly selectable) text paints the selected range and,
     * when the selection is collapsed, a caret bar. The geometry comes from
     * {@link Layout#getSelectionPath}/{@link Layout#getCursorPath}, the same
     * calls Compose uses for its own text fields.
     */
    private void drawSelectionAndCursor(Canvas canvas) {
        boolean editable = mText instanceof Editable;
        if (!isFocused() || (!editable && !mTextIsSelectable)) {
            return;
        }
        mHighlightPaint.setAntiAlias(true);
        if (mSelectionStart != mSelectionEnd) {
            mHighlightPath.reset();
            mLayout.getSelectionPath(mSelectionStart, mSelectionEnd,
                    mHighlightPath);
            if (!mHighlightPath.isEmpty()) {
                mHighlightPaint.setStyle(Paint.Style.FILL);
                mHighlightPaint.setColor(mHighlightColor);
                canvas.drawPath(mHighlightPath, mHighlightPaint);
            }
            return;
        }
        if (!editable) {
            return;
        }
        mHighlightPath.reset();
        mLayout.getCursorPath(mSelectionEnd, mHighlightPath, getText());
        if (!mHighlightPath.isEmpty()) {
            mHighlightPaint.setStyle(Paint.Style.STROKE);
            mHighlightPaint.setStrokeWidth(2.0f);
            mHighlightPaint.setColor(mHighlightColor | 0xFF000000);
            canvas.drawPath(mHighlightPath, mHighlightPaint);
        }
    }

    /** AOSP TextView.onDraw's four compound slots, in their local bounds. */
    private void drawCompoundDrawables(Canvas canvas) {
        int left = getScrollX() + getPaddingLeft();
        int right = getScrollX() + getWidth() - getPaddingRight();
        int top = getScrollY() + getCompoundPaddingTop();
        int bottom = getScrollY() + getHeight() - getCompoundPaddingBottom();
        int horizontalSpace = right - left;
        int verticalSpace = bottom - top;
        for (int slot = 0; slot < mCompoundDrawables.length; slot++) {
            Drawable drawable = mCompoundDrawables[slot];
            if (drawable == null) {
                continue;
            }
            int width = mCompoundDrawableWidths[slot];
            int height = mCompoundDrawableHeights[slot];
            int x;
            int y;
            switch (slot) {
                case 0:
                    x = left;
                    y = top + (verticalSpace - height) / 2;
                    break;
                case 1:
                    x = left + (horizontalSpace - width) / 2;
                    y = getScrollY() + getPaddingTop();
                    break;
                case 2:
                    x = right - width;
                    y = top + (verticalSpace - height) / 2;
                    break;
                default:
                    x = left + (horizontalSpace - width) / 2;
                    y = getScrollY() + getHeight() - getPaddingBottom() - height;
                    break;
            }
            int save = canvas.save();
            canvas.translate(x, y);
            drawable.draw(canvas);
            canvas.restoreToCount(save);
        }
    }

    /** Draws hint text with the hint color without touching the stored text. */
    private void applyHintLayout(Canvas canvas) {
        TextPaint paint = getPaint();
        int color = paint.getColor();
        paint.setColor(mCurHintTextColor);
        String hint = mHint.toString();
        Layout hintLayout = hint.isEmpty() ? null
                : StaticLayout.Builder.obtain(hint, 0, hint.length(), paint,
                        Math.max(1, mLayoutWidth)).setIncludePad(false).build();
        if (hintLayout != null) {
            int save = canvas.save();
            canvas.translate(getCompoundPaddingLeft(), getExtendedPaddingTop());
            hintLayout.draw(canvas);
            canvas.restoreToCount(save);
        }
        paint.setColor(color);
    }

    @Override
    public int getBaseline() {
        if (mLayout == null || mLayout.getLineCount() == 0) {
            return -1;
        }
        return getExtendedPaddingTop() + mLayout.getLineBaseline(0);
    }
}
