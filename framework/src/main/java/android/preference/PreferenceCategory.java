package android.preference;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tartine: a titled section in a preference screen. */
public class PreferenceCategory extends PreferenceGroup {

    public PreferenceCategory(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected View createRow() {
        LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (12.0f * mContext.getResources()
                .getDisplayMetrics().density);
        row.setPadding(padding, padding, padding, padding);
        TextView title = new TextView(mContext);
        title.setTag("tartine-preference-title");
        title.setTextSize(20.0f);
        title.setPadding((int) (8.0f * mContext.getResources()
                .getDisplayMetrics().density), 0, 0, 0);
        row.addView(title);
        return row;
    }

    @Override
    protected void bind(View view) {
        TextView title = view.findViewWithTag("tartine-preference-title");
        if (title != null) {
            title.setText(getTitle());
        }
    }
}
