package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.Gravity;

/**
 * AOSP {@code android.widget.Button}: a {@link TextView} whose clickable,
 * focusable, centered, single-line presentation comes entirely from the
 * theme's {@code buttonStyle}. App styles — Material's included — own those
 * attributes. The platform {@code Widget.Button} style table is not bundled,
 * so its one layout-visible default, {@code android:gravity=center}, is
 * supplied here; any gravity the app or its theme resolves still wins.
 */
public class Button extends TextView {

    private static final int BUTTON_STYLE = 0x01010048;
    private static final int ATTR_GRAVITY = 0x010100AF;

    public Button(Context context) {
        this(context, null);
    }

    public Button(Context context, AttributeSet attrs) {
        this(context, attrs, BUTTON_STYLE);
    }

    public Button(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public Button(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        applyPlatformGravity(context, attrs, defStyleAttr, defStyleRes);
    }

    /**
     * Platform {@code Widget.Button} carries
     * {@code android:gravity=center_vertical|center_horizontal}. Because the
     * {@code android} package's style bags are not part of the installed APK,
     * a button whose whole style chain comes from the app (Material's chain
     * stops at the platform parent) would otherwise keep TextView's
     * top/start default and draw its label left-aligned.
     */
    private void applyPlatformGravity(Context context, AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        TypedArray a = context.obtainStyledAttributes(attrs,
                new int[] {ATTR_GRAVITY}, defStyleAttr, defStyleRes);
        try {
            if (!a.hasValue(0)) {
                setGravity(Gravity.CENTER);
            }
        } finally {
            a.recycle();
        }
    }
}
