package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

/**
 * Tartine: mutually exclusive radio-button container, mirroring AOSP
 * {@code android.widget.RadioGroup}. Checking one child clears the others and
 * reports the selected id.
 */
public class RadioGroup extends LinearLayout {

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
    }

    public void setOnCheckedChangeListener(
            OnCheckedChangeListener listener) {
        mOnCheckedChangeListener = listener;
    }

    public void check(int id) {
        if (id != View.NO_ID && id == mCheckedId) {
            return;
        }
        mProtectFromCheckedChange = true;
        try {
            if (mCheckedId != View.NO_ID) {
                RadioButton previous = findViewById(mCheckedId);
                if (previous != null) {
                    previous.setChecked(false);
                }
            }
            RadioButton selected = id == View.NO_ID ? null
                    : findViewById(id);
            if (selected != null) {
                selected.setChecked(true);
            }
            mCheckedId = selected == null ? View.NO_ID : id;
        } finally {
            mProtectFromCheckedChange = false;
        }
        if (mOnCheckedChangeListener != null) {
            mOnCheckedChangeListener.onCheckedChanged(this, mCheckedId);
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
