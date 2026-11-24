package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;

/**
 * AOSP {@code android.widget.CompoundButton}: a two-state button that draws the
 * {@code android:button} indicator supplied by the app/style and its own text.
 *
 * <p>{@link #onDraw} follows AOSP exactly: only {@code mButtonDrawable} is
 * rendered, positioned by vertical gravity and mirrored under RTL. The platform
 * drawables {@code btn_check_material}/{@code btn_radio_material} are not
 * loadable by the shell, so {@link CheckBox} and {@link RadioButton} install a
 * drawn stand-in when no {@code android:button} drawable resolves - but only
 * for the platform classes and their AppCompat replacements (see
 * {@link #tartineDrawsFallbackIndicator()}). A guest subclass such as
 * Material's {@code Chip} (an {@code AppCompatCheckBox}) renders its own
 * checked state and therefore draws nothing here, exactly as on a device.
 */
public class CompoundButton extends Button implements Checkable {

    /** Listener for checked-state changes. */
    public interface OnCheckedChangeListener {
        /** Called after {@code button}'s checked state changed. */
        void onCheckedChanged(CompoundButton button, boolean isChecked);
    }

    private static final int[] CHECKED_STATE_SET = {0x010100A0};
    private static final int ATTR_CHECKED = 0x01010106;
    private static final int ATTR_BUTTON = 0x01010107;
    private static final int ATTR_BUTTON_TINT = 0x0101046F;
    private static final int ATTR_COLOR_PRIMARY = 0x01010433;
    private static final int ATTR_COLOR_CONTROL_ACTIVATED = 0x0101042A;

    private boolean mChecked;
    private boolean mBroadcasting;
    private OnCheckedChangeListener mOnCheckedChangeListener;
    private Drawable mButtonDrawable;
    private ColorStateList mButtonTintList;
    private final Paint mIndicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mAccentColor = 0xFF3F51B5;

    public CompoundButton(Context context) {
        this(context, null);
    }

    public CompoundButton(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CompoundButton(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public CompoundButton(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        boolean checked;
        android.content.res.TypedArray a = context.obtainStyledAttributes(
                attrs, new int[] {ATTR_BUTTON, ATTR_BUTTON_TINT, ATTR_CHECKED},
                defStyleAttr, defStyleRes);
        try {
            setButtonDrawable(a.getDrawable(0));
            mButtonTintList = a.getColorStateList(1);
            checked = a.getBoolean(2, false);
        } finally {
            a.recycle();
        }
        // AOSP CompoundButton reads android:checked after the drawables and
        // applies it through the virtual setChecked: a guest subclass that
        // overrides setChecked (Material's Chip defers the value until its
        // ChipDrawable exists) must see the call, exactly as on a device.
        setChecked(checked);
        android.content.res.TypedArray accent = context.obtainStyledAttributes(
                new int[] {ATTR_COLOR_CONTROL_ACTIVATED, ATTR_COLOR_PRIMARY});
        try {
            mAccentColor = accent.getColor(0, mAccentColor);
            mAccentColor = accent.getColor(1, mAccentColor);
        } finally {
            accent.recycle();
        }
        setClickable(true);
        setFocusable(1);
    }

    @Override
    public void setChecked(boolean checked) {
        if (mChecked == checked) {
            return;
        }
        mChecked = checked;
        refreshDrawableState();
        invalidate();
        if (mBroadcasting) {
            return;
        }
        mBroadcasting = true;
        try {
            if (mOnCheckedChangeListener != null) {
                mOnCheckedChangeListener.onCheckedChanged(this, mChecked);
            }
        } finally {
            mBroadcasting = false;
        }
    }

    @Override
    public boolean isChecked() {
        return mChecked;
    }

    @Override
    public void toggle() {
        setChecked(!mChecked);
    }

    /**
     * AOSP {@code CompoundButton#performClick}: a click toggles the checked
     * state before the click listener runs. AOSP also plays the click sound
     * effect when no listener consumed the event; the shell stages sound
     * effects out (see {@code View#playSoundEffect}).
     */
    @Override
    public boolean performClick() {
        toggle();
        return super.performClick();
    }

    /** Sets the checked-state listener. */
    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        mOnCheckedChangeListener = listener;
    }

    /**
     * Sets the optional button indicator drawable (AOSP
     * {@code CompoundButton#setButtonDrawable}): the previous drawable loses its
     * callback, the new one is bound to this view and its current state/layout
     * direction, and the view re-lays out around the new intrinsic width.
     */
    public void setButtonDrawable(Drawable drawable) {
        if (mButtonDrawable == drawable) {
            return;
        }
        if (mButtonDrawable != null) {
            mButtonDrawable.setCallback(null);
        }
        mButtonDrawable = drawable;
        if (drawable != null) {
            drawable.setCallback(this);
            if (drawable.isStateful()) {
                drawable.setState(getDrawableState());
            }
            drawable.setLayoutDirection(getLayoutDirection());
            if (drawable.isAutoMirrored()) {
                drawable.setAutoMirrored(true);
            }
        }
        requestLayout();
        invalidate();
    }

    /** Sets the optional button indicator drawable from a resource. */
    public void setButtonDrawable(int resId) {
        setButtonDrawable(resId == 0 ? null
                : getResources().getDrawable(resId));
    }

    /** Returns the optional button indicator drawable. */
    public Drawable getButtonDrawable() {
        return mButtonDrawable;
    }

    /** Sets the button indicator tint. */
    public void setButtonTintList(ColorStateList tint) {
        mButtonTintList = tint;
    }

    /** Returns the button indicator tint. */
    public ColorStateList getButtonTintList() {
        return mButtonTintList;
    }

    /** Sets the button indicator tint mode (stored only). */
    public void setButtonTintMode(android.graphics.PorterDuff.Mode mode) {
        // The shell's indicator has no tint pipeline yet.
    }

    /** Returns the button indicator tint mode. */
    public android.graphics.PorterDuff.Mode getButtonTintMode() {
        return android.graphics.PorterDuff.Mode.SRC_IN;
    }

    @Override
    protected int[] onCreateDrawableState(int extraSpace) {
        int[] drawableState = super.onCreateDrawableState(extraSpace + 1);
        if (isChecked()) {
            mergeDrawableStates(drawableState, CHECKED_STATE_SET);
        }
        return drawableState;
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        final Drawable buttonDrawable = mButtonDrawable;
        if (buttonDrawable != null && buttonDrawable.isStateful()
                && buttonDrawable.setState(getDrawableState())) {
            invalidateDrawable(buttonDrawable);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        final Drawable buttonDrawable = mButtonDrawable;
        if (buttonDrawable == null) {
            return;
        }
        final int verticalGravity = getGravity() & Gravity.VERTICAL_GRAVITY_MASK;
        final int drawableHeight = buttonDrawable.getIntrinsicHeight();
        final int drawableWidth = buttonDrawable.getIntrinsicWidth();

        final int top;
        switch (verticalGravity) {
            case Gravity.BOTTOM:
                top = getHeight() - drawableHeight;
                break;
            case Gravity.CENTER_VERTICAL:
                top = (getHeight() - drawableHeight) / 2;
                break;
            default:
                top = 0;
        }
        final int bottom = top + drawableHeight;
        final int left = isLayoutRtl() ? getWidth() - drawableWidth : 0;
        final int right = isLayoutRtl() ? getWidth() : drawableWidth;

        buttonDrawable.setBounds(left, top, right, bottom);
        buttonDrawable.draw(canvas);
    }

    @Override
    public int getCompoundPaddingLeft() {
        int padding = super.getCompoundPaddingLeft();
        if (!isLayoutRtl()) {
            final Drawable buttonDrawable = mButtonDrawable;
            if (buttonDrawable != null) {
                padding += buttonDrawable.getIntrinsicWidth();
            }
        }
        return padding;
    }

    @Override
    public int getCompoundPaddingRight() {
        int padding = super.getCompoundPaddingRight();
        if (isLayoutRtl()) {
            final Drawable buttonDrawable = mButtonDrawable;
            if (buttonDrawable != null) {
                padding += buttonDrawable.getIntrinsicWidth();
            }
        }
        return padding;
    }

    /**
     * Draws the shell's stand-in check box / radio disc. Only
     * {@link CheckBox} and {@link RadioButton} call this, and only when no
     * {@code android:button} drawable resolved; the drawing is not part of
     * AOSP's {@code CompoundButton}.
     */
    void drawFallbackIndicator(Canvas canvas) {
        int size = fallbackIndicatorSize();
        int left = 0;
        int contentHeight = getHeight() - getPaddingTop() - getPaddingBottom();
        int top = getPaddingTop() + Math.max(0, (contentHeight - size) / 2);
        int radius = (int) (size / 5.0f);
        mIndicatorPaint.setStyle(Paint.Style.FILL);
        mIndicatorPaint.setColor(isEnabled() ? mAccentColor : 0xFFBDBDBD);
        if (mChecked) {
            canvas.drawRoundRect(left, top, left + size, top + size, radius,
                    radius, mIndicatorPaint);
            mIndicatorPaint.setColor(0xFFFFFFFF);
            float inset = size / 4.0f;
            if (this instanceof RadioButton) {
                canvas.drawRoundRect(left + inset, top + inset,
                        left + size - inset, top + size - inset,
                        radius / 2.0f, radius / 2.0f, mIndicatorPaint);
            } else {
                canvas.drawRoundRect(left + inset, top + inset,
                        left + size - inset, top + size - inset, radius / 3.0f,
                        radius / 3.0f, mIndicatorPaint);
            }
        } else {
            mIndicatorPaint.setStyle(Paint.Style.STROKE);
            mIndicatorPaint.setStrokeWidth(Math.max(1.0f, size / 12.0f));
            mIndicatorPaint.setColor(isEnabled() ? 0xFF757575 : 0xFFBDBDBD);
            canvas.drawRoundRect(left, top, left + size, top + size, radius,
                    radius, mIndicatorPaint);
        }
    }

    /** The horizontal space the fallback indicator occupies. */
    int fallbackIndicatorSize() {
        float density = getResources().getDisplayMetrics().density;
        return (int) (20.0f * (density > 0.0f ? density : 1.0f));
    }

    /**
     * Whether the shell's stand-in indicator applies to this instance: the
     * platform {@link CheckBox}/{@link RadioButton} and their AppCompat
     * replacements, whose indicator would come from the platform's
     * {@code android:button} default ({@code btn_check_material}/
     * {@code btn_radio_material}, unloadable by the shell). A guest subclass
     * such as Material's {@code Chip} - an {@code AppCompatCheckBox} - manages
     * its own checked rendering through its background, so it must not inherit
     * the substitute.
     */
    boolean tartineDrawsFallbackIndicator() {
        Class<?> type = getClass();
        if (type == CheckBox.class || type == RadioButton.class) {
            return true;
        }
        String name = type.getName();
        return "androidx.appcompat.widget.AppCompatCheckBox".equals(name)
                || "androidx.appcompat.widget.AppCompatRadioButton".equals(name);
    }

    private boolean isLayoutRtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.CompoundButton";
    }
}
