package android.preference;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tartine: a persisted checkbox preference row. */
public class CheckBoxPreference extends Preference {

    private boolean mChecked;

    public CheckBoxPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        mChecked = getPersistedBoolean(false);
    }

    public boolean isChecked() {
        return mChecked;
    }

    public void setChecked(boolean checked) {
        mChecked = checked;
        persistBoolean(checked);
        notifyChanged();
    }

    @Override
    public View getView(View convertView, ViewGroup parent) {
        LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (12.0f * mContext.getResources()
                .getDisplayMetrics().density);
        row.setPadding(padding, padding, padding, padding);
        CheckBox box = new CheckBox(mContext);
        box.setText(getTitle());
        box.setChecked(mChecked);
        box.setOnCheckedChangeListener((button, checked) -> setChecked(checked));
        row.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        if (getSummary() != null) {
            TextView summary = new TextView(mContext);
            summary.setText(getSummary());
            summary.setPadding((int) (36.0f * mContext.getResources()
                    .getDisplayMetrics().density), 0, 0, 0);
            row.addView(summary, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return row;
    }

    @Override
    public boolean performClick() {
        setChecked(!mChecked);
        return true;
    }
}
