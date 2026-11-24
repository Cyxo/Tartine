package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;

/**
 * AOSP {@code android.widget.AutoCompleteTextView}, reduced to the editable
 * text surface plus the popup-state contract: the suggestion dropdown is not
 * rendered yet, so {@link #isPopupShowing()} answers {@code false} and the
 * show/dismiss calls are no-ops.
 *
 * <p>The class's existence is itself linkage Material relies on:
 * {@code TextInputLayout.getEditTextBoxBackground} and the dropdown
 * end-icon delegate test {@code editText instanceof AutoCompleteTextView},
 * so a guest layout without this class fails to load even when no dropdown
 * is used.
 */
public class AutoCompleteTextView extends EditText {

    /** {@code android.R.attr.autoCompleteTextViewStyle}. */
    private static final int AUTO_COMPLETE_TEXT_VIEW_STYLE = 0x0101006B;

    /** AOSP {@code AutoCompleteTextView.OnDismissListener}. */
    public interface OnDismissListener {
        /** Called when the dropdown popup is dismissed. */
        void onDismiss();
    }

    private int mThreshold = 2;
    private Drawable mDropDownBackground;
    private OnDismissListener mOnDismissListener;

    public AutoCompleteTextView(Context context) {
        this(context, null);
    }

    public AutoCompleteTextView(Context context, AttributeSet attrs) {
        this(context, attrs, AUTO_COMPLETE_TEXT_VIEW_STYLE);
    }

    public AutoCompleteTextView(Context context, AttributeSet attrs,
            int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public AutoCompleteTextView(Context context, AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    /** Sets how many characters the user must type before suggestions show. */
    public void setThreshold(int threshold) {
        if (threshold <= 0) {
            threshold = 1;
        }
        mThreshold = threshold;
    }

    /** Returns the suggestion threshold. */
    public int getThreshold() {
        return mThreshold;
    }

    /** Sets the dropdown background drawable. */
    public void setDropDownBackgroundDrawable(Drawable background) {
        mDropDownBackground = background;
    }

    /** Returns the dropdown background drawable, or {@code null}. */
    public Drawable getDropDownBackground() {
        return mDropDownBackground;
    }

    /** Registers the popup dismissal listener. */
    public void setOnDismissListener(OnDismissListener listener) {
        mOnDismissListener = listener;
    }

    /**
     * Returns the registered dismissal listener. AOSP has no public getter;
     * kept for the guest callers that read the mirrored field.
     */
    public OnDismissListener getOnDismissListener() {
        return mOnDismissListener;
    }

    /** No dropdown popup exists yet, so nothing is showing. */
    public boolean isPopupShowing() {
        return false;
    }

    /** Shows the dropdown popup (no-op until the popup window is ported). */
    public void showDropDown() {
        // no dropdown rendering yet
    }

    /** Dismisses the dropdown popup (no-op until it is ported). */
    public void dismissDropDown() {
        // no dropdown rendering yet
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.AutoCompleteTextView";
    }
}