package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Tartine: the legacy alert dialog shell. The builder assembles a title,
 * message or custom view, and up to three buttons; showing it uses the same
 * dialog overlay as application dialogs.
 */
public class AlertDialog extends Dialog {

    public static final int THEME_DEVICE_DEFAULT_DARK = 4;
    public static final int THEME_DEVICE_DEFAULT_LIGHT = 5;

    public AlertDialog(Context context) {
        super(context);
    }

    public AlertDialog(Context context, int themeResId) {
        super(context, themeResId);
    }

    protected AlertDialog(Context context, boolean cancelable,
            DialogInterface.OnCancelListener cancelListener) {
        super(context, cancelable, cancelListener);
    }

    public void setMessage(CharSequence message) {
    }

    public void setView(View view) {
        setContentView(view);
    }

    public static class Builder {
        private final Context mContext;
        private CharSequence mTitle;
        private CharSequence mMessage;
        private View mView;
        private int mViewResId;
        private CharSequence mPositiveText;
        private CharSequence mNegativeText;
        private CharSequence mNeutralText;
        private DialogInterface.OnClickListener mPositiveListener;
        private DialogInterface.OnClickListener mNegativeListener;
        private DialogInterface.OnClickListener mNeutralListener;
        private CharSequence[] mItems;
        private DialogInterface.OnClickListener mItemsListener;
        private boolean mCancelable = true;
        private DialogInterface.OnCancelListener mOnCancelListener;
        private DialogInterface.OnDismissListener mOnDismissListener;

        public Builder(Context context) {
            mContext = context;
        }

        public Builder(Context context, int themeResId) {
            mContext = context;
        }

        public Context getContext() {
            return mContext;
        }

        public Builder setTitle(CharSequence title) {
            mTitle = title;
            return this;
        }

        public Builder setTitle(int titleId) {
            mTitle = mContext.getText(titleId);
            return this;
        }

        public Builder setMessage(CharSequence message) {
            mMessage = message;
            return this;
        }

        public Builder setMessage(int messageId) {
            mMessage = mContext.getText(messageId);
            return this;
        }

        public Builder setView(View view) {
            mView = view;
            return this;
        }

        public Builder setView(int layoutResId) {
            mViewResId = layoutResId;
            return this;
        }

        public Builder setIcon(int iconId) {
            return this;
        }

        public Builder setIcon(android.graphics.drawable.Drawable icon) {
            return this;
        }

        public Builder setCancelable(boolean cancelable) {
            mCancelable = cancelable;
            return this;
        }

        public Builder setPositiveButton(CharSequence text,
                DialogInterface.OnClickListener listener) {
            mPositiveText = text;
            mPositiveListener = listener;
            return this;
        }

        public Builder setPositiveButton(int textId,
                DialogInterface.OnClickListener listener) {
            return setPositiveButton(mContext.getText(textId), listener);
        }

        public Builder setNegativeButton(CharSequence text,
                DialogInterface.OnClickListener listener) {
            mNegativeText = text;
            mNegativeListener = listener;
            return this;
        }

        public Builder setNegativeButton(int textId,
                DialogInterface.OnClickListener listener) {
            return setNegativeButton(mContext.getText(textId), listener);
        }

        public Builder setNeutralButton(CharSequence text,
                DialogInterface.OnClickListener listener) {
            mNeutralText = text;
            mNeutralListener = listener;
            return this;
        }

        public Builder setNeutralButton(int textId,
                DialogInterface.OnClickListener listener) {
            return setNeutralButton(mContext.getText(textId), listener);
        }

        public Builder setItems(CharSequence[] items,
                DialogInterface.OnClickListener listener) {
            mItems = items;
            mItemsListener = listener;
            return this;
        }

        public Builder setItems(int itemsId,
                DialogInterface.OnClickListener listener) {
            return this;
        }

        public Builder setSingleChoiceItems(CharSequence[] items,
                int checkedItem, DialogInterface.OnClickListener listener) {
            mItems = items;
            mItemsListener = listener;
            return this;
        }

        public Builder setMultiChoiceItems(CharSequence[] items,
                boolean[] checkedItems,
                DialogInterface.OnMultiChoiceClickListener listener) {
            mItems = items;
            return this;
        }

        public Builder setOnCancelListener(
                DialogInterface.OnCancelListener listener) {
            mOnCancelListener = listener;
            return this;
        }

        public Builder setOnDismissListener(
                DialogInterface.OnDismissListener listener) {
            mOnDismissListener = listener;
            return this;
        }

        public AlertDialog create() {
            AlertDialog dialog = new AlertDialog(mContext);
            dialog.setCancelable(mCancelable);
            if (mOnCancelListener != null) {
                dialog.setOnCancelListener(mOnCancelListener);
            }
            if (mOnDismissListener != null) {
                dialog.setOnDismissListener(mOnDismissListener);
            }
            LinearLayout content = new LinearLayout(mContext);
            content.setOrientation(LinearLayout.VERTICAL);
            int padding = (int) (16.0f * mContext.getResources()
                    .getDisplayMetrics().density);
            content.setPadding(padding, padding, padding, padding);
            if (mTitle != null) {
                TextView title = new TextView(mContext);
                title.setText(mTitle);
                title.setTextSize(20.0f);
                content.addView(title);
            }
            View body = mView;
            if (body == null && mViewResId != 0) {
                body = android.view.LayoutInflater.from(mContext)
                        .inflate(mViewResId, content, false);
            }
            if (body != null) {
                content.addView(body);
            } else if (mMessage != null) {
                TextView message = new TextView(mContext);
                message.setText(mMessage);
                content.addView(message);
            }
            if (mItems != null) {
                for (int i = 0; i < mItems.length; i++) {
                    final int which = i;
                    Button item = new Button(mContext);
                    item.setText(mItems[i]);
                    item.setOnClickListener(v -> {
                        if (mItemsListener != null) {
                            mItemsListener.onClick(dialog, which);
                        }
                        dialog.dismiss();
                    });
                    content.addView(item);
                }
            }
            addButton(content, dialog, mNeutralText, mNeutralListener,
                    DialogInterface.BUTTON_NEUTRAL);
            addButton(content, dialog, mNegativeText, mNegativeListener,
                    DialogInterface.BUTTON_NEGATIVE);
            addButton(content, dialog, mPositiveText, mPositiveListener,
                    DialogInterface.BUTTON_POSITIVE);
            dialog.setContentView(content);
            return dialog;
        }

        private void addButton(LinearLayout parent, AlertDialog dialog,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            if (text == null) {
                return;
            }
            Button button = new Button(mContext);
            button.setText(text);
            button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                dialog.dismiss();
            });
            parent.addView(button, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        public AlertDialog show() {
            AlertDialog dialog = create();
            dialog.show();
            return dialog;
        }
    }
}
