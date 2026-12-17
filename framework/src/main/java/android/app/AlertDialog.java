package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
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

    /** AOSP android.R.attr.alertDialogTheme. */
    private static final int ATTR_ALERT_DIALOG_THEME = 0x01010309;

    public AlertDialog(Context context) {
        this(context, 0);
    }

    public AlertDialog(Context context, int themeResId) {
        super(context, resolveDialogTheme(context, themeResId));
        // AOSP AlertController uses a custom title, never a window title.
        requestWindowFeature(Window.FEATURE_NO_TITLE);
    }

    /** AOSP AlertDialog.resolveDialogTheme's ordinary resource-id path. */
    private static int resolveDialogTheme(Context context, int themeResId) {
        if (themeResId != 0) {
            return themeResId;
        }
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(ATTR_ALERT_DIALOG_THEME, value, true);
        return value.resourceId != 0 ? value.resourceId : value.data;
    }

    protected AlertDialog(Context context, boolean cancelable,
            DialogInterface.OnCancelListener cancelListener) {
        this(context);
        setCancelable(cancelable);
        setOnCancelListener(cancelListener);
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
            if (mTitle != null) {
                TextView title = new TextView(mContext);
                title.setText(mTitle);
                title.setTextSize(20.0f);
                title.setGravity(Gravity.CENTER_VERTICAL);
                title.setMinimumHeight(dp(mContext, 54));
                setPanelBackground(title, "topDark", "popup_top_dark",
                        dialog.getContext());
                title.setPadding(dp(mContext, 16), dp(mContext, 6),
                        dp(mContext, 16), dp(mContext, 9));
                content.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            View body = mView;
            if (body == null && mViewResId != 0) {
                body = android.view.LayoutInflater.from(mContext)
                        .inflate(mViewResId, content, false);
            }
            if (body != null) {
                setPanelBackground(body, "centerDark", "popup_center_dark",
                        dialog.getContext());
                content.addView(body, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            } else if (mMessage != null) {
                TextView message = new TextView(mContext);
                message.setText(mMessage);
                setPanelBackground(message, "centerDark", "popup_center_dark",
                        dialog.getContext());
                message.setPadding(dp(mContext, 20), dp(mContext, 12),
                        dp(mContext, 20), dp(mContext, 16));
                content.addView(message, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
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
                    content.addView(item, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                }
            }
            if (mNeutralText != null || mNegativeText != null
                    || mPositiveText != null) {
                // AOSP alert_dialog.xml's button panel is 54dip high and its
                // Holo buttons have a 48dip minimum (android-14.0.0_r1
                // core/res/res/layout/alert_dialog.xml and values/styles_holo.xml).
                LinearLayout buttons = new LinearLayout(mContext);
                buttons.setOrientation(LinearLayout.HORIZONTAL);
                int buttonPanelHeight = dp(mContext, 54);
                buttons.setMinimumHeight(buttonPanelHeight);
                setPanelBackground(buttons, "bottomMedium", "popup_bottom_medium",
                        dialog.getContext());
                addButton(buttons, dialog, mNeutralText, mNeutralListener,
                        DialogInterface.BUTTON_NEUTRAL);
                addButton(buttons, dialog, mNegativeText, mNegativeListener,
                        DialogInterface.BUTTON_NEGATIVE);
                addButton(buttons, dialog, mPositiveText, mPositiveListener,
                        DialogInterface.BUTTON_POSITIVE);
                content.addView(buttons, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.setContentView(content, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return dialog;
        }

        /** AOSP AlertController.setBackground's per-panel drawables. */
        private static void setPanelBackground(View panel, String attribute,
                String fallback, Context context) {
            int styleAttr = context.getResources().getIdentifier(
                    "alertDialogStyle", "attr", "android");
            int panelAttr = context.getResources().getIdentifier(
                    attribute, "attr", "android");
            if (styleAttr != 0 && panelAttr != 0) {
                TypedValue style = new TypedValue();
                if (context.getTheme().resolveAttribute(styleAttr, style, true)) {
                    int styleId = style.resourceId != 0 ? style.resourceId : style.data;
                    TypedArray a = context.obtainStyledAttributes(styleId,
                            new int[] {panelAttr});
                    try {
                        Drawable drawable = a.getDrawable(0);
                        if (drawable != null) {
                            panel.setBackground(drawable);
                            return;
                        }
                    } finally {
                        a.recycle();
                    }
                }
            }
            int fallbackId = context.getResources().getIdentifier(
                    fallback, "drawable", "android");
            if (fallbackId != 0) {
                panel.setBackgroundResource(fallbackId);
            }
        }

        private void addButton(LinearLayout parent, AlertDialog dialog,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            if (text == null) {
                return;
            }
            Button button = new Button(mContext);
            button.setText(text);
            button.setGravity(Gravity.CENTER);
            button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                dialog.dismiss();
            });
            parent.addView(button, new LinearLayout.LayoutParams(0,
                    dp(mContext, 48), 1.0f));
        }

        private static int dp(Context context, int value) {
            return Math.round(value * context.getResources()
                    .getDisplayMetrics().density);
        }

        public AlertDialog show() {
            AlertDialog dialog = create();
            dialog.show();
            return dialog;
        }
    }
}
