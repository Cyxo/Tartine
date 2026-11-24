package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;

/**
 * AOSP {@code android.widget.RadioButton}: a {@link CompoundButton} whose
 * default indicator is the round radio disc. Mutual exclusion is owned by
 * {@link RadioGroup}. The platform's {@code btn_radio_material} bitmap is not
 * loadable by the shell, so when the style/app resolves no {@code android:button}
 * drawable a drawn stand-in is used (see
 * {@link CompoundButton#drawFallbackIndicator}); it is scoped to the platform
 * class and its AppCompat replacement (see
 * {@link CompoundButton#tartineDrawsFallbackIndicator()}).
 */
public class RadioButton extends CompoundButton {

    private static final int RADIO_BUTTON_STYLE = 0x0101007E;

    public RadioButton(Context context) {
        this(context, null);
    }

    public RadioButton(Context context, AttributeSet attrs) {
        this(context, attrs, RADIO_BUTTON_STYLE);
    }

    public RadioButton(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public RadioButton(Context context, AttributeSet attrs, int defStyleAttr,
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
        return "android.widget.RadioButton";
    }
}
