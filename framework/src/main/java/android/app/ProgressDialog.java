package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * Tartine: modal progress dialog. It presents a message and a determinate or
 * indeterminate progress bar; the desktop has no separate spinner animation.
 */
public class ProgressDialog extends Dialog {

    public static final int STYLE_SPINNER = 0;
    public static final int STYLE_HORIZONTAL = 1;

    private CharSequence mMessage;
    private int mMax = 100;
    private int mProgress;
    private int mStyle = STYLE_SPINNER;
    private TextView mMessageView;
    private ProgressBar mProgressBar;

    public ProgressDialog(Context context) {
        super(context);
    }

    public ProgressDialog(Context context, int themeResId) {
        super(context, themeResId);
    }

    public static ProgressDialog show(Context context, CharSequence title,
            CharSequence message) {
        return show(context, title, message, false);
    }

    public static ProgressDialog show(Context context, CharSequence title,
            CharSequence message, boolean indeterminate) {
        return show(context, title, message, indeterminate, false);
    }

    public static ProgressDialog show(Context context, CharSequence title,
            CharSequence message, boolean indeterminate, boolean cancelable) {
        ProgressDialog dialog = new ProgressDialog(context);
        dialog.setTitle(title);
        dialog.setMessage(message);
        dialog.setCancelable(cancelable);
        dialog.setIndeterminate(indeterminate);
        dialog.show();
        return dialog;
    }

    public static ProgressDialog show(Context context, CharSequence title,
            CharSequence message, boolean indeterminate, boolean cancelable,
            DialogInterface.OnCancelListener cancelListener) {
        ProgressDialog dialog = show(context, title, message, indeterminate,
                cancelable);
        dialog.setOnCancelListener(cancelListener);
        return dialog;
    }

    public void setMessage(CharSequence message) {
        mMessage = message;
        if (mMessageView != null) {
            mMessageView.setText(message);
        }
    }

    public void setMessage(int messageId) {
        setMessage(getContext().getText(messageId));
    }

    public void setTitle(CharSequence title) {
        super.setTitle(title);
    }

    public void setTitle(int titleId) {
        super.setTitle(titleId);
    }

    public void setProgressStyle(int style) {
        mStyle = style;
    }

    public void setMax(int max) {
        mMax = Math.max(1, max);
        if (mProgressBar != null) {
            mProgressBar.setMax(mMax);
        }
    }

    public int getMax() {
        return mMax;
    }

    public void setProgress(int progress) {
        mProgress = Math.max(0, Math.min(mMax, progress));
        if (mProgressBar != null) {
            mProgressBar.setProgress(mProgress);
        }
    }

    public void incrementProgressBy(int diff) {
        setProgress(mProgress + diff);
    }

    public void setIndeterminate(boolean indeterminate) {
        if (mProgressBar != null) {
            mProgressBar.setIndeterminate(indeterminate);
        }
    }

    public boolean isIndeterminate() {
        return mProgressBar != null && mProgressBar.isIndeterminate();
    }

    @Override
    public void show() {
        if (mMessageView == null) {
            LinearLayout content = new LinearLayout(getContext());
            content.setOrientation(LinearLayout.VERTICAL);
            int padding = (int) (16.0f * getContext().getResources()
                    .getDisplayMetrics().density);
            content.setPadding(padding, padding, padding, padding);
            if (mMessage != null) {
                mMessageView = new TextView(getContext());
                mMessageView.setText(mMessage);
                content.addView(mMessageView);
            }
            mProgressBar = new ProgressBar(getContext());
            mProgressBar.setMax(mMax);
            mProgressBar.setProgress(mProgress);
            mProgressBar.setIndeterminate(mStyle == STYLE_SPINNER);
            content.addView(mProgressBar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            setContentView(content);
        }
        super.show();
    }
}
