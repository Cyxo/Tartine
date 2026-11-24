package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;

/**
 * AOSP {@code android.widget.CheckBox}: a {@link CompoundButton} whose default
 * indicator is the square check box. The platform's {@code btn_check_material}
 * bitmap is not loadable by the shell, so when the style/app resolves no
 * {@code android:button} drawable a drawn stand-in is used (see
 * {@link CompoundButton#drawFallbackIndicator}); it is scoped to the platform
 * class and its AppCompat replacement (see
 * {@link CompoundButton#tartineDrawsFallbackIndicator()}).
 */
public class CheckBox extends CompoundButton {

    private static final int CHECKBOX_STYLE = 0x0101006C;

    public CheckBox(Context context) {
        this(context, null);
    }

    public CheckBox(Context context, AttributeSet attrs) {
        this(context, attrs, CHECKBOX_STYLE);
    }

    public CheckBox(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public CheckBox(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getButtonDrawable() == null && tartineDrawsFallbackIndicator()) {
            drawFallbackIndicator(canvas);
        }
    }

    @Override
    public int getCompoundPaddingLeft() {
        int padding = super.getCompoundPaddingLeft();
        if (getButtonDrawable() == null && tartineDrawsFallbackIndicator()) {
            padding += fallbackIndicatorSize()
                    + (int) (4.0f * getResources().getDisplayMetrics().density);
        }
        return padding;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.CheckBox";
    }
}
