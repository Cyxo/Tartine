package android.preference;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Tartine: preference whose click opens a dialog subclass content view. The
 * dialog's positive button closes it and calls {@link #onDialogClosed}.
 */
public class DialogPreference extends Preference {

    private Dialog mDialog;
    private int mDialogLayoutRes;
    private CharSequence mDialogTitle;
    private CharSequence mDialogMessage;
    private CharSequence mPositiveButtonText;
    private CharSequence mNegativeButtonText;

    public DialogPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setDialogLayoutResource(int resId) {
        mDialogLayoutRes = resId;
    }

    public int getDialogLayoutResource() {
        return mDialogLayoutRes;
    }

    public void setDialogTitle(CharSequence title) {
        mDialogTitle = title;
    }

    public void setDialogTitle(int resId) {
        setDialogTitle(getContext().getText(resId));
    }

    public void setDialogMessage(CharSequence message) {
        mDialogMessage = message;
    }

    public void setDialogMessage(int resId) {
        setDialogMessage(getContext().getText(resId));
    }

    public void setPositiveButtonText(CharSequence text) {
        mPositiveButtonText = text;
    }

    public void setNegativeButtonText(CharSequence text) {
        mNegativeButtonText = text;
    }

    public Dialog getDialog() {
        return mDialog;
    }

    public void showDialog(Bundle state) {
        if (mDialog == null) {
            mDialog = new Dialog(getContext());
            LinearLayout content = new LinearLayout(getContext());
            content.setOrientation(LinearLayout.VERTICAL);
            int padding = (int) (16.0f * getContext().getResources()
                    .getDisplayMetrics().density);
            content.setPadding(padding, padding, padding, padding);
            if (mDialogTitle != null) {
                TextView title = new TextView(getContext());
                title.setText(mDialogTitle);
                title.setTextSize(20.0f);
                content.addView(title);
            }
            View body = null;
            if (mDialogLayoutRes != 0) {
                body = LayoutInflater.from(getContext()).inflate(
                        mDialogLayoutRes, content, false);
                content.addView(body);
            } else if (mDialogMessage != null) {
                TextView message = new TextView(getContext());
                message.setText(mDialogMessage);
                content.addView(message);
            }
            Button positive = new Button(getContext());
            positive.setText(mPositiveButtonText == null ? "OK"
                    : mPositiveButtonText);
            positive.setOnClickListener(v -> {
                onDialogClosed(true);
                mDialog.dismiss();
            });
            content.addView(positive);
            mDialog.setContentView(content);
            if (body != null) {
                onBindDialogView(body);
            }
        }
        mDialog.show();
    }

    protected void onBindDialogView(View view) {
    }

    protected void onDialogClosed(boolean positiveResult) {
    }

    protected void onPrepareDialog(View view) {
    }

    @Override
    public boolean performClick() {
        showDialog(null);
        return true;
    }
}
