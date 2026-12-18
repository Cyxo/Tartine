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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
            LinearLayout content = usesHoloLayout(context)
                    ? createHoloContent(context, dialog)
                    : createClassicContent(context, dialog);
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.setContentView(content, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return dialog;
        }

        /**
         * AOSP AlertController's mAlertDialogLayout: {@code AlertDialog.Holo}
         * sets {@code android:layout=@layout/alert_dialog_holo}; the classic
         * {@code AlertDialog} style leaves it unset, defaulting to
         * {@code alert_dialog}.
         */
        private static boolean usesHoloLayout(Context context) {
            int styleAttr = context.getResources().getIdentifier(
                    "alertDialogStyle", "attr", "android");
            int layoutAttr = context.getResources().getIdentifier(
                    "layout", "attr", "android");
            int holoLayout = context.getResources().getIdentifier(
                    "alert_dialog_holo", "layout", "android");
            if (styleAttr == 0 || layoutAttr == 0 || holoLayout == 0) {
                return false;
            }
            TypedValue style = new TypedValue();
            if (!context.getTheme().resolveAttribute(styleAttr, style, true)) {
                return false;
            }
            int styleId = style.resourceId != 0 ? style.resourceId : style.data;
            if (styleId == 0) {
                return false;
            }
            TypedArray a = context.obtainStyledAttributes(styleId,
                    new int[] {layoutAttr});
            int layoutId;
            try {
                layoutId = a.getResourceId(0, 0);
            } finally {
                a.recycle();
            }
            return layoutId == holoLayout;
        }

        /** AOSP alert_dialog_holo.xml (android-14.0.0_r1). */
        private LinearLayout createHoloContent(Context context,
                AlertDialog dialog) {
            int titleStyle = resolveStyle(context, "windowTitleStyle");
            int messageStyle = resolveStyle(context, "textAppearanceMedium");
            int buttonStyle = resolveStyle(context, "buttonBarButtonStyle");
            int titleHeight = resolveDimension(context,
                    "alert_dialog_title_height", 64);
            int buttonBarHeight = resolveDimension(context,
                    "alert_dialog_button_bar_height", 48);

            // Parent panel stacks the title, content and button panels
            // vertically with 8dip side margins.
            LinearLayout content = new LinearLayout(context);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(context, 8), 0, dp(context, 8), 0);

            TextView title = null;
            if (mTitle != null) {
                title = styledTextView(context, titleStyle, mTitle);
                title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                title.setMinimumHeight(titleHeight);
                title.setPadding(dp(context, 16), 0, dp(context, 16), 0);
                content.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            View body = inflateBody(context, content);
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
                    TextView message = styledTextView(context, messageStyle,
                            mMessage);
                    message.setPadding(dp(context, 16), dp(context, 8),
                            dp(context, 16), dp(context, 8));
                    contentPanel.addView(message,
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                addItems(context, contentPanel, dialog);
                content.addView(contentPanel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            LinearLayout buttons = null;
            if (hasButtons()) {
                // AOSP alert_dialog_holo.xml: a horizontal button bar in
                // negative, neutral, positive order.
                buttons = new LinearLayout(context);
                buttons.setOrientation(LinearLayout.HORIZONTAL);
                buttons.setMinimumHeight(buttonBarHeight);
                addHoloButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mNegativeText, mNegativeListener,
                        DialogInterface.BUTTON_NEGATIVE);
                addHoloButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mNeutralText, mNeutralListener,
                        DialogInterface.BUTTON_NEUTRAL);
                addHoloButton(buttons, dialog, context, buttonStyle,
                        buttonBarHeight, mPositiveText, mPositiveListener,
                        DialogInterface.BUTTON_POSITIVE);
                content.addView(buttons, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            stylePanels(context, title, contentPanel, buttons);
            return content;
        }

        /** AOSP alert_dialog.xml (android-14.0.0_r1). */
        private LinearLayout createClassicContent(Context context,
                AlertDialog dialog) {
            int titleStyle = resolveStyle(context, "textAppearanceLarge");
            int messageStyle = resolveStyle(context, "textAppearanceMedium");
            int buttonStyle = resolveStyle(context, "buttonBarButtonStyle");

            // parentPanel padding: top 9dip, bottom 3dip, start 3dip,
            // end 1dip.
            LinearLayout parent = new LinearLayout(context);
            parent.setOrientation(LinearLayout.VERTICAL);
            parent.setPadding(dp(context, 3), dp(context, 9),
                    dp(context, 1), dp(context, 3));

            LinearLayout topPanel = null;
            if (mTitle != null) {
                // topPanel minHeight 54dip; title_template margins top 6dip,
                // bottom 9dip and 10dip on both sides.
                topPanel = new LinearLayout(context);
                topPanel.setOrientation(LinearLayout.VERTICAL);
                topPanel.setMinimumHeight(dp(context, 54));
                LinearLayout titleTemplate = new LinearLayout(context);
                titleTemplate.setOrientation(LinearLayout.HORIZONTAL);
                titleTemplate.setGravity(Gravity.CENTER_VERTICAL);
                TextView title = styledTextView(context, titleStyle, mTitle);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                titleTemplate.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                LinearLayout.LayoutParams templateParams =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                templateParams.setMargins(dp(context, 10), dp(context, 6),
                        dp(context, 10), dp(context, 9));
                topPanel.addView(titleTemplate, templateParams);
                parent.addView(topPanel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            // customPanel holds a custom view with 5dip top and bottom
            // padding and weight 1.
            View body = inflateBody(context, parent);
            if (body != null) {
                FrameLayout customPanel = new FrameLayout(context);
                customPanel.setPadding(0, dp(context, 5), 0, dp(context, 5));
                customPanel.addView(body, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                parent.addView(customPanel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
            }

            // contentPanel holds a ScrollView (padding 14/2/10/12) around
            // the message (padding 5dip), with weight 1 and no minHeight.
            LinearLayout contentPanel = null;
            if (mMessage != null || mItems != null) {
                contentPanel = new LinearLayout(context);
                contentPanel.setOrientation(LinearLayout.VERTICAL);
                if (mMessage != null) {
                    ScrollView scroll = new ScrollView(context);
                    scroll.setPadding(dp(context, 14), dp(context, 2),
                            dp(context, 10), dp(context, 12));
                    TextView message = styledTextView(context, messageStyle,
                            mMessage);
                    message.setPadding(dp(context, 5), dp(context, 5),
                            dp(context, 5), dp(context, 5));
                    scroll.addView(message, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                    contentPanel.addView(scroll,
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                addItems(context, contentPanel, dialog);
                parent.addView(contentPanel, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
            }

            LinearLayout buttons = null;
            if (hasButtons()) {
                buttons = createClassicButtons(context, dialog, buttonStyle);
                parent.addView(buttons, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            stylePanels(context, topPanel, contentPanel, buttons);
            return parent;
        }

        /** AOSP alert_dialog.xml buttonPanel and buttonBar. */
        private LinearLayout createClassicButtons(Context context,
                AlertDialog dialog, int buttonStyle) {
            LinearLayout buttonPanel = new LinearLayout(context);
            buttonPanel.setOrientation(LinearLayout.VERTICAL);
            buttonPanel.setMinimumHeight(dp(context, 54));

            LinearLayout buttonBar = new LinearLayout(context);
            buttonBar.setOrientation(LinearLayout.HORIZONTAL);
            buttonBar.setMeasureWithLargestChildEnabled(true);
            // ButtonBar's 1dip bottom padding, overridden top 4dip and
            // start/end 2dip by the layout element.
            buttonBar.setPadding(dp(context, 2), dp(context, 4),
                    dp(context, 2), dp(context, 1));
            Drawable barBackground = styleBackground(context,
                    resolveStyle(context, "buttonBarStyle"));
            if (barBackground != null) {
                buttonBar.setBackground(barBackground);
            }

            // AOSP alert_dialog.xml spacer1/spacer2 are empty horizontal
            // LinearLayouts, not plain Views: ButtonBar's
            // measureWithLargestChild measures weighted children through
            // those layout nodes.
            LinearLayout leftSpacer = new LinearLayout(context);
            leftSpacer.setOrientation(LinearLayout.HORIZONTAL);
            leftSpacer.setVisibility(View.GONE);
            buttonBar.addView(leftSpacer, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.25f));

            Button positive = addClassicButton(buttonBar, dialog, context,
                    buttonStyle, mPositiveText, mPositiveListener,
                    DialogInterface.BUTTON_POSITIVE);
            Button neutral = addClassicButton(buttonBar, dialog, context,
                    buttonStyle, mNeutralText, mNeutralListener,
                    DialogInterface.BUTTON_NEUTRAL);
            Button negative = addClassicButton(buttonBar, dialog, context,
                    buttonStyle, mNegativeText, mNegativeListener,
                    DialogInterface.BUTTON_NEGATIVE);

            LinearLayout rightSpacer = new LinearLayout(context);
            rightSpacer.setOrientation(LinearLayout.HORIZONTAL);
            rightSpacer.setVisibility(View.GONE);
            buttonBar.addView(rightSpacer, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.25f));

            int count = (mPositiveText != null ? 1 : 0)
                    + (mNeutralText != null ? 1 : 0)
                    + (mNegativeText != null ? 1 : 0);
            if (count == 1) {
                // AOSP AlertController.centerButton: a single classic
                // button expands to 50% of the bar with the spacers visible.
                Button only = positive != null ? positive
                        : (neutral != null ? neutral : negative);
                LinearLayout.LayoutParams params =
                        (LinearLayout.LayoutParams) only.getLayoutParams();
                params.gravity = Gravity.CENTER_HORIZONTAL;
                params.weight = 0.5f;
                only.setLayoutParams(params);
                leftSpacer.setVisibility(View.VISIBLE);
                rightSpacer.setVisibility(View.VISIBLE);
            }
            buttonPanel.addView(buttonBar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return buttonPanel;
        }

        private boolean hasButtons() {
            return mNeutralText != null || mNegativeText != null
                    || mPositiveText != null;
        }

        private View inflateBody(Context context, ViewGroup parent) {
            if (mView != null) {
                return mView;
            }
            if (mViewResId != 0) {
                return LayoutInflater.from(context)
                        .inflate(mViewResId, parent, false);
            }
            return null;
        }

        private void addItems(Context context, LinearLayout panel,
                AlertDialog dialog) {
            if (mItems == null) {
                return;
            }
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
                panel.addView(item, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        private static TextView styledTextView(Context context, int style,
                CharSequence text) {
            TextView view = style != 0
                    ? new TextView(context, null, 0, style)
                    : new TextView(context);
            view.setText(text);
            return view;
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

        private static Drawable styleBackground(Context context, int styleId) {
            if (styleId == 0) {
                return null;
            }
            TypedArray a = context.obtainStyledAttributes(styleId,
                    new int[] {0x010100D4});
            try {
                return a.getDrawable(0);
            } finally {
                a.recycle();
            }
        }

        private void addHoloButton(LinearLayout parent, AlertDialog dialog,
                Context context, int buttonStyle, int minHeight,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            // AOSP AlertController.setupButtons inflates button1/2/3 with the
            // dialog theme's buttonBarButtonStyle (Holo: borderless, 14sp)
            // and Holo's layout imposes the 48dip minimum height.
            Button button = createButton(dialog, context, buttonStyle,
                    minHeight, 14.0f, text, listener, which);
            if (button != null) {
                parent.addView(button, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
            }
        }

        private Button addClassicButton(LinearLayout parent,
                AlertDialog dialog, Context context, int buttonStyle,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            // Classic button1/button3/button2 use
            // ?buttonBarButtonStyle -> ?buttonStyle -> Widget.Button, with
            // no textSize or minHeight set by the layout.
            Button button = createButton(dialog, context, buttonStyle,
                    0, 0.0f, text, listener, which);
            if (button != null) {
                parent.addView(button, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
            }
            return button;
        }

        private Button createButton(AlertDialog dialog, Context context,
                int buttonStyle, int minHeight, float textSizeSp,
                CharSequence text, DialogInterface.OnClickListener listener,
                int which) {
            if (text == null) {
                return null;
            }
            Button button = buttonStyle != 0
                    ? new Button(context, null, 0, buttonStyle)
                    : new Button(context);
            button.setText(text);
            button.setGravity(Gravity.CENTER);
            if (textSizeSp > 0.0f) {
                button.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
            }
            button.setMaxLines(2);
            if (minHeight > 0) {
                button.setMinimumHeight(minHeight);
            }
            button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                dialog.dismiss();
            });
            return button;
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
