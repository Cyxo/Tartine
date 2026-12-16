package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;

/**
 * Tartine: mutually exclusive radio-button container, mirroring AOSP
 * {@code android.widget.RadioGroup}. Checking one child clears the others and
 * reports the selected id.
 */
public class RadioGroup extends LinearLayout {

    /** {@code android.R.attr.checkedButton} (AOSP {@code RadioGroup.java}). */
    private static final int ATTR_CHECKED_BUTTON = 0x01010148;
    /** {@code android.R.attr.orientation} (AOSP {@code RadioGroup.java}). */
    private static final int ATTR_ORIENTATION = 0x010100C4;

    public interface OnCheckedChangeListener {
        void onCheckedChanged(RadioGroup group, int checkedId);
    }

    private OnCheckedChangeListener mOnCheckedChangeListener;
    private int mCheckedId = View.NO_ID;
    private boolean mProtectFromCheckedChange;

    private final CompoundButton.OnCheckedChangeListener mChildListener =
            new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton button,
                        boolean isChecked) {
                    if (mProtectFromCheckedChange) {
                        return;
                    }
                    if (isChecked) {
                        check(button.getId());
                    } else if (button.getId() == mCheckedId) {
                        mCheckedId = View.NO_ID;
                    }
                }
            };

    public RadioGroup(Context context) {
        this(context, null);
    }

    public RadioGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
        // AOSP read of android:checkedButton happens in the constructor; the
        // child buttons do not exist yet, so the checked state is applied in
        // onFinishInflate (RadioGroup.java :113-137). AOSP also reads the
        // orientation here with a VERTICAL default.
        TypedArray a = context.obtainStyledAttributes(attrs,
                new int[] {ATTR_CHECKED_BUTTON, ATTR_ORIENTATION});
        try {
            final int value = a.getResourceId(0, View.NO_ID);
            if (value != View.NO_ID) {
                mCheckedId = value;
            }
            setOrientation(a.getInt(1, VERTICAL));
        } finally {
            a.recycle();
        }
    }

    public void setOnCheckedChangeListener(
            OnCheckedChangeListener listener) {
        mOnCheckedChangeListener = listener;
    }

    private void setCheckedStateForView(int viewId, boolean checked) {
        View view = findViewById(viewId);
        if (view instanceof RadioButton) {
            ((RadioButton) view).setChecked(checked);
        }
    }

    private void setCheckedId(int id) {
        mCheckedId = id;
        if (mOnCheckedChangeListener != null) {
            mOnCheckedChangeListener.onCheckedChanged(this, mCheckedId);
        }
    }

    public void check(int id) {
        if (id != View.NO_ID && id == mCheckedId) {
            return;
        }
        mProtectFromCheckedChange = true;
        try {
            if (mCheckedId != View.NO_ID) {
                setCheckedStateForView(mCheckedId, false);
            }
            if (id != View.NO_ID) {
                setCheckedStateForView(id, true);
            }
        } finally {
            mProtectFromCheckedChange = false;
        }
        setCheckedId(id);
    }

    /**
     * AOSP checks the {@code android:checkedButton} child once inflation has
     * put it in the hierarchy (RadioGroup.java :144-158); the child listener is
     * muted while the state is set so it is not mistaken for a user choice.
     */
    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (mCheckedId != View.NO_ID) {
            mProtectFromCheckedChange = true;
            setCheckedStateForView(mCheckedId, true);
            mProtectFromCheckedChange = false;
            setCheckedId(mCheckedId);
        }
    }

    public void clearCheck() {
        check(View.NO_ID);
    }

    public int getCheckedRadioButtonId() {
        return mCheckedId;
    }

    @Override
    public void onViewAdded(View child) {
        super.onViewAdded(child);
        if (child instanceof RadioButton) {
            RadioButton button = (RadioButton) child;
            button.setOnCheckedChangeListener(mChildListener);
            if (button.isChecked()) {
                check(button.getId());
            }
        }
    }
}
