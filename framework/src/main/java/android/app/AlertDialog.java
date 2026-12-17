package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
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
        private int mThemeResId;
        private boolean mCancelable = true;
        private DialogInterface.OnCancelListener mOnCancelListener;
        private DialogInterface.OnDismissListener mOnDismissListener;

        public Builder(Context context) {
            mContext = context;
        }

        public Builder(Context context, int themeResId) {
            mContext = context;
            mThemeResId = themeResId;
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
            AlertDialog dialog = new AlertDialog(mContext, mThemeResId);
            dialog.setCancelable(mCancelable);
            if (mOnCancelListener != null) {
                dialog.setOnCancelListener(mOnCancelListener);
            }
            if (mOnDismissListener != null) {
                dialog.setOnDismissListener(mOnDismissListener);
            }
            // AOSP AlertController builds its views with the dialog's own
            // themed context, so windowTitleStyle, textAppearanceMedium and
            // buttonBarButtonStyle resolve against the dialog theme rather
            // than the calling activity's theme.
            Context context = dialog.getContext();
            int titleStyle = resolveStyle(context, "windowTitleStyle");
            int messageStyle = resolveStyle(context, "textAppearanceMedium");
            int buttonStyle = resolveStyle(context, "buttonBarButtonStyle");
            int titleHeight = resolveDimension(context,
                    "alert_dialog_title_height", 64);
            int buttonBarHeight = resolveDimension(context,
                    "alert_dialog_button_bar_height", 48);

            // AOSP alert_dialog_holo.xml: parentPanel stacks the title,
            // content and button panels vertically with 8dip side margins.
            LinearLayout content = new LinearLayout(context);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(context, 8), 0, dp(context, 8), 0);

            TextView title = null;
            if (mTitle != null) {
                title = titleStyle != 0
                        ? new TextView(context, null, 0, titleStyle)
                        : new TextView(context);
                title.setText(mTitle);
                title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                title.setMinimumHeight(titleHeight);
                title.setPadding(dp(context, 16), 0, dp(context, 16), 0);
                content.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            View body = mView;
            if (body == null && mViewResId != 0) {
                body = LayoutInflater.from(context)
                        .inflate(mViewResId, content, false);
            }
            LinearLayout contentPanel = null;
            if (body != null || mMessage != null || mItems != null) {
                contentPanel = new LinearLayout(context);
                contentPanel.setOrientation(LinearLayout.VERTICAL);
                contentPanel.setMinimumHeight(dp(context, 64));
                if (body != null) {
                    contentPanel.addView(body, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                } else if (mMessage != null) {
                    TextView message = messageStyle != 0
                            ? new TextView(context, null, 0, messageStyle)
                            : new TextView(context);
                    message.setText(mMessage);
                    message.setPadding(dp(context, 16), dp(context, 8),
                            dp(context, 16), dp(context, 8));
                    contentPanel.addView(message,
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                if (mItems != null) {
                    for (int i = 0; i < mItems.length; i++) {
                        final int which = i;
                        Button item = new Button(context);
                        item.setText(mItems[i]);
                        item.setOnClickListener(v -> {
                            if (mItemsListener != null) {
                                mItemsListener.onClick(dialog, which);
                            }
                            dialog.dismiss();
                        });
                        contentPanel.addView(item,
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT));
                    }
                }
                content.addView(contentPanel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            LinearLayout buttons = null;
            if (mNeutralText != null || mNegativeText != null
                    || mPositiveText != null) {
                // AOSP alert_dialog_holo.xml: a horizontal button bar in
                // negative, neutral, positive order.
                buttons = new LinearLayout(context);
                buttons.setOrientation(LinearLayout.HORIZONTAL);
                buttons.setMinimumHeight(buttonBarHeight);
                addButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mNegativeText, mNegativeListener,
                        DialogInterface.BUTTON_NEGATIVE);
                addButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mNeutralText, mNeutralListener,
                        DialogInterface.BUTTON_NEUTRAL);
                addButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mPositiveText, mPositiveListener,
                        DialogInterface.BUTTON_POSITIVE);
                content.addView(buttons, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            stylePanels(context, title, contentPanel, buttons);
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.setContentView(content, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return dialog;
        }

        /** Resolves a theme attribute to the style resource it names. */
        private static int resolveStyle(Context context, String name) {
            int attr = context.getResources().getIdentifier(name, "attr",
                    "android");
            if (attr == 0) {
                return 0;
            }
            TypedValue value = new TypedValue();
            if (!context.getTheme().resolveAttribute(attr, value, true)) {
                return 0;
            }
            return value.resourceId != 0 ? value.resourceId : value.data;
        }

        /** Resolves a framework dimen in pixels, or the fallback in dp. */
        private static int resolveDimension(Context context, String name,
                int fallbackDp) {
            int id = context.getResources().getIdentifier(name, "dimen",
                    "android");
            if (id == 0) {
                return dp(context, fallbackDp);
            }
            return context.getResources().getDimensionPixelSize(id);
        }

        /** AOSP AlertController.setBackground's per-panel drawables. */
        private static void stylePanels(Context context, View title,
                View contentPanel, View buttons) {
            View[] panels = new View[3];
            boolean[] light = new boolean[3];
            int count = 0;
            if (title != null) {
                panels[count] = title;
                count++;
            }
            if (contentPanel != null) {
                panels[count] = contentPanel;
                count++;
            }
            if (buttons != null) {
                panels[count] = buttons;
                light[count] = true;
                count++;
            }
            if (count == 0) {
                return;
            }
            if (count == 1) {
                if (light[0]) {
                    setPanelBackground(panels[0], "fullBright",
                            "popup_full_bright", context);
                } else {
                    setPanelBackground(panels[0], "fullDark",
                            "popup_full_dark", context);
                }
                return;
            }
            for (int i = 0; i < count; i++) {
                String attr;
                String fallback;
                if (i == 0) {
                    attr = light[i] ? "topBright" : "topDark";
                    fallback = light[i] ? "popup_top_bright" : "popup_top_dark";
                } else if (i == count - 1) {
                    if (light[i]) {
                        attr = "bottomMedium";
                        fallback = "popup_bottom_medium";
                    } else {
                        attr = "bottomDark";
                        fallback = "popup_bottom_dark";
                    }
                } else {
                    attr = light[i] ? "centerBright" : "centerDark";
                    fallback = light[i]
                            ? "popup_center_bright" : "popup_center_dark";
                }
                setPanelBackground(panels[i], attr, fallback, context);
            }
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
                Context context, int buttonStyle, int minHeight,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            if (text == null) {
                return;
            }
            // AOSP AlertController.setupButtons inflates button1/2/3 with the
            // dialog theme's buttonBarButtonStyle (Holo: borderless, 14sp).
            Button button = buttonStyle != 0
                    ? new Button(context, null, 0, buttonStyle)
                    : new Button(context);
            button.setText(text);
            button.setGravity(Gravity.CENTER);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.0f);
            button.setMaxLines(2);
            button.setMinimumHeight(minHeight);
            button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                dialog.dismiss();
            });
            parent.addView(button, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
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
