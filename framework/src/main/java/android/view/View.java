package android.view;

import android.animation.StateListAnimator;
import android.app.jank.AppJankStats;
import android.content.ClipData;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.credentials.GetCredentialException;
import android.credentials.GetCredentialRequest;
import android.credentials.GetCredentialResponse;
import android.graphics.Bitmap;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.OutcomeReceiver;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.LongSparseArray;
import android.util.Property;
import android.util.SparseArray;
import android.util.StateSet;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityEventSource;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;
import android.view.animation.Animation;
import android.view.animation.Transformation;
import android.view.autofill.AutofillId;
import android.view.autofill.AutofillValue;
import android.view.contentcapture.ContentCaptureSession;
import android.view.displayhash.DisplayHashResultCallback;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.translation.TranslationCapability;
import android.view.translation.ViewTranslationCallback;
import android.view.translation.ViewTranslationRequest;
import android.view.translation.ViewTranslationResponse;
import android.window.OnBackInvokedDispatcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

    public class View implements AccessibilityEventSource, Drawable.Callback, KeyEvent.Callback {

    private KeyEvent.DispatcherState mKeyDispatcherState;

    public static final int ACCESSIBILITY_DATA_SENSITIVE_AUTO = 0;
    public static final int ACCESSIBILITY_DATA_SENSITIVE_NO = 2;
    public static final int ACCESSIBILITY_DATA_SENSITIVE_YES = 1;
    public static final int ACCESSIBILITY_LIVE_REGION_ASSERTIVE = 2;
    public static final int ACCESSIBILITY_LIVE_REGION_NONE = 0;
    public static final int ACCESSIBILITY_LIVE_REGION_POLITE = 1;
    /** AOSP View.ALPHA: reflective accessor over getAlpha/setAlpha. */
    public static Property ALPHA = Property.of(View.class, Float.class, "alpha");
    public static final int AUTOFILL_FLAG_INCLUDE_NOT_IMPORTANT_VIEWS = 1;
    public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_DATE = "creditCardExpirationDate";
    public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_DAY = "creditCardExpirationDay";
    public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_MONTH = "creditCardExpirationMonth";
    public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_YEAR = "creditCardExpirationYear";
    public static final String AUTOFILL_HINT_CREDIT_CARD_NUMBER = "creditCardNumber";
    public static final String AUTOFILL_HINT_CREDIT_CARD_SECURITY_CODE = "creditCardSecurityCode";
    public static final String AUTOFILL_HINT_EMAIL_ADDRESS = "emailAddress";
    public static final String AUTOFILL_HINT_NAME = "name";
    public static final String AUTOFILL_HINT_PASSWORD = "password";
    public static final String AUTOFILL_HINT_PHONE = "phone";
    public static final String AUTOFILL_HINT_POSTAL_ADDRESS = "postalAddress";
    public static final String AUTOFILL_HINT_POSTAL_CODE = "postalCode";
    public static final String AUTOFILL_HINT_USERNAME = "username";
    public static final int AUTOFILL_TYPE_DATE = 4;
    public static final int AUTOFILL_TYPE_LIST = 3;
    public static final int AUTOFILL_TYPE_NONE = 0;
    public static final int AUTOFILL_TYPE_TEXT = 1;
    public static final int AUTOFILL_TYPE_TOGGLE = 2;
    public static final int CONTENT_SENSITIVITY_AUTO = 0;
    public static final int CONTENT_SENSITIVITY_NOT_SENSITIVE = 2;
    public static final int CONTENT_SENSITIVITY_SENSITIVE = 1;
    public static final int DRAG_FLAG_ACCESSIBILITY_ACTION = 1024;
    public static final int DRAG_FLAG_GLOBAL = 256;
    public static final int DRAG_FLAG_GLOBAL_PERSISTABLE_URI_PERMISSION = 64;
    public static final int DRAG_FLAG_GLOBAL_PREFIX_URI_PERMISSION = 128;
    public static final int DRAG_FLAG_GLOBAL_SAME_APPLICATION = 4096;
    public static final int DRAG_FLAG_GLOBAL_URI_READ = 1;
    public static final int DRAG_FLAG_GLOBAL_URI_WRITE = 2;
    public static final int DRAG_FLAG_HIDE_CALLING_TASK_ON_DRAG_START = 16384;
    public static final int DRAG_FLAG_OPAQUE = 512;
    public static final int DRAG_FLAG_START_INTENT_SENDER_ON_UNHANDLED_DRAG = 8192;
    public static final int DRAWING_CACHE_QUALITY_AUTO = 0;
    public static final int DRAWING_CACHE_QUALITY_HIGH = 1048576;
    public static final int DRAWING_CACHE_QUALITY_LOW = 524288;
    protected static int[] EMPTY_STATE_SET;
    protected static int[] ENABLED_FOCUSED_SELECTED_STATE_SET;
    protected static int[] ENABLED_FOCUSED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] ENABLED_FOCUSED_STATE_SET;
    protected static int[] ENABLED_FOCUSED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] ENABLED_SELECTED_STATE_SET;
    protected static int[] ENABLED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] ENABLED_STATE_SET;
    protected static int[] ENABLED_WINDOW_FOCUSED_STATE_SET;
    public static final int FIND_VIEWS_WITH_CONTENT_DESCRIPTION = 2;
    public static final int FIND_VIEWS_WITH_TEXT = 1;
    public static final int FOCUSABLE = 1;
    public static final int FOCUSABLES_ALL = 0;
    public static final int FOCUSABLES_TOUCH_MODE = 1;
    public static final int FOCUSABLE_AUTO = 16;
    protected static int[] FOCUSED_SELECTED_STATE_SET;
    protected static int[] FOCUSED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] FOCUSED_STATE_SET;
    protected static int[] FOCUSED_WINDOW_FOCUSED_STATE_SET;
    public static final int FOCUS_BACKWARD = 1;
    public static final int FOCUS_DOWN = 130;
    public static final int FOCUS_FORWARD = 2;
    public static final int FOCUS_LEFT = 17;
    public static final int FOCUS_RIGHT = 66;
    public static final int FOCUS_UP = 33;
    public static final int GONE = 8;
    public static final int HAPTIC_FEEDBACK_ENABLED = 268435456;
    public static final int IMPORTANT_FOR_ACCESSIBILITY_AUTO = 0;
    public static final int IMPORTANT_FOR_ACCESSIBILITY_NO = 2;
    public static final int IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS = 4;
    public static final int IMPORTANT_FOR_ACCESSIBILITY_YES = 1;
    public static final int IMPORTANT_FOR_AUTOFILL_AUTO = 0;
    public static final int IMPORTANT_FOR_AUTOFILL_NO = 2;
    public static final int IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS = 8;
    public static final int IMPORTANT_FOR_AUTOFILL_YES = 1;
    public static final int IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS = 4;
    public static final int IMPORTANT_FOR_CONTENT_CAPTURE_AUTO = 0;
    public static final int IMPORTANT_FOR_CONTENT_CAPTURE_NO = 2;
    public static final int IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS = 8;
    public static final int IMPORTANT_FOR_CONTENT_CAPTURE_YES = 1;
    public static final int IMPORTANT_FOR_CONTENT_CAPTURE_YES_EXCLUDE_DESCENDANTS = 4;
    public static final int INVISIBLE = 4;
    public static final int KEEP_SCREEN_ON = 67108864;
    public static final int LAYER_TYPE_HARDWARE = 2;
    public static final int LAYER_TYPE_NONE = 0;
    public static final int LAYER_TYPE_SOFTWARE = 1;
    public static final int LAYOUT_DIRECTION_INHERIT = 2;
    public static final int LAYOUT_DIRECTION_LOCALE = 3;
    public static final int LAYOUT_DIRECTION_LTR = 0;
    public static final int LAYOUT_DIRECTION_RTL = 1;
    public static final int LAYOUT_DIRECTION_UNDEFINED = -1;
    public static final int MEASURED_HEIGHT_STATE_SHIFT = 16;
    public static final int MEASURED_SIZE_MASK = 16777215;
    public static final int MEASURED_STATE_MASK = -16777216;
    public static final int MEASURED_STATE_TOO_SMALL = 16777216;
    public static final int NOT_FOCUSABLE = 0;
    public static final int NO_ID = -1;
    public static final int OVER_SCROLL_ALWAYS = 0;
    public static final int OVER_SCROLL_IF_CONTENT_SCROLLS = 1;
    public static final int OVER_SCROLL_NEVER = 2;
    protected static int[] PRESSED_ENABLED_FOCUSED_SELECTED_STATE_SET;
    protected static int[] PRESSED_ENABLED_FOCUSED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_ENABLED_FOCUSED_STATE_SET;
    protected static int[] PRESSED_ENABLED_FOCUSED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_ENABLED_SELECTED_STATE_SET;
    protected static int[] PRESSED_ENABLED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_ENABLED_STATE_SET;
    protected static int[] PRESSED_ENABLED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_FOCUSED_SELECTED_STATE_SET;
    protected static int[] PRESSED_FOCUSED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_FOCUSED_STATE_SET;
    protected static int[] PRESSED_FOCUSED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_SELECTED_STATE_SET;
    protected static int[] PRESSED_SELECTED_WINDOW_FOCUSED_STATE_SET;
    protected static int[] PRESSED_STATE_SET;
    protected static int[] PRESSED_WINDOW_FOCUSED_STATE_SET;
    public static final float REQUESTED_FRAME_RATE_CATEGORY_DEFAULT = Float.NaN;
    public static final float REQUESTED_FRAME_RATE_CATEGORY_HIGH = -4.0f;
    public static final float REQUESTED_FRAME_RATE_CATEGORY_LOW = -2.0f;
    public static final float REQUESTED_FRAME_RATE_CATEGORY_NORMAL = -3.0f;
    public static final float REQUESTED_FRAME_RATE_CATEGORY_NO_PREFERENCE = -1.0f;
    public static Property ROTATION = Property.of(View.class, Float.class, "rotation");
    public static Property ROTATION_X = Property.of(View.class, Float.class, "rotationX");
    public static Property ROTATION_Y = Property.of(View.class, Float.class, "rotationY");
    public static Property SCALE_X = Property.of(View.class, Float.class, "scaleX");
    public static Property SCALE_Y = Property.of(View.class, Float.class, "scaleY");
    public static final int SCREEN_STATE_OFF = 0;
    public static final int SCREEN_STATE_ON = 1;
    public static final int SCROLLBARS_INSIDE_INSET = 16777216;
    public static final int SCROLLBARS_INSIDE_OVERLAY = 0;
    public static final int SCROLLBARS_OUTSIDE_INSET = 50331648;
    public static final int SCROLLBARS_OUTSIDE_OVERLAY = 33554432;
    public static final int SCROLLBAR_POSITION_DEFAULT = 0;
    public static final int SCROLLBAR_POSITION_LEFT = 1;
    public static final int SCROLLBAR_POSITION_RIGHT = 2;
    public static final int SCROLL_AXIS_HORIZONTAL = 1;
    public static final int SCROLL_AXIS_NONE = 0;
    public static final int SCROLL_AXIS_VERTICAL = 2;
    public static final int SCROLL_CAPTURE_HINT_AUTO = 0;
    public static final int SCROLL_CAPTURE_HINT_EXCLUDE = 1;
    public static final int SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS = 4;
    public static final int SCROLL_CAPTURE_HINT_INCLUDE = 2;
    public static final int SCROLL_INDICATOR_BOTTOM = 2;
    public static final int SCROLL_INDICATOR_END = 32;
    public static final int SCROLL_INDICATOR_LEFT = 4;
    public static final int SCROLL_INDICATOR_RIGHT = 8;
    public static final int SCROLL_INDICATOR_START = 16;
    public static final int SCROLL_INDICATOR_TOP = 1;
    protected static int[] SELECTED_STATE_SET;
    protected static int[] SELECTED_WINDOW_FOCUSED_STATE_SET;
    public static final int SOUND_EFFECTS_ENABLED = 134217728;
    public static final int STATUS_BAR_HIDDEN = 1;
    public static final int STATUS_BAR_VISIBLE = 0;
    public static final int SYSTEM_UI_FLAG_FULLSCREEN = 4;
    public static final int SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2;
    public static final int SYSTEM_UI_FLAG_IMMERSIVE = 2048;
    public static final int SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 4096;
    public static final int SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN = 1024;
    public static final int SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION = 512;
    public static final int SYSTEM_UI_FLAG_LAYOUT_STABLE = 256;
    public static final int SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR = 16;
    public static final int SYSTEM_UI_FLAG_LIGHT_STATUS_BAR = 8192;
    public static final int SYSTEM_UI_FLAG_LOW_PROFILE = 1;
    public static final int SYSTEM_UI_FLAG_VISIBLE = 0;
    public static final int SYSTEM_UI_LAYOUT_FLAGS = 1536;
    public static final int TEXT_ALIGNMENT_CENTER = 4;
    public static final int TEXT_ALIGNMENT_GRAVITY = 1;
    public static final int TEXT_ALIGNMENT_INHERIT = 0;
    public static final int TEXT_ALIGNMENT_TEXT_END = 3;
    public static final int TEXT_ALIGNMENT_TEXT_START = 2;
    public static final int TEXT_ALIGNMENT_VIEW_END = 6;
    public static final int TEXT_ALIGNMENT_VIEW_START = 5;
    public static final int TEXT_DIRECTION_ANY_RTL = 2;
    public static final int TEXT_DIRECTION_FIRST_STRONG = 1;
    public static final int TEXT_DIRECTION_FIRST_STRONG_LTR = 6;
    public static final int TEXT_DIRECTION_FIRST_STRONG_RTL = 7;
    public static final int TEXT_DIRECTION_INHERIT = 0;
    public static final int TEXT_DIRECTION_LOCALE = 5;
    public static final int TEXT_DIRECTION_LTR = 3;
    public static final int TEXT_DIRECTION_RTL = 4;
    public static Property TRANSLATION_X =
            Property.of(View.class, Float.class, "translationX");
    public static Property TRANSLATION_Y =
            Property.of(View.class, Float.class, "translationY");
    public static Property TRANSLATION_Z =
            Property.of(View.class, Float.class, "translationZ");
    protected static final String VIEW_LOG_TAG = "View";
    public static final int VISIBLE = 0;
    protected static int[] WINDOW_FOCUSED_STATE_SET;
    public static Property X = Property.of(View.class, Float.class, "x");
    public static Property Y = Property.of(View.class, Float.class, "y");
    public static Property Z = Property.of(View.class, Float.class, "z");

    /**
     * AOSP View.View(Context) (lines 5853-5855): stores the context and
     * seeds mResources from it. The shell keeps the same seed (androidx
     * EdgeToEdge flows assert the decor's resources non-null, so the
     * window's context must flow in through the decor's ctor).
     */
    public View(Context arg0) {
        mContext = arg0;
        mResources = arg0 != null ? arg0.getResources() : null;
        if (arg0 != null) {
            // AOSP View's target-SDK compatibility sets this once per
            // process; recomputing per construction keeps test contexts with
            // different target levels independent.
            sUseZeroUnspecifiedMeasureSpec
                    = arg0.getApplicationInfo().targetSdkVersion
                            < Build.VERSION_CODES.M;
        }
    }

    /** AOSP View.View(Context, AttributeSet) (lines 5938-5939): the device
     * delegates to the 3-arg ctor with defStyleAttr 0.
     */
    public View(Context arg0, AttributeSet arg1) {
        this(arg0, arg1, 0);
    }

    /** AOSP View.View(Context, AttributeSet, int defStyleAttr)
     * (lines 5959-5960): the device delegates to the 4-arg ctor with a
     * zero-def style resource. */
    public View(Context arg0, AttributeSet arg1, int arg2) {
        this(arg0, arg1, arg2, 0);
    }

    /**
     * AOSP View.View(Context, AttributeSet, int, int) (line 5996): reads the
     * attributes every layout XML carries (id, background, padding, state,
     * size), with the {@code defStyleAttr}/{@code defStyleRes} defaults
     * applied underneath the element's own values like the platform.
     */
    public View(Context arg0, AttributeSet arg1, int arg2, int arg3) {
        this(arg0);
        // A null attribute set still carries the defStyleAttr/defStyleRes
        // defaults: platform widgets create child views programmatically
        // (Toolbar's navigation button) and take their whole style from the
        // def-style slot.
        if (arg1 == null && arg2 == 0 && arg3 == 0) {
            return;
        }
        TypedArray a = arg0.obtainStyledAttributes(arg1, new int[] {
                ATTR_ID, ATTR_BACKGROUND, ATTR_PADDING, ATTR_PADDING_LEFT,
                ATTR_PADDING_TOP, ATTR_PADDING_RIGHT, ATTR_PADDING_BOTTOM,
                ATTR_PADDING_START, ATTR_PADDING_END, ATTR_VISIBILITY,
                ATTR_ENABLED, ATTR_CLICKABLE, ATTR_FOCUSABLE,
                ATTR_CONTENT_DESCRIPTION, ATTR_MIN_WIDTH, ATTR_MIN_HEIGHT,
                ATTR_ALPHA, ATTR_OVER_SCROLL_MODE, ATTR_FITS_SYSTEM_WINDOWS,
                ATTR_BACKGROUND_TINT, ATTR_BACKGROUND_TINT_MODE, ATTR_TAG,
                ATTR_PADDING_HORIZONTAL, ATTR_PADDING_VERTICAL},
                arg2, arg3);
        try {
            mID = a.getResourceId(0, mID);
            Drawable background = a.getDrawable(1);
            int padding = a.getDimensionPixelSize(2, -1);
            int leftPadding = a.getDimensionPixelSize(3, -1);
            int topPadding = a.getDimensionPixelSize(4, -1);
            int rightPadding = a.getDimensionPixelSize(5, -1);
            int bottomPadding = a.getDimensionPixelSize(6, -1);
            int startPadding = a.getDimensionPixelSize(7, UNDEFINED_PADDING);
            int endPadding = a.getDimensionPixelSize(8, UNDEFINED_PADDING);
            int paddingHorizontal = a.getDimensionPixelSize(22, -1);
            int paddingVertical = a.getDimensionPixelSize(23, -1);
            boolean startPaddingDefined = startPadding != UNDEFINED_PADDING;
            boolean endPaddingDefined = endPadding != UNDEFINED_PADDING;
            boolean leftPaddingDefined = false;
            boolean rightPaddingDefined = false;
            if (padding >= 0) {
                mUserPaddingLeftInitial = padding;
                mUserPaddingRightInitial = padding;
                leftPaddingDefined = true;
                rightPaddingDefined = true;
            } else {
                if (paddingHorizontal >= 0) {
                    mUserPaddingLeftInitial = paddingHorizontal;
                    mUserPaddingRightInitial = paddingHorizontal;
                    leftPaddingDefined = true;
                    rightPaddingDefined = true;
                }
                if (leftPadding >= 0) {
                    mUserPaddingLeftInitial = leftPadding;
                    leftPaddingDefined = true;
                }
                if (rightPadding >= 0) {
                    mUserPaddingRightInitial = rightPadding;
                    rightPaddingDefined = true;
                }
            }
            mUserPaddingStart = startPadding;
            mUserPaddingEnd = endPadding;
            if (background != null) {
                setBackground(background);
            }
            mLeftPaddingDefined = leftPaddingDefined;
            mRightPaddingDefined = rightPaddingDefined;
            if (padding >= 0) {
                leftPadding = padding;
                topPadding = padding;
                rightPadding = padding;
                bottomPadding = padding;
                mUserPaddingLeftInitial = padding;
                mUserPaddingRightInitial = padding;
            } else {
                if (paddingHorizontal >= 0) {
                    leftPadding = paddingHorizontal;
                    rightPadding = paddingHorizontal;
                    mUserPaddingLeftInitial = paddingHorizontal;
                    mUserPaddingRightInitial = paddingHorizontal;
                }
                if (paddingVertical >= 0) {
                    topPadding = paddingVertical;
                    bottomPadding = paddingVertical;
                }
            }
            if (isRtlCompatibilityMode()) {
                if (!mLeftPaddingDefined && startPaddingDefined) {
                    leftPadding = startPadding;
                }
                mUserPaddingLeftInitial = leftPadding >= 0
                        ? leftPadding : mUserPaddingLeftInitial;
                if (!mRightPaddingDefined && endPaddingDefined) {
                    rightPadding = endPadding;
                }
                mUserPaddingRightInitial = rightPadding >= 0
                        ? rightPadding : mUserPaddingRightInitial;
            } else {
                final boolean hasRelativePadding = startPaddingDefined
                        || endPaddingDefined;
                if (mLeftPaddingDefined && !hasRelativePadding) {
                    mUserPaddingLeftInitial = leftPadding;
                }
                if (mRightPaddingDefined && !hasRelativePadding) {
                    mUserPaddingRightInitial = rightPadding;
                }
            }
            internalSetPadding(
                    mUserPaddingLeftInitial,
                    topPadding >= 0 ? topPadding : mPaddingTop,
                    mUserPaddingRightInitial,
                    bottomPadding >= 0 ? bottomPadding : mPaddingBottom);
            int visibility = a.getInt(9, VISIBLE);
            // AOSP View_visibility indexes VISIBILITY_FLAGS: compiled XML
            // stores visible/invisible/gone as 0/1/2, while View's runtime
            // flags are 0/4/8 (android-4.0.1_r1 View.java:2894).
            if (visibility > 0 && visibility < VISIBILITY_FLAGS.length) {
                setVisibility(VISIBILITY_FLAGS[visibility]);
            }
            if (!a.getBoolean(10, true)) {
                setEnabled(false);
            }
            if (a.getBoolean(11, false)) {
                setClickable(true);
            }
            int focusable = a.getInt(12, 0);
            if (focusable != 0) {
                setFocusable(focusable);
            }
            CharSequence description = a.getText(13);
            if (description != null) {
                setContentDescription(description);
            }
            int minWidth = a.getDimensionPixelSize(14, 0);
            if (minWidth > 0) {
                setMinimumWidth(minWidth);
            }
            int minHeight = a.getDimensionPixelSize(15, 0);
            if (minHeight > 0) {
                setMinimumHeight(minHeight);
            }
            if (a.hasValue(16)) {
                setAlpha(a.getFloat(16, 1.0f));
            }
            int overScrollMode = a.getInt(17, OVER_SCROLL_IF_CONTENT_SCROLLS);
            if (overScrollMode == OVER_SCROLL_ALWAYS
                    || overScrollMode == OVER_SCROLL_NEVER) {
                mOverScrollMode = overScrollMode;
            }
            mFitsSystemWindows = a.getBoolean(18, false);
            if (a.hasValue(19)) {
                if (mBackgroundTint == null) {
                    mBackgroundTint = new BackgroundTintInfo();
                }
                mBackgroundTint.mTintList = a.getColorStateList(19);
                mBackgroundTint.mHasTintList = true;
            }
            if (a.hasValue(20)) {
                if (mBackgroundTint == null) {
                    mBackgroundTint = new BackgroundTintInfo();
                }
                mBackgroundTint.mTintMode = parseTintMode(a.getInt(20, -1), null);
                mBackgroundTint.mHasTintMode = true;
            }
            // AOSP View_tag (android-14.0.0_r1 View.java:5803): XML tags
            // are text, including the common numeric-string convention.
            mTag = a.getText(21);
        } finally {
            a.recycle();
        }
    }

    /**
     * AOSP {@code Drawable.parseTintMode}: maps the {@code backgroundTintMode}
     * enum value onto a {@link PorterDuff.Mode}. Kept local because the
     * framework stores the mode as the enum's integer in the layout.
     */
    private static PorterDuff.Mode parseTintMode(int value,
            PorterDuff.Mode defaultMode) {
        switch (value) {
            case 3:
                return PorterDuff.Mode.SRC_OVER;
            case 5:
                return PorterDuff.Mode.SRC_IN;
            case 9:
                return PorterDuff.Mode.SRC_ATOP;
            case 14:
                return PorterDuff.Mode.MULTIPLY;
            case 15:
                return PorterDuff.Mode.SCREEN;
            case 16:
                return PorterDuff.Mode.ADD;
            default:
                return defaultMode;
        }
    }

    private static final int[] VISIBILITY_FLAGS = {VISIBLE, INVISIBLE, GONE};
    private static final int ATTR_ID = 0x010100D0;
    private static final int ATTR_TAG = 0x010100D1;
    private static final int ATTR_BACKGROUND = 0x010100D4;    private static final int ATTR_PADDING = 0x010100D5;
    private static final int ATTR_PADDING_LEFT = 0x010100D6;
    private static final int ATTR_PADDING_TOP = 0x010100D7;
    private static final int ATTR_PADDING_RIGHT = 0x010100D8;
    private static final int ATTR_PADDING_BOTTOM = 0x010100D9;
    private static final int ATTR_PADDING_START = 0x010103B3;
    private static final int ATTR_PADDING_END = 0x010103B4;
    private static final int ATTR_PADDING_HORIZONTAL = 0x0101053D;
    private static final int ATTR_PADDING_VERTICAL = 0x0101053E;
    private static final int ATTR_VISIBILITY = 0x010100DC;
    private static final int ATTR_ENABLED = 0x0101000E;
    private static final int ATTR_CLICKABLE = 0x010100E5;
    private static final int ATTR_FOCUSABLE = 0x010100DA;
    private static final int ATTR_CONTENT_DESCRIPTION = 0x01010273;
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    private static final int ATTR_MIN_HEIGHT = 0x01010140;
    private static final int ATTR_ALPHA = 0x0101031F;
    private static final int ATTR_OVER_SCROLL_MODE = 0x010102C1;
    private static final int ATTR_FITS_SYSTEM_WINDOWS = 0x0101009D;
    private static final int ATTR_BACKGROUND_TINT = 0x0101046B;
    private static final int ATTR_BACKGROUND_TINT_MODE = 0x0101046C;

    public void addChildrenForAccessibility(ArrayList<View> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addChildrenForAccessibility(Ljava/util/ArrayList;)V");
    }

    public void addExtraDataToAccessibilityNodeInfo(AccessibilityNodeInfo arg0, String arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addExtraDataToAccessibilityNodeInfo(Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/String;Landroid/os/Bundle;)V");
    }

    public void addFocusables(ArrayList<View> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addFocusables(Ljava/util/ArrayList;I)V");
    }

    public void addFocusables(ArrayList<View> arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addFocusables(Ljava/util/ArrayList;II)V");
    }

    public void addKeyboardNavigationClusters(Collection<View> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addKeyboardNavigationClusters(Ljava/util/Collection;I)V");
    }

    /** AOSP field mOnAttachStateChangeListeners (View.java line 5118 — the
     * device nests it in ListenerInfo); the shell keeps one list per view. */
    private CopyOnWriteArrayList<OnAttachStateChangeListener>
            mOnAttachStateChangeListeners;

    /** AOSP View.addOnAttachStateChangeListener (lines 7826-7833): device
     * stores into the ListenerInfo bag; same store on the shell (attach
     * dispatch trails with the window-attach chain). */
    public void addOnAttachStateChangeListener(View.OnAttachStateChangeListener arg0) {
        if (mOnAttachStateChangeListeners == null) {
            mOnAttachStateChangeListeners =
                    new CopyOnWriteArrayList<OnAttachStateChangeListener>();
        }
        mOnAttachStateChangeListeners.add(arg0);
    }

    public void addOnLayoutChangeListener(View.OnLayoutChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addOnLayoutChangeListener(Landroid/view/View$OnLayoutChangeListener;)V");
    }

    public void addOnUnhandledKeyEventListener(View.OnUnhandledKeyEventListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addOnUnhandledKeyEventListener(Landroid/view/View$OnUnhandledKeyEventListener;)V");
    }

    public void addTouchables(ArrayList<View> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->addTouchables(Ljava/util/ArrayList;)V");
    }

    /** AOSP View.animate: one lazily created animator per view. */
    public ViewPropertyAnimator animate() {
        if (mAnimator == null) {
            mAnimator = new ViewPropertyAnimator(this);
        }
        return mAnimator;
    }

    public void announceForAccessibility(CharSequence arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->announceForAccessibility(Ljava/lang/CharSequence;)V");
    }

    public void autofill(SparseArray<AutofillValue> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->autofill(Landroid/util/SparseArray;)V");
    }

    public void autofill(AutofillValue arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->autofill(Landroid/view/autofill/AutofillValue;)V");
    }

    /**
     * AOSP View.awakenScrollBars with no scrollbar cache: the shell paints no
     * scrollbars, so there is nothing to wake. Returning false also tells
     * RecyclerView's scroll path to invalidate normally.
     */
    protected boolean awakenScrollBars() {
        return false;
    }

    protected boolean awakenScrollBars(int startDelay) {
        return false;
    }

    protected boolean awakenScrollBars(int startDelay, boolean invalidate) {
        return false;
    }

    public void bringToFront() {
        // AOSP View.bringToFront: the parent owns child ordering.
        if (mParent != null) {
            mParent.bringChildToFront(this);
        }
    }

    public void buildDrawingCache() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->buildDrawingCache()V");
    }

    public void buildDrawingCache(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->buildDrawingCache(Z)V");
    }

    public void buildLayer() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->buildLayer()V");
    }

    public boolean callOnClick() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->callOnClick()Z");
    }

    public boolean canResolveLayoutDirection() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->canResolveLayoutDirection()Z");
    }

    /**
     * Ported from AOSP View.canResolveTextAlignment: an inherited alignment
     * resolves only while the parent chain can resolve it; a root view
     * (ViewRootImpl) reports false, so the platform default gravity wins.
     */
    public boolean canResolveTextAlignment() {
        if (getRawTextAlignment() == TEXT_ALIGNMENT_INHERIT) {
            return mParent != null && mParent.canResolveTextAlignment();
        }
        return true;
    }

    /**
     * Ported from AOSP View.canResolveTextDirection: same parent-chain rule
     * as text alignment.
     */
    public boolean canResolveTextDirection() {
        if (getRawTextDirection() == TEXT_DIRECTION_INHERIT) {
            return mParent != null && mParent.canResolveTextDirection();
        }
        return true;
    }

    /** AOSP View.canScrollHorizontally: direction -1 is left, +1 is right. */
    public boolean canScrollHorizontally(int direction) {
        final int offset = computeHorizontalScrollOffset();
        final int range = computeHorizontalScrollRange()
                - computeHorizontalScrollExtent();
        if (range == 0) {
            return false;
        }
        return direction < 0 ? offset > 0 : offset < range - 1;
    }

    /** AOSP View.canScrollVertically: direction -1 is up, +1 is down. */
    public boolean canScrollVertically(int direction) {
        final int offset = computeVerticalScrollOffset();
        final int range = computeVerticalScrollRange()
                - computeVerticalScrollExtent();
        if (range == 0) {
            return false;
        }
        return direction < 0 ? offset > 0 : offset < range - 1;
    }

    public final void cancelDragAndDrop() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->cancelDragAndDrop()V");
    }

    public void cancelLongPress() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->cancelLongPress()V");
    }

    public final void cancelPendingInputEvents() {
        // AOSP View.cancelPendingInputEvents: flush the window root's input
        // queue. The desktop shell delivers events synchronously on the
        // guest thread (HostInput -> ViewRootImpl), so there is never a
        // pending batch to cancel; the call is still reachable from
        // androidx teardown paths and must not throw.
    }

    public boolean checkInputConnectionProxy(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->checkInputConnectionProxy(Landroid/view/View;)Z");
    }

    /** AOSP View.clearAnimation: detach, then redraw the normal view. */
    public void clearAnimation() {
        if (mAnimation != null) {
            mAnimation.detach();
            mAnimation = null;
        }
        invalidate();
    }

    public void clearFocus() {
        clearFocusInternal(true);
    }

    /** AOSP clearFocusInternal's tree-side effects, without root refocus. */
    private void clearFocusInternal(boolean propagate) {
        if (mFocused) {
            mFocused = false;
            if (propagate && mParent != null) {
                mParent.clearChildFocus(this);
            }
            if (mOnFocusChangeListener != null) {
                mOnFocusChangeListener.onFocusChange(this, false);
            }
            onFocusChanged(false, 0, null);
            refreshDrawableState();
            invalidate();
        }
    }

    /**
     * AOSP View.unFocus: clear this branch for a new focus owner without
     * propagating a second clearChildFocus walk. The requesting parent updates
     * its focused-child pointer itself.
     */
    void unFocus(View focused) {
        clearFocusInternal(false);
    }

    public void clearPendingCredentialRequest() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->clearPendingCredentialRequest()V");
    }

    public void clearViewTranslationCallback() {
        // AOSP frameworks-base core/java/android/view/View.java:33969-33972
        // clearViewTranslationCallback: mViewTranslationCallback = null.
        // The shell stores no callback, so clearing is a no-op.
    }

    public static int combineMeasuredStates(int arg0, int arg1) {
        return arg0 | arg1;
    }

    /** AOSP default: a plain View has no horizontal scroll extent. */
    protected int computeHorizontalScrollExtent() {
        return 0;
    }

    /** AOSP default: a plain View has no horizontal scroll offset. */
    protected int computeHorizontalScrollOffset() {
        return 0;
    }

    /** AOSP default: a plain View has no horizontal scroll range. */
    protected int computeHorizontalScrollRange() {
        return 0;
    }

    public void computeScroll() {
        // AOSP View.java:21594: default View computes nothing; Scroller-driven
        // scroll overrides later (no scroll model ported).
    }

    public WindowInsets computeSystemWindowInsets(WindowInsets arg0, Rect arg1) {
        // The desktop window starts at origin 0,0, so no part of the
        // system-window insets is eaten by the window offset.
        arg1.setEmpty();
        return arg0;
    }

    /** AOSP default: a plain View has no vertical scroll extent. */
    protected int computeVerticalScrollExtent() {
        return 0;
    }

    /** AOSP default: a plain View has no vertical scroll offset. */
    protected int computeVerticalScrollOffset() {
        return 0;
    }

    /** AOSP default: a plain View has no vertical scroll range. */
    protected int computeVerticalScrollRange() {
        return 0;
    }

    public AccessibilityNodeInfo createAccessibilityNodeInfo() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->createAccessibilityNodeInfo()Landroid/view/accessibility/AccessibilityNodeInfo;");
    }

    /**
     * AOSP View.createContextMenu: ask the registered listener (or this
     * view's onCreateContextMenu hook) to populate the menu.
     */
    public void createContextMenu(ContextMenu arg0) {
        if (mOnCreateContextMenuListener != null) {
            mOnCreateContextMenuListener.onCreateContextMenu(arg0, this,
                    getContextMenuInfo());
        } else {
            onCreateContextMenu(arg0);
        }
    }

    public void destroyDrawingCache() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->destroyDrawingCache()V");
    }

    public WindowInsets dispatchApplyWindowInsets(WindowInsets arg0) {
        return onApplyWindowInsets(arg0);
    }

    public boolean dispatchCapturedPointerEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchCapturedPointerEvent(Landroid/view/MotionEvent;)Z");
    }

    public void dispatchConfigurationChanged(Configuration arg0) {
        onConfigurationChanged(arg0);
    }

    public void dispatchCreateViewTranslationRequest(Map<AutofillId, long[]> arg0, int[] arg1, TranslationCapability arg2, List<ViewTranslationRequest> arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchCreateViewTranslationRequest(Ljava/util/Map;[ILandroid/view/translation/TranslationCapability;Ljava/util/List;)V");
    }

    public void dispatchDisplayHint(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchDisplayHint(I)V");
    }

    public boolean dispatchDragEvent(DragEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchDragEvent(Landroid/view/DragEvent;)Z");
    }

    protected void dispatchDraw(Canvas arg0) {
        // AOSP View.java: default View dispatchDraw is empty (ViewGroup
        // overrides to walk children — its port lands in ViewGroup).
    }

    public void dispatchDrawableHotspotChanged(float arg0, float arg1) {
        drawableHotspotChanged(arg0, arg1);
    }

    public void dispatchFinishTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchFinishTemporaryDetach()V");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchGenericFocusedEvent): the
     * base view has no focused child, so it never handles the event here.
     */
    protected boolean dispatchGenericFocusedEvent(MotionEvent arg0) {
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchGenericMotionEvent): pointer
     * events route hover actions to {@link #dispatchHoverEvent} and every
     * other action to {@link #dispatchGenericPointerEvent}; non-pointer
     * events go through {@link #dispatchGenericFocusedEvent}. The
     * listener/onGenericMotionEvent arm is AOSP's
     * dispatchGenericMotionEventInternal. Omitted legs, all unmodelled
     * subsystems: the input-event consistency verifier (no verifier on the
     * shell), rotary-encoder haptics (no haptics), and the context-click
     * button arm (context click is not ported yet).
     */
    public boolean dispatchGenericMotionEvent(MotionEvent arg0) {
        final int source = arg0.getSource();
        if ((source & InputDevice.SOURCE_CLASS_POINTER) != 0) {
            final int action = arg0.getAction();
            if (action == MotionEvent.ACTION_HOVER_ENTER
                    || action == MotionEvent.ACTION_HOVER_MOVE
                    || action == MotionEvent.ACTION_HOVER_EXIT) {
                if (dispatchHoverEvent(arg0)) {
                    return true;
                }
            } else if (dispatchGenericPointerEvent(arg0)) {
                return true;
            }
        } else if (dispatchGenericFocusedEvent(arg0)) {
            return true;
        }
        if (mOnGenericMotionListener != null && mEnabled
                && mOnGenericMotionListener.onGenericMotion(this, arg0)) {
            return true;
        }
        return onGenericMotionEvent(arg0);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchGenericPointerEvent): a leaf
     * view has no child under the pointer, so it never handles it here.
     */
    protected boolean dispatchGenericPointerEvent(MotionEvent arg0) {
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchHoverEvent): an enabled
     * hover listener gets first refusal, then the view's onHoverEvent hook.
     * ViewGroup overrides this to route hover to the child under the pointer
     * before falling back here.
     */
    protected boolean dispatchHoverEvent(MotionEvent arg0) {
        if (mOnHoverListener != null && mEnabled
                && mOnHoverListener.onHover(this, arg0)) {
            return true;
        }
        return onHoverEvent(arg0);
    }

    public boolean dispatchKeyEvent(KeyEvent arg0) {
        if (mOnKeyListener != null && mEnabled
                && mOnKeyListener.onKey(this, arg0.getKeyCode(), arg0)) {
            return true;
        }
        return arg0.dispatch(this);
    }

    public boolean dispatchKeyEventPreIme(KeyEvent arg0) {
        return arg0.dispatch(this);
    }

    public boolean dispatchKeyShortcutEvent(KeyEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchKeyShortcutEvent(Landroid/view/KeyEvent;)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchNestedFling): forward a fling
     * to the cooperative nested-scrolling parent, if one is active.
     */
    public boolean dispatchNestedFling(float arg0, float arg1, boolean arg2) {
        if (isNestedScrollingEnabled() && mNestedScrollingParent != null) {
            return mNestedScrollingParent.onNestedFling(this, arg0, arg1, arg2);
        }
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchNestedPreFling): offer a fling
     * to the nested-scrolling parent before this view acts on it.
     */
    public boolean dispatchNestedPreFling(float arg0, float arg1) {
        if (isNestedScrollingEnabled() && mNestedScrollingParent != null) {
            return mNestedScrollingParent.onNestedPreFling(this, arg0, arg1);
        }
        return false;
    }

    public boolean dispatchNestedPrePerformAccessibilityAction(int arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchNestedPrePerformAccessibilityAction(ILandroid/os/Bundle;)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchNestedPreScroll): let the
     * nested-scrolling parent consume scroll delta first. The consumed and
     * offset arrays keep AOSP's null handling.
     */
    public boolean dispatchNestedPreScroll(int arg0, int arg1, int[] arg2, int[] arg3) {
        if (isNestedScrollingEnabled() && mNestedScrollingParent != null) {
            if (arg0 != 0 || arg1 != 0) {
                int startX = 0;
                int startY = 0;
                if (arg3 != null) {
                    getLocationInWindow(arg3);
                    startX = arg3[0];
                    startY = arg3[1];
                }

                if (arg2 == null) {
                    if (mTempNestedScrollConsumed == null) {
                        mTempNestedScrollConsumed = new int[2];
                    }
                    arg2 = mTempNestedScrollConsumed;
                }
                arg2[0] = 0;
                arg2[1] = 0;
                mNestedScrollingParent.onNestedPreScroll(this, arg0, arg1, arg2);

                if (arg3 != null) {
                    getLocationInWindow(arg3);
                    arg3[0] -= startX;
                    arg3[1] -= startY;
                }
                return arg2[0] != 0 || arg2[1] != 0;
            } else if (arg3 != null) {
                // No motion, no dispatch. Keep offsetInWindow up to date.
                arg3[0] = 0;
                arg3[1] = 0;
            }
        }
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (dispatchNestedScroll): report a
     * consumed/unconsumed scroll step to the nested-scrolling parent.
     */
    public boolean dispatchNestedScroll(int arg0, int arg1, int arg2, int arg3, int[] arg4) {
        if (isNestedScrollingEnabled() && mNestedScrollingParent != null) {
            if (arg0 != 0 || arg1 != 0 || arg2 != 0 || arg3 != 0) {
                int startX = 0;
                int startY = 0;
                if (arg4 != null) {
                    getLocationInWindow(arg4);
                    startX = arg4[0];
                    startY = arg4[1];
                }

                mNestedScrollingParent.onNestedScroll(this, arg0, arg1, arg2, arg3);

                if (arg4 != null) {
                    getLocationInWindow(arg4);
                    arg4[0] -= startX;
                    arg4[1] -= startY;
                }
                return true;
            } else if (arg4 != null) {
                // No motion, no dispatch. Keep offsetInWindow up to date.
                arg4[0] = 0;
                arg4[1] = 0;
            }
        }
        return false;
    }

    public void dispatchPointerCaptureChanged(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchPointerCaptureChanged(Z)V");
    }

    public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchPopulateAccessibilityEvent(Landroid/view/accessibility/AccessibilityEvent;)Z");
    }

    public void dispatchProvideAutofillStructure(ViewStructure arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchProvideAutofillStructure(Landroid/view/ViewStructure;I)V");
    }

    public void dispatchProvideStructure(ViewStructure arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchProvideStructure(Landroid/view/ViewStructure;)V");
    }

    /** AOSP View.dispatchRestoreInstanceState for an id-addressed view. */
    protected void dispatchRestoreInstanceState(
            SparseArray<Parcelable> container) {
        if (mID != NO_ID && mSaveEnabled) {
            Parcelable state = container.get(mID);
            if (state != null) {
                onRestoreInstanceState(state);
            }
        }
    }

    /** AOSP View.dispatchSaveInstanceState, including the opt-out flags. */
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        if (mID != NO_ID && mSaveEnabled && mSaveFromParentEnabled) {
            Parcelable state = onSaveInstanceState();
            if (state != null) {
                container.put(mID, state);
            }
        }
    }

    public void dispatchScrollCaptureSearch(Rect arg0, Point arg1, Consumer<ScrollCaptureTarget> arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchScrollCaptureSearch(Landroid/graphics/Rect;Landroid/graphics/Point;Ljava/util/function/Consumer;)V");
    }

    protected void dispatchSetActivated(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchSetActivated(Z)V");
    }

    protected void dispatchSetPressed(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchSetPressed(Z)V");
    }

    protected void dispatchSetSelected(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchSetSelected(Z)V");
    }

    public void dispatchStartTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchStartTemporaryDetach()V");
    }

    public void dispatchSystemUiVisibilityChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchSystemUiVisibilityChanged(I)V");
    }

    public boolean dispatchTouchEvent(MotionEvent arg0) {
        if (mOnTouchListener != null && mEnabled
                && mOnTouchListener.onTouch(this, arg0)) {
            return true;
        }
        return onTouchEvent(arg0);
    }

    public boolean dispatchTrackballEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchTrackballEvent(Landroid/view/MotionEvent;)Z");
    }

    public boolean dispatchUnhandledMove(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchUnhandledMove(Landroid/view/View;I)Z");
    }

    protected void dispatchVisibilityChanged(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchVisibilityChanged(Landroid/view/View;I)V");
    }

    public void dispatchWindowFocusChanged(boolean arg0) {
        onWindowFocusChanged(arg0);
    }

    public void dispatchWindowInsetsAnimationEnd(WindowInsetsAnimation arg0) {
        if (mWindowInsetsAnimationCallback != null) {
            mWindowInsetsAnimationCallback.onEnd(arg0);
        }
    }

    public void dispatchWindowInsetsAnimationPrepare(WindowInsetsAnimation arg0) {
        if (mWindowInsetsAnimationCallback != null) {
            mWindowInsetsAnimationCallback.onPrepare(arg0);
        }
    }

    public WindowInsets dispatchWindowInsetsAnimationProgress(WindowInsets arg0, List<WindowInsetsAnimation> arg1) {
        if (mWindowInsetsAnimationCallback != null) {
            return mWindowInsetsAnimationCallback.onProgress(arg0, arg1);
        }
        return arg0;
    }

    public WindowInsetsAnimation.Bounds dispatchWindowInsetsAnimationStart(WindowInsetsAnimation arg0, WindowInsetsAnimation.Bounds arg1) {
        if (mWindowInsetsAnimationCallback != null) {
            return mWindowInsetsAnimationCallback.onStart(arg0, arg1);
        }
        return arg1;
    }

    public void dispatchWindowSystemUiVisiblityChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->dispatchWindowSystemUiVisiblityChanged(I)V");
    }

    public void dispatchWindowVisibilityChanged(int arg0) {
        onWindowVisibilityChanged(arg0);
    }

    /**
     * AOSP View.java:25032-25114: the common (no fading edges) path. Step 1
     * drawBackground; step 3 onDraw; step 4 dispatchDraw; step 6
     * onDrawForeground; step 7 default focus highlight. Staging deviations:
     * fading-edge branch unreachable (mViewFlags edge bits are 0 by
     * construction of the reduced field set — see fields comment);
     * overlay/autofill/focus-highlight decorations are inert until their
     * models land (AOSP:25188-25216, :25216-25230 no-op without state).
     */
    public void draw(Canvas arg0) {
        drawBackground(arg0);
        // Overridable hooks dispatch through ordinary JVM virtual calls: a
        // translated guest subclass that overrides onDraw/dispatchDraw/
        // onDrawForeground runs its own bytecode; otherwise the framework
        // default (AOSP's empty View default) runs.
        onDraw(arg0);
        dispatchDraw(arg0);
        // drawAutofilledHighlight: no autofill model yet (AOSP needs
        // PFLAG3_AUTOFILLED_HIGHLIGHTED state); no-op.
        onDrawForeground(arg0);
        // drawDefaultFocusHighlight: no focus-highlight state yet
        // (AOSP draws only under PFLAG3_DEFAULT_FOCUS_HIGHLIGHTED); no-op.
    }

    /**
     * AOSP View.java:25267-25335, software path: sync the background bounds
     * to the view's unscrolled size, then draw it. The alpha/tint/hotspot
     * legs of the AOSP body are Drawable-state details carried by the
     * drawable itself in this port.
     */
    private void drawBackground(Canvas canvas) {
        Drawable background = mBackground;
        if (background == null) {
            return;
        }
        if (mBackgroundSizeChanged) {
            background.setBounds(0, 0, mRight - mLeft, mBottom - mTop);
            mBackgroundSizeChanged = false;
        }
        background.draw(canvas);
    }

    /**
     * AOSP View.java:24709-24980, reduced to the software (no RenderNode)
     * leg our pipeline runs: drawsWithRenderNode is false on the software
     * raster path; legacy Animation supplies a per-frame Transformation;
     * no static-transform flag group or drawing cache (layer types are NONE
     * by construction). Deviations, each a wall away from
     * being revisited: private-flag dirty bookkeeping omitted (no
     * invalidation-driven redraw model yet): PFLAG_DRAWN/PFLAG_DIRTY_MASK
     * writes dropped (AOSP:24736); PFLAG2_VIEW_QUICK_REJECTED store dropped
     * (AOSP:24800-24799) — the quickReject skip itself stays because it
     * changes observable draw calls.
     */
    boolean draw(Canvas canvas, ViewGroup parent, long drawingTime) {
        boolean drawingWithRenderNode = false; // drawsWithRenderNode: mAttachInfo null
        boolean hardwareAcceleratedCanvas = canvas.isHardwareAccelerated();

        final boolean childHasIdentityMatrix = hasIdentityMatrix();
        // Parent flags default is set in the ViewGroup ctor port (AOSP :726-727).
        final int parentFlags = parent.mGroupFlags;

        if (!childHasIdentityMatrix) {
            // concatMatrix only matters with a real transform apply below;
            // staging views carry identity or plain translate props, both
            // covered by the transform getters, so no matrix concat yet.
        }

        if (!childHasIdentityMatrix && hardwareAcceleratedCanvas == false
                && (parentFlags & ViewGroup.FLAG_CLIP_CHILDREN)
                        == ViewGroup.FLAG_CLIP_CHILDREN
                && canvas.quickReject(getLeft(), getTop(), getRight(), getBottom())) {
            return false; // AOSP:24796-24799 (more = false here)
        }

        // AOSP software leg (no RenderNode): the scroller ticks before the
        // scroll offsets are read, which is what advances a fling frame by
        // frame (ScrollView/HorizontalScrollView.computeScroll).
        computeScroll();

        // AOSP's software animation leg evaluates one Transformation per
        // drawing timestamp. An active animation dirties the next frame;
        // fillAfter retains its terminal matrix after completion.
        Animation animation = mAnimation;
        Transformation transformation = null;
        boolean more = false;
        boolean animationWasEnded = animation != null && animation.hasEnded();
        if (animation != null) {
            if (!animation.isInitialized()) {
                animation.initialize(getWidth(), getHeight(),
                        parent.getWidth(), parent.getHeight());
            }
            transformation = new Transformation();
            more = animation.getTransformation(drawingTime, transformation);
            if (more) {
                postInvalidateOnAnimation();
            }
        }

        int restoreTo = canvas.save(); // offsetForScroll = true
        canvas.translate(getLeft() - mScrollX, getTop() - mScrollY);

        // AOSP software child compositing: concatenate T(translation) *
        // T(pivot) * R * S * T(-pivot), then apply alpha to the transformed
        // subtree. rotationX/rotationY remain outside this 2D raster path.
        if (!childHasIdentityMatrix) {
            canvas.translate(getTranslationX(), getTranslationY());
            float pivotX = getPivotX();
            float pivotY = getPivotY();
            canvas.translate(pivotX, pivotY);
            canvas.rotate(getRotation());
            canvas.scale(getScaleX(), getScaleY());
            canvas.translate(-pivotX, -pivotY);
        }
        if (transformation != null) {
            canvas.concat(transformation.getMatrix());
        }
        float alpha = getAlpha() * (transformation == null ? 1.0f
                : transformation.getAlpha());
        if (alpha < 1.0f) {
            canvas.saveLayerAlpha(mScrollX, mScrollY,
                    mScrollX + getWidth(), mScrollY + getHeight(),
                    (int) (alpha * 255));
        }

        // mClipBounds clip (AOSP:24907-24910) has no port state yet.
        if ((parentFlags & ViewGroup.FLAG_CLIP_CHILDREN) != 0) {
            canvas.clipRect(mScrollX, mScrollY,
                    mScrollX + getWidth(), mScrollY + getHeight());
        }

        if ((mPrivateFlags & PFLAG_SKIP_DRAW) == PFLAG_SKIP_DRAW) {
            // AOSP:24966-24969 — skip-draw views dispatch their children.
            dispatchDraw(canvas);
        } else {
            // AOSP:24971-24973 — normal views run the full draw(Canvas).
            draw(canvas);
        }
        canvas.restoreToCount(restoreTo);
        if (animation != null && !more) {
            if (!animation.getFillAfter()) {
                mAnimation = null;
            }
            if (!animationWasEnded) {
                onAnimationEnd();
            }
            invalidate();
        }
        return more;
    }

    boolean hasIdentityMatrix() {
        // AOSP: view matrix identity check over the RenderNode transform
        // props. Staging reads the ported transform getters (defaults are
        // identity until a transform port sets them).
        return getTranslationX() == 0 && getTranslationY() == 0
                && getRotation() == 0 && getRotationX() == 0 && getRotationY() == 0
                && getScaleX() == 1 && getScaleY() == 1;
    }

    public void drawableHotspotChanged(float arg0, float arg1) {
        if (mBackground != null) {
            mBackground.setHotspot(arg0, arg1);
        }
        if (mForegroundInfo != null && mForegroundInfo.mDrawable != null) {
            mForegroundInfo.mDrawable.setHotspot(arg0, arg1);
        }
    }

    /**
     * AOSP View.isInScrollingContainer: true when any ancestor container delays
     * child pressed state so a scroll can cancel it.
     */
    public boolean isInScrollingContainer() {
        ViewParent p = getParent();
        while (p != null && p instanceof ViewGroup) {
            if (((ViewGroup) p).shouldDelayChildPressedState()) {
                return true;
            }
            p = p.getParent();
        }
        return false;
    }

    protected void drawableStateChanged() {
        int[] state = getDrawableState();
        if (mBackground != null && mBackground.isStateful()) {
            mBackground.setState(state);
            invalidate();
        }
        if (mStateListAnimator != null) {
            mStateListAnimator.setState(state);
        }
    }

    public View findFocus() {
        return mFocused ? this : null;
    }

    public final OnBackInvokedDispatcher findOnBackInvokedDispatcher() {
        // AOSP View.java:findOnBackInvokedDispatcher walks to the nearest
        // ancestor providing a dispatcher.
        ViewParent parent = getParent();
        if (parent != null) {
            return parent.findOnBackInvokedDispatcherForChild(this, this);
        }
        return null;
    }

    /**
     * AOSP View.findViewById (lines 27782-27787, final): NO_ID answers
     * null, otherwise the traversal; the device plain-View traversal
     * (findViewTraversal, lines 27732-27737) answers the view itself only
     * when the id matches mID — the shell mirrors both verbatim (a child
     * walk belongs to the ViewGroup port). The bound {@code extends View}
     * matters: it fixes the erasure to {@code (I)Landroid/view/View;}, the
     * descriptor guest call sites resolve (a bare {@code <T>} erases to
     * Object and the invoke misses — same hazard flagged for SkeletonGen's
     * bare type-param emission).
     */
    public final <T extends View> T findViewById(int arg0) {
        if (arg0 == NO_ID) {
            return null;
        }
        return findViewTraversal(arg0);
    }

    /**
     * AOSP View.findViewTraversal (lines 27732-27737): the plain view matches
     * its own id; {@link ViewGroup} overrides this to descend into children.
     */
    @SuppressWarnings("unchecked")
    protected <T extends View> T findViewTraversal(int arg0) {
        return arg0 == mID ? (T) this : null;
    }

    /** AOSP View.BaseSavedState: the common view-state Parcelable base. */
    public static class BaseSavedState implements Parcelable {
        private final Parcelable mSuperState;

        public BaseSavedState(Parcelable superState) {
            mSuperState = superState;
        }

        public BaseSavedState(Parcel source) {
            mSuperState = source.readParcelable(
                    BaseSavedState.class.getClassLoader());
        }

        public Parcelable getSuperState() {
            return mSuperState;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            out.writeParcelable(mSuperState, flags);
        }
    }

    @SuppressWarnings("unchecked")
    public final <T extends View> T findViewWithTag(Object arg0) {
        if (arg0 == null) {
            return null;
        }
        return findViewWithTagTraversal(arg0);
    }

    @SuppressWarnings("unchecked")
    protected <T extends View> T findViewWithTagTraversal(Object arg0) {
        return arg0.equals(getTag()) ? (T) this : null;
    }

    public void findViewsWithText(ArrayList<View> arg0, CharSequence arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->findViewsWithText(Ljava/util/ArrayList;Ljava/lang/CharSequence;I)V");
    }

    protected boolean fitSystemWindows(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->fitSystemWindows(Landroid/graphics/Rect;)Z");
    }

    public View focusSearch(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->focusSearch(I)Landroid/view/View;");
    }

    public void forceHasOverlappingRendering(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->forceHasOverlappingRendering(Z)V");
    }

    public void forceLayout() {
        mLayoutRequested = true;
    }

    public boolean gatherTransparentRegion(Region arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->gatherTransparentRegion(Landroid/graphics/Region;)Z");
    }

    public void generateDisplayHash(String arg0, Rect arg1, Executor arg2, DisplayHashResultCallback arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->generateDisplayHash(Ljava/lang/String;Landroid/graphics/Rect;Ljava/util/concurrent/Executor;Landroid/view/displayhash/DisplayHashResultCallback;)V");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (generateViewId): CAS loop over
     * sNextGeneratedId, clamped below the aapt-generated (high-byte) ID range.
     */
    private static final AtomicInteger
            sNextGeneratedId = new AtomicInteger(1);

    public static int generateViewId() {
        for (;;) {
            final int result = sNextGeneratedId.get();
            // aapt-generated IDs have the high byte nonzero; clamp to the
            // range under that.
            int newValue = result + 1;
            if (newValue > 0x00FFFFFF) {
                newValue = 1; // Roll over to 1, not 0.
            }
            if (sNextGeneratedId.compareAndSet(result, newValue)) {
                return result;
            }
        }
    }

    public CharSequence getAccessibilityClassName() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAccessibilityClassName()Ljava/lang/CharSequence;");
    }

    public View.AccessibilityDelegate getAccessibilityDelegate() {
        // AOSP View.java:getAccessibilityDelegate reads mAccessibilityDelegate.
        return mAccessibilityDelegate;
    }

    public int getAccessibilityLiveRegion() {
        // AOSP View.java:20933 reads PFLAG2_ACCESSIBILITY_LIVE_REGION_MASK;
        // the shell stages the mode as a plain int.
        return mAccessibilityLiveRegion;
    }

    public AccessibilityNodeProvider getAccessibilityNodeProvider() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAccessibilityNodeProvider()Landroid/view/accessibility/AccessibilityNodeProvider;");
    }

    public CharSequence getAccessibilityPaneTitle() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAccessibilityPaneTitle()Ljava/lang/CharSequence;");
    }

    public int getAccessibilityTraversalAfter() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAccessibilityTraversalAfter()I");
    }

    public int getAccessibilityTraversalBefore() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAccessibilityTraversalBefore()I");
    }

    public String getAllowedHandwritingDelegatePackageName() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAllowedHandwritingDelegatePackageName()Ljava/lang/String;");
    }

    public String getAllowedHandwritingDelegatorPackageName() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAllowedHandwritingDelegatorPackageName()Ljava/lang/String;");
    }

    public float getAlpha() {
        // AOSP View.getAlpha: the transformation-info alpha, identity when
        // absent. The shell keeps the single store on the render node.
        return mRenderNode.getAlpha();
    }

    public Animation getAnimation() {
        return mAnimation;
    }

    public Matrix getAnimationMatrix() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAnimationMatrix()Landroid/graphics/Matrix;");
    }

    public IBinder getApplicationWindowToken() {
        // AOSP View.getApplicationWindowToken: the window token's
        // application token; the shell has no WindowManager binder, so the
        // window token itself is the answer.
        return getWindowToken();
    }

    public int[] getAttributeResolutionStack(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAttributeResolutionStack(I)[I");
    }

    public Map<Integer, Integer> getAttributeSourceResourceMap() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAttributeSourceResourceMap()Ljava/util/Map;");
    }

    public String[] getAutofillHints() {
        // AOSP View.java:getAutofillHints reads mAutofillHints.
        return mAutofillHints;
    }

    /** AOSP View.getAutofillId: this view's autofill identity. */
    public final AutofillId getAutofillId() {
        return new AutofillId(getId());
    }

    public int getAutofillType() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAutofillType()I");
    }

    public AutofillValue getAutofillValue() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getAutofillValue()Landroid/view/autofill/AutofillValue;");
    }

    public Drawable getBackground() {
        // AOSP View.java: mBackground (null without a background set/setter —
        // setBackground is a wall when anything calls it).
        return mBackground;
    }

    public BlendMode getBackgroundTintBlendMode() {
        if (mBackgroundTint == null) {
            return null;
        }
        if (mBackgroundTint.mTintBlendMode != null) {
            return mBackgroundTint.mTintBlendMode;
        }
        return blendModeFor(mBackgroundTint.mTintMode);
    }

    public ColorStateList getBackgroundTintList() {
        return mBackgroundTint == null ? null : mBackgroundTint.mTintList;
    }

    public PorterDuff.Mode getBackgroundTintMode() {
        return mBackgroundTint == null ? null : mBackgroundTint.mTintMode;
    }

    public int getBaseline() {
        // AOSP View.java: the base class has no baseline; text-bearing
        // subclasses (TextView) override with the first line's baseline.
        return -1;
    }

    /** Ported from AOSP {@code View#getBottom} field getter. */
    public final int getBottom() {
        return mBottom;
    }

    protected float getBottomFadingEdgeStrength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getBottomFadingEdgeStrength()F");
    }

    protected int getBottomPaddingOffset() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getBottomPaddingOffset()I");
    }

    public float getCameraDistance() {
        // Ported from aosp-mirror/platform_frameworks_base
        // core/java/android/view/View.java (getCameraDistance):
        // mRenderNode value scaled by densityDpi; our pipeline has no
        // Resources/metrics hand-field yet, so dpi = 1 (round-trips the
        // setter symmetrically).
        return mRenderNode.getCameraDistance() * 1.0f;
    }

    /**
     * Clip-bounds state ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java ({@code mClipBounds}). Non-final for
     * field sync (key {@code View;.mClipBounds}); null means no clipping.
     */
    protected Rect mClipBounds;

    /*
     * Draw-chain state (AOSP View.java fields, staging reductions noted at
     * each use site). mBackground backs getBackground (AOSP View.java mBackground,
     * default null); mPrivateFlags carries only the bits the draw port reads;
     * scroll offsets default to theunscrolled view.
     */
    protected Drawable mBackground;

    /** AOSP mCurrentAnimation: the active legacy view animation, if any. */
    private Animation mAnimation;

    /** AOSP {@code View.mBackgroundTint}: the pending background tint. */
    private BackgroundTintInfo mBackgroundTint;

    /** AOSP mBackgroundSizeChanged: the background's bounds follow the view. */
    private boolean mBackgroundSizeChanged;

    /**
     * AOSP {@code View.ForegroundInfo} (staging reduction: no {@code TintInfo}
     * because the foreground-tint setters are still gaps). Holds the foreground
     * drawable and the gravity used to place it.
     */
    private static final class ForegroundInfo {
        private Drawable mDrawable;
        private int mGravity = Gravity.FILL;
        private boolean mInsidePadding = true;
        private boolean mBoundsChanged = true;
        private final Rect mSelfBounds = new Rect();
        private final Rect mOverlayBounds = new Rect();
    }

    /** AOSP mForegroundInfo: lazily created by {@link #setForeground}. */
    private ForegroundInfo mForegroundInfo;

    // AOSP View.java:2752: PFLAG_SKIP_DRAW = 0x80 (@hide constant, cited).
    private static final int PFLAG_SKIP_DRAW = 0x00000080;

    protected int mPrivateFlags;

    /**
     * AOSP View.mLayerType: one of LAYER_TYPE_NONE/SOFTWARE/HARDWARE. The
     * shell's raster pipeline has no layer compositing, so the value only
     * round-trips through setLayerType/getLayerType (Compose's ViewLayer
     * switches it per frame and reads it back for its draw strategy).
     */
    private int mLayerType = LAYER_TYPE_NONE;

    protected int mMeasuredWidth;
    protected int mMeasuredHeight;
    private static final int PFLAG_MEASURED_DIMENSION_SET = 0x80000000;

    /** AOSP View.mOldWidthMeasureSpec / mOldHeightMeasureSpec: the specs the
     *  last measure pass used, so an unchanged request can skip onMeasure. */
    private int mOldWidthMeasureSpec = Integer.MIN_VALUE;
    private int mOldHeightMeasureSpec = Integer.MIN_VALUE;

    /** AOSP PFLAG_FORCE_LAYOUT surrogate, read by isLayoutRequested(). */
    private boolean mLayoutRequested = true;

    /** AOSP PFLAG_LAYOUT_REQUIRED surrogate: a measure pass ran, so the
     *  next layout call must run onLayout even when bounds are unchanged. */
    private boolean mLayoutRequired = true;

    /** AOSP PFLAG3_IS_LAID_OUT surrogate: layout() has run once. */
    private boolean mLaidOut;

    /** AOSP View.mPaddingLeft/Top/Right/Bottom (resolved absolute storage). */
    protected int mPaddingLeft;
    protected int mPaddingTop;
    protected int mPaddingRight;
    protected int mPaddingBottom;

    /** AOSP View.UNDEFINED_PADDING. */
    private static final int UNDEFINED_PADDING = Integer.MIN_VALUE;

    /**
     * AOSP View's user padding bookkeeping: the raw left/right initial values
     * (possibly promoted from the background drawable), relative start/end,
     * the resolved absolute values, and whether an explicit left/right value
     * overrides background padding.
     */
    protected int mUserPaddingLeft;
    protected int mUserPaddingRight;
    protected int mUserPaddingBottom;
    private int mUserPaddingLeftInitial;
    private int mUserPaddingRightInitial;
    private int mUserPaddingStart = UNDEFINED_PADDING;
    private int mUserPaddingEnd = UNDEFINED_PADDING;
    private boolean mLeftPaddingDefined;
    private boolean mRightPaddingDefined;
    private boolean mPaddingResolved;

    /** AOSP View.sUseZeroUnspecifiedMeasureSpec (target &lt; M compatibility). */
    static boolean sUseZeroUnspecifiedMeasureSpec;

    /** AOSP View.mViewFlags WILL_NOT_DRAW tracked as a plain boolean. */
    private boolean mWillNotDraw;

    /** AOSP View.mMinWidth / mMinHeight (setMinimumWidth/Height). */
    private int mMinWidth;
    private int mMinHeight;

    /**
     * AOSP View text-alignment/direction state, kept as the raw value the
     * guest set plus the resolved value the bits in {@code mPrivateFlags2}
     * would carry. AOSP's resolved defaults are
     * {@link #TEXT_ALIGNMENT_GRAVITY} and
     * {@link #TEXT_DIRECTION_FIRST_STRONG}; resolution runs from
     * {@link #measure(int, int)} like AOSP's
     * {@code resolveRtlPropertiesIfNeeded()}.
     */
    private int mTextAlignment = TEXT_ALIGNMENT_INHERIT;
    private int mResolvedTextAlignment = TEXT_ALIGNMENT_GRAVITY;
    private boolean mTextAlignmentResolved;
    private int mTextDirection = TEXT_DIRECTION_INHERIT;
    private int mResolvedTextDirection = TEXT_DIRECTION_FIRST_STRONG;
    private boolean mTextDirectionResolved;

    protected int mScrollX;
    protected int mScrollY;

    /** Ported from AOSP {@code View#getClipBounds()}: copy or null. */
    public Rect getClipBounds() {
        return (mClipBounds != null) ? new Rect(mClipBounds) : null;
    }

    /** Ported from AOSP {@code View#getClipBounds(Rect)}. */
    public boolean getClipBounds(Rect arg0) {
        if (mClipBounds != null) {
            arg0.set(mClipBounds);
            return true;
        }
        return false;
    }

    /** Ported from AOSP {@code View#getClipToOutline}: RenderNode read. */
    public final boolean getClipToOutline() {
        return mRenderNode.getClipToOutline();
    }

    public final ContentCaptureSession getContentCaptureSession() {
        // AOSP frameworks-base core/java/android/view/View.java:10988-10990
        // getContentCaptureSession: cached session or the context's default
        // manager session; the disabled walk-through returns null when
        // content capture is off for this view. The desktop raises no
        // content-capture service (matches the interpreter's null builtin).
        return null;
    }

    public CharSequence getContentDescription() {
        return mContentDescription;
    }

    public final int getContentSensitivity() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getContentSensitivity()I");
    }

    /** AOSP View.getContext (View.java:17297-17299). */
    public final Context getContext() {
        return mContext;
    }

    private ContextMenu.ContextMenuInfo mContextMenuInfo;

    public ContextMenu.ContextMenuInfo getContextMenuInfo() {
        return mContextMenuInfo;
    }

    protected void setContextMenuInfo(ContextMenu.ContextMenuInfo info) {
        mContextMenuInfo = info;
    }

    public final boolean getDefaultFocusHighlightEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDefaultFocusHighlightEnabled()Z");
    }

    public static int getDefaultSize(int arg0, int arg1) {
        int result = arg0;
        int specMode = MeasureSpec.getMode(arg1);
        int specSize = MeasureSpec.getSize(arg1);
        if (specMode == MeasureSpec.MODE_AT_MOST
                || specMode == MeasureSpec.MODE_EXACTLY) {
            result = specSize;
        }
        return result;
    }

    public Display getDisplay() {
        // AOSP View.java: attached views report the window's display; an
        // unattached view has none (ViewCompat's API 17 bridge relies on
        // this).
        final AttachInfo attachInfo = mAttachInfo;
        if (attachInfo != null) {
            return attachInfo.mDisplay;
        }
        return null;
    }

    public final int[] getDrawableState() {
        return onCreateDrawableState(0);
    }

    public Bitmap getDrawingCache() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDrawingCache()Landroid/graphics/Bitmap;");
    }

    public Bitmap getDrawingCache(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDrawingCache(Z)Landroid/graphics/Bitmap;");
    }

    public int getDrawingCacheBackgroundColor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDrawingCacheBackgroundColor()I");
    }

    public int getDrawingCacheQuality() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDrawingCacheQuality()I");
    }

    public void getDrawingRect(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getDrawingRect(Landroid/graphics/Rect;)V");
    }

    public long getDrawingTime() {
        // AOSP View.java:23414: mAttachInfo != null ? mAttachInfo.mDrawingTime
        // : 0. ViewRootImpl stamps mDrawingTime before each draw.
        return mAttachInfo != null ? mAttachInfo.mDrawingTime : 0;
    }

    /** Ported from AOSP {@code View#getElevation}: RenderNode read. */
    public float getElevation() {
        return mRenderNode.getElevation();
    }

    public int getExplicitStyle() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getExplicitStyle()I");
    }

    public boolean getFilterTouchesWhenObscured() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getFilterTouchesWhenObscured()Z");
    }

    private boolean mFitsSystemWindows;

    /** AOSP View.getFitsSystemWindows: the view's declared inset policy. */
    public boolean getFitsSystemWindows() {
        return mFitsSystemWindows;
    }

    /**
     * AOSP {@code View#getFocusable}: the declared focusable setting
     * ({@link #NOT_FOCUSABLE}, {@link #FOCUSABLE}, or {@link #FOCUSABLE_AUTO}).
     * The shell stores the value as-is in {@code mFocusable}.
     */
    public int getFocusable() {
        return mFocusable;
    }

    public ArrayList<View> getFocusables(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getFocusables(I)Ljava/util/ArrayList;");
    }

    public void getFocusedRect(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getFocusedRect(Landroid/graphics/Rect;)V");
    }

    public Drawable getForeground() {
        return mForegroundInfo != null ? mForegroundInfo.mDrawable : null;
    }

    public int getForegroundGravity() {
        return mForegroundInfo != null ? mForegroundInfo.mGravity
                : Gravity.START | Gravity.TOP;
    }

    /**
     * AOSP {@code View#isForegroundInsidePadding}: whether the foreground
     * draws inside the padding region (default true).
     */
    public boolean isForegroundInsidePadding() {
        return mForegroundInfo != null ? mForegroundInfo.mInsidePadding : true;
    }

    public BlendMode getForegroundTintBlendMode() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getForegroundTintBlendMode()Landroid/graphics/BlendMode;");
    }

    public ColorStateList getForegroundTintList() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getForegroundTintList()Landroid/content/res/ColorStateList;");
    }

    public PorterDuff.Mode getForegroundTintMode() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getForegroundTintMode()Landroid/graphics/PorterDuff$Mode;");
    }

    public float getFrameContentVelocity() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getFrameContentVelocity()F");
    }

    public final boolean getGlobalVisibleRect(Rect arg0) {
        return getGlobalVisibleRect(arg0, null);
    }

    public boolean getGlobalVisibleRect(Rect arg0, Point arg1) {
        if (!isShown()) {
            return false;
        }
        int[] location = new int[2];
        getLocationOnScreen(location);
        arg0.set(location[0], location[1],
                location[0] + mRight - mLeft, location[1] + mBottom - mTop);
        if (arg1 != null) {
            arg1.x = location[0];
            arg1.y = location[1];
        }
        return true;
    }

    /**
     * AOSP View.getHandler (View.java:21262-21268): the attach info's handler
     * when attached, null otherwise. The shell's AttachInfo is still the
     * {@link #mAttachInfo} marker object (no AttachInfo members yet), so the
     * main-looper handler is kept on the view as the stand-in for
     * {@code attachInfo.mHandler}.
     */
    public Handler getHandler() {
        return mAttachInfo != null ? mAttachInfo.mHandler : null;
    }

    public float getHandwritingBoundsOffsetBottom() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingBoundsOffsetBottom()F");
    }

    public float getHandwritingBoundsOffsetLeft() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingBoundsOffsetLeft()F");
    }

    public float getHandwritingBoundsOffsetRight() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingBoundsOffsetRight()F");
    }

    public float getHandwritingBoundsOffsetTop() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingBoundsOffsetTop()F");
    }

    public int getHandwritingDelegateFlags() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingDelegateFlags()I");
    }

    public Runnable getHandwritingDelegatorCallback() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHandwritingDelegatorCallback()Ljava/lang/Runnable;");
    }

    public final boolean getHasOverlappingRendering() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHasOverlappingRendering()Z");
    }

    public void getHitRect(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHitRect(Landroid/graphics/Rect;)V");
    }

    public int getHorizontalFadingEdgeLength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHorizontalFadingEdgeLength()I");
    }

    protected int getHorizontalScrollbarHeight() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHorizontalScrollbarHeight()I");
    }

    public Drawable getHorizontalScrollbarThumbDrawable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHorizontalScrollbarThumbDrawable()Landroid/graphics/drawable/Drawable;");
    }

    public Drawable getHorizontalScrollbarTrackDrawable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getHorizontalScrollbarTrackDrawable()Landroid/graphics/drawable/Drawable;");
    }

    /** AOSP View.getId (lines 27987-27989): the raw mID field. */
    public int getId() {
        return mID;
    }

    /** AOSP View field mID, defaulting to NO_ID. */
    private int mID = NO_ID;

    public int getImportantForAccessibility() {
        // AOSP frameworks-base core/java/android/view/View.java#getImportantForAccessibility:
        // returns mImportantForAccessibility (default AUTO = 0); no view
        // hierarchy/accessibility services headless → 0
        // (matches the interpreter's headless builtin).
        return 0;
    }

    public int getImportantForAutofill() {
        // AOSP View.java:getImportantForAutofill reads the stored mode.
        return mImportantForAutofill;
    }

    public int getImportantForContentCapture() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getImportantForContentCapture()I");
    }

    public boolean getKeepScreenOn() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getKeepScreenOn()Z");
    }

    public KeyEvent.DispatcherState getKeyDispatcherState() {
        // AOSP returns the window's shared AttachInfo dispatcher state; the
        // shell keeps one per view until a real AttachInfo exists.
        if (mKeyDispatcherState == null) {
            mKeyDispatcherState = new KeyEvent.DispatcherState();
        }
        return mKeyDispatcherState;
    }

    public int getLabelFor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getLabelFor()I");
    }

    public int getLayerType() {
        // AOSP View.getLayerType: the staged mLayerType.
        return mLayerType;
    }

    /**
     * Mirror state for layout params: the SDK stub jar declares no
     * instance fields, so interpreter framework-dispatch synchronizes the
     * {@code View;.mLayoutParams} mapping key onto this field.
     */
    protected ViewGroup.LayoutParams mLayoutParams;

    /**
     * Mirror state for the view tree: framework-dispatch syncs the model
     * keys ({@code View;.mParent}, {@code View;.mAttached}) onto these
     * fields so ported ViewGroup bodies (addViewInLayout attaches,
     * removeAllViews detaches) mutate the same state the legacy builtin
     * readers use, and the interpreter unbridges mirrors back to their
     * model objects after every dispatch.
     */
    protected ViewParent mParent;

    protected int mAttached;

    /**
     * Nested-scrolling child state, mirroring AOSP View (mNestedScrollingParent
     * and the PFLAG3_NESTED_SCROLLING_ENABLED bit of mPrivateFlags3). The shell
     * does not model the private flag words, so the enabled bit is a boolean;
     * the parent reference is the cooperative ancestor found by
     * {@link #startNestedScroll(int)}.
     */
    private ViewParent mNestedScrollingParent;

    private boolean mNestedScrollingEnabled;

    /**
     * AOSP View.mTransientStateCount: reference count behind
     * PFLAG3_HAS_TRANSIENT_STATE, so nested/transient clients (an item
     * animator plus a RecyclerView holder) cannot clear each other's state.
     */
    private int mTransientStateCount;

    /** AOSP View.mAnimator: the cached animator handed out by animate(). */
    private ViewPropertyAnimator mAnimator;

    /** AOSP View.mTempNestedScrollConsumed: reused consumed-array scratch. */
    private int[] mTempNestedScrollConsumed;

    /**
     * Mirror state for the layout geometry: syncs the model keys
     * ({@code View;.mLeft} / {@code .mTop} / {@code .mRight} /
     * {@code .mBottom}) onto these fields; still default-zero until a
     * layout pass writes them.
     */
    protected int mLeft;

    protected int mTop;

    protected int mRight;

    protected int mBottom;

    /** AOSP View.getLayoutParams: null until inflation or attachment assigns it. */
    public ViewGroup.LayoutParams getLayoutParams() {
        return mLayoutParams;
    }

    /**
     * AOSP View.getLayoutDirection: resolve explicit direction, inherit from
     * the parent, or derive the locale direction. Resolution is deliberately
     * computed on read so an ancestor update is visible to every inheriting
     * descendant without a parallel resolved-bits cache.
     */
    public int getLayoutDirection() {
        switch (mRawLayoutDirection) {
            case LAYOUT_DIRECTION_RTL:
                return LAYOUT_DIRECTION_RTL;
            case LAYOUT_DIRECTION_INHERIT:
                return mParent == null ? LAYOUT_DIRECTION_LTR
                        : mParent.getLayoutDirection();
            case LAYOUT_DIRECTION_LOCALE:
                return android.text.TextUtils.getLayoutDirectionFromLocale(
                        getResources().getConfiguration().getLocales().get(0));
            case LAYOUT_DIRECTION_LTR:
            default:
                return LAYOUT_DIRECTION_LTR;
        }
    }

    private int mRawLayoutDirection = LAYOUT_DIRECTION_INHERIT;

    /** AOSP View.isLayoutRtl: whether the resolved direction is RTL. */
    public boolean isLayoutRtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    /** AOSP View.hasRtlSupport: manifest android:supportsRtl flag. */
    private boolean hasRtlSupport() {
        return mContext != null && mContext.getApplicationInfo().hasRtlSupport();
    }

    /**
     * AOSP View.isRtlCompatibilityMode: pre-Jelly-Bean-MR1 targets and apps
     * without RTL support resolve relative padding as left/right without
     * mirroring.
     */
    private boolean isRtlCompatibilityMode() {
        final int targetSdkVersion = mContext == null ? 0
                : mContext.getApplicationInfo().targetSdkVersion;
        return targetSdkVersion < Build.VERSION_CODES.JELLY_BEAN_MR1
                || !hasRtlSupport();
    }

    /** Ported from AOSP {@code View#getLeft} field getter. */
    public final int getLeft() {
        return mLeft;
    }

    protected float getLeftFadingEdgeStrength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getLeftFadingEdgeStrength()F");
    }

    protected int getLeftPaddingOffset() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getLeftPaddingOffset()I");
    }

    public final boolean getLocalVisibleRect(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getLocalVisibleRect(Landroid/graphics/Rect;)Z");
    }

    public void getLocationInSurface(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getLocationInSurface([I)V");
    }

    /**
     * Location pair ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (getLocationInWindow /
     * transformFromViewToWindowSpace / getLocationOnScreen): array-length
     * guard, then the unattached-view branch zeroes the location
     * (mAttachInfo is absent in this pipeline - window-space transforms
     * and the window offset land with the wm ports).
     */
    public void getLocationInWindow(int[] arg0) {
        if (arg0 == null || arg0.length < 2) {
            throw new IllegalArgumentException(
                    "outLocation must be an array of two integers");
        }
        getLocationOnScreen(arg0);
    }

    public void getLocationOnScreen(int[] arg0) {
        int x = mLeft;
        int y = mTop;
        ViewParent parent = mParent;
        while (parent instanceof View view) {
            x += view.mLeft - view.mScrollX;
            y += view.mTop - view.mScrollY;
            parent = view.mParent;
        }
        arg0[0] = x;
        arg0[1] = y;
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#getMatrix: the
     * view's local-to-parent transform, read from its RenderNode (AOSP caches
     * it in mTransformationInfo; the shell recomposes it into a fresh Matrix
     * per call). Callers must not modify the result - Compose's
     * LayerMatrixCache copies it, matching the AOSP contract.
     */
    public Matrix getMatrix() {
        Matrix matrix = new Matrix();
        if (!mRenderNode.hasIdentityMatrix()) {
            mRenderNode.getMatrix(matrix);
        }
        return matrix;
    }

    public final int getMeasuredHeight() {
        return mMeasuredHeight & MEASURED_SIZE_MASK;
    }

    public final int getMeasuredHeightAndState() {
        return mMeasuredHeight;
    }

    public final int getMeasuredState() {
        return (mMeasuredWidth & MEASURED_STATE_MASK)
                | ((mMeasuredHeight >> MEASURED_HEIGHT_STATE_SHIFT)
                        & (MEASURED_STATE_MASK
                                >> MEASURED_HEIGHT_STATE_SHIFT));
    }

    public final int getMeasuredWidth() {
        return mMeasuredWidth & MEASURED_SIZE_MASK;
    }

    public final int getMeasuredWidthAndState() {
        return mMeasuredWidth;
    }

    public int getMinimumHeight() {
        // AOSP View.java:14314 reads mMinHeight.
        return mMinHeight;
    }

    public int getMinimumWidth() {
        return mMinWidth;
    }

    /**
     * AOSP hidden {@code View.getMinHeight} (used by widget measurement;
     * not in the public stub jar).
     */
    public int getMinHeight() {
        return mMinHeight;
    }

    /** AOSP hidden {@code View.getMinWidth}. */
    public int getMinWidth() {
        return mMinWidth;
    }

    public int getNextClusterForwardId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextClusterForwardId()I");
    }

    public int getNextFocusDownId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextFocusDownId()I");
    }

    public int getNextFocusForwardId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextFocusForwardId()I");
    }

    public int getNextFocusLeftId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextFocusLeftId()I");
    }

    public int getNextFocusRightId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextFocusRightId()I");
    }

    public int getNextFocusUpId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getNextFocusUpId()I");
    }

    public View.OnFocusChangeListener getOnFocusChangeListener() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getOnFocusChangeListener()Landroid/view/View$OnFocusChangeListener;");
    }

    public int getOutlineAmbientShadowColor() {
        return mRenderNode.getAmbientShadowColor();
    }

    public int getOutlineSpotShadowColor() {
        return mRenderNode.getSpotShadowColor();
    }

    public int getOverScrollMode() {
        // AOSP View.java:getOverScrollMode reads mOverScrollMode, which the
        // ctor seeds from the android:overScrollMode attribute.
        return mOverScrollMode;
    }

    public ViewOverlay getOverlay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getOverlay()Landroid/view/ViewOverlay;");
    }

    public int getPaddingBottom() {
        return mPaddingBottom;
    }

    public int getPaddingEnd() {
        if (!isPaddingResolved()) {
            resolvePadding();
        }
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL
                ? mPaddingLeft : mPaddingRight;
    }

    public int getPaddingLeft() {
        if (!isPaddingResolved()) {
            resolvePadding();
        }
        return mPaddingLeft;
    }

    public int getPaddingRight() {
        if (!isPaddingResolved()) {
            resolvePadding();
        }
        return mPaddingRight;
    }

    public int getPaddingStart() {
        if (!isPaddingResolved()) {
            resolvePadding();
        }
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL
                ? mPaddingRight : mPaddingLeft;
    }

    public int getPaddingTop() {
        return mPaddingTop;
    }

    /** AOSP View.isPaddingResolved. */
    boolean isPaddingResolved() {
        return mPaddingResolved;
    }

    /** AOSP View.resolvePadding: resolve relative padding for direction. */
    public void resolvePadding() {
        final int resolvedLayoutDirection = getLayoutDirection();
        if (!isRtlCompatibilityMode()) {
            if (mBackground != null
                    && (!mLeftPaddingDefined || !mRightPaddingDefined)) {
                Rect padding = new Rect();
                mBackground.getPadding(padding);
                if (!mLeftPaddingDefined) {
                    mUserPaddingLeftInitial = padding.left;
                }
                if (!mRightPaddingDefined) {
                    mUserPaddingRightInitial = padding.right;
                }
            }
            switch (resolvedLayoutDirection) {
                case LAYOUT_DIRECTION_RTL:
                    if (mUserPaddingStart != UNDEFINED_PADDING) {
                        mUserPaddingRight = mUserPaddingStart;
                    } else {
                        mUserPaddingRight = mUserPaddingRightInitial;
                    }
                    if (mUserPaddingEnd != UNDEFINED_PADDING) {
                        mUserPaddingLeft = mUserPaddingEnd;
                    } else {
                        mUserPaddingLeft = mUserPaddingLeftInitial;
                    }
                    break;
                case LAYOUT_DIRECTION_LTR:
                default:
                    if (mUserPaddingStart != UNDEFINED_PADDING) {
                        mUserPaddingLeft = mUserPaddingStart;
                    } else {
                        mUserPaddingLeft = mUserPaddingLeftInitial;
                    }
                    if (mUserPaddingEnd != UNDEFINED_PADDING) {
                        mUserPaddingRight = mUserPaddingEnd;
                    } else {
                        mUserPaddingRight = mUserPaddingRightInitial;
                    }
                    break;
            }
            mUserPaddingBottom = (mUserPaddingBottom >= 0)
                    ? mUserPaddingBottom : mPaddingBottom;
        }
        internalSetPadding(mUserPaddingLeft, mPaddingTop, mUserPaddingRight,
                mUserPaddingBottom);
        onRtlPropertiesChanged(resolvedLayoutDirection);
        onResolveDrawables(resolvedLayoutDirection);
        mPaddingResolved = true;
    }

    /**
     * AOSP View.onResolveDrawables: hook for drawable-backed views to push the
     * resolved layout direction to their drawables.
     */
    public void onResolveDrawables(int layoutDirection) {
    }

    /** AOSP View.resetResolvedPadding. */
    public void resetResolvedPadding() {
        resetResolvedPaddingInternal();
    }

    /** AOSP View.resetResolvedPaddingInternal. */
    void resetResolvedPaddingInternal() {
        mPaddingResolved = false;
    }

    /** AOSP View.getParent (View.java:18873-18875) — final in AOSP; guests
     * cannot override it. */
    public final ViewParent getParent() {
        return mParent;
    }

    public ViewParent getParentForAccessibility() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getParentForAccessibility()Landroid/view/ViewParent;");
    }

    public final OutcomeReceiver<GetCredentialResponse, GetCredentialException> getPendingCredentialCallback() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getPendingCredentialCallback()Landroid/os/OutcomeReceiver;");
    }

    public final GetCredentialRequest getPendingCredentialRequest() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getPendingCredentialRequest()Landroid/credentials/GetCredentialRequest;");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java ctor
     * ({@code mRenderNode = RenderNode.create(name, ViewAnimationHostBridge)}):
     * the animation-host bridge is unported internal machinery, so the node
     * names itself the concrete class with a null host. Non-final for field
     * sync (key {@code View;.mRenderNode}).
     */
    protected RenderNode mRenderNode =
            new RenderNode(getClass().getName());

    /** AOSP View.mStateListAnimator: state-driven property animations. */
    private StateListAnimator mStateListAnimator;

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java ({@code mOutlineProvider}, default
     * {@code ViewOutlineProvider.BACKGROUND}). Non-final for field sync
     * (key {@code View;.mOutlineProvider}).
     */
    protected ViewOutlineProvider mOutlineProvider =
            ViewOutlineProvider.BACKGROUND;

    /**
     * Ported from AOSP {@code View#setOutlineProvider}: identity-guarded
     * assignment; the invalidateOutline leg is unported invalidation
     * machinery (no draw pipeline yet).
     */
    public void setOutlineProvider(ViewOutlineProvider arg0) {
        if (mOutlineProvider != arg0) {
            mOutlineProvider = arg0;
        }
    }

    /** Ported from AOSP {@code View#getOutlineProvider}. */
    public ViewOutlineProvider getOutlineProvider() {
        return mOutlineProvider;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (sanitizeFloatPropertyValue):
     * out-of-range transform values clamp to the range (the AOSP
     * sThrowOnInvalidFloatProperties debug throw leg is omitted).
     */
    private static float sanitizeFloatPropertyValue(float value,
            String propertyName) {
        float min = -Float.MAX_VALUE;
        float max = Float.MAX_VALUE;
        if (value >= min && value <= max) {
            return value;
        }
        if (value < min || value == Float.NEGATIVE_INFINITY) {
            return min;
        }
        if (value > max || Float.isInfinite(value)) {
            return max;
        }
        return value;
    }

    public float getPivotX() {
        // Ported from AOSP getPivotX: reads straight from the RenderNode.
        return mRenderNode.getPivotX();
    }

    public float getPivotY() {
        return mRenderNode.getPivotY();
    }

    /** AOSP View.mPointerIcon: the icon the view resolved for hover. */
    private PointerIcon mPointerIcon;

    /** AOSP View.getPointerIcon: the icon set by {@link #setPointerIcon}. */
    public PointerIcon getPointerIcon() {
        return mPointerIcon;
    }

    public final List<Rect> getPreferKeepClearRects() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getPreferKeepClearRects()Ljava/util/List;");
    }

    public String[] getReceiveContentMimeTypes() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getReceiveContentMimeTypes()[Ljava/lang/String;");
    }

    public float getRequestedFrameRate() {
        // AOSP View.getRequestedFrameRate: the recorded preference, 0 by
        // default (REQUESTED_FRAME_RATE_CATEGORY_DEFAULT).
        return mPreferredFrameRate;
    }

    /** AOSP View.getResources() (lines 25854-25856 return the field seeded
     * from the context — shell ctor seeds the same, lines 5853-5855). */
    private Context mContext;

    private Resources mResources;

    public Resources getResources() {
        return mResources;
    }

    public final boolean getRevealOnFocusHint() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getRevealOnFocusHint()Z");
    }

    /** Ported from AOSP {@code View#getRight} field getter. */
    public final int getRight() {
        return mRight;
    }

    protected float getRightFadingEdgeStrength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getRightFadingEdgeStrength()F");
    }

    protected int getRightPaddingOffset() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getRightPaddingOffset()I");
    }

    public AttachedSurfaceControl getRootSurfaceControl() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getRootSurfaceControl()Landroid/view/AttachedSurfaceControl;");
    }

    public View getRootView() {
        View root = this;
        while (root.mParent instanceof View parent) {
            root = parent;
        }
        return root;
    }

    public WindowInsets getRootWindowInsets() {
        if (mAttachInfo == null) {
            return null;
        }
        View root = getRootView();
        return WindowInsets.desktop(root.getWidth(), root.getHeight());
    }

    /**
     * Transform getters ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (getRotation/getRotationX/
     * getRotationY/getScaleX/getScaleY): direct RenderNode reads; rotation
     * is the node's rotationZ.
     */
    public float getRotation() {
        return mRenderNode.getRotationZ();
    }

    public float getRotationX() {
        return mRenderNode.getRotationX();
    }

    public float getRotationY() {
        return mRenderNode.getRotationY();
    }

    public float getScaleX() {
        return mRenderNode.getScaleX();
    }

    public float getScaleY() {
        return mRenderNode.getScaleY();
    }

    public int getScrollBarDefaultDelayBeforeFade() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollBarDefaultDelayBeforeFade()I");
    }

    public int getScrollBarFadeDuration() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollBarFadeDuration()I");
    }

    public int getScrollBarSize() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollBarSize()I");
    }

    public int getScrollBarStyle() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollBarStyle()I");
    }

    public int getScrollCaptureHint() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollCaptureHint()I");
    }

    public int getScrollIndicators() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getScrollIndicators()I");
    }

    public final int getScrollX() {
        // AOSP View.java: mScrollX field read (scroll model lands later).
        return mScrollX;
    }

    public final int getScrollY() {
        // AOSP View.java: mScrollY field read (scroll model lands later).
        return mScrollY;
    }

    public int getSolidColor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getSolidColor()I");
    }

    public int getSourceLayoutResId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getSourceLayoutResId()I");
    }

    public final CharSequence getStateDescription() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getStateDescription()Ljava/lang/CharSequence;");
    }

    /** AOSP View.getStateListAnimator: the currently attached animator. */
    public StateListAnimator getStateListAnimator() {
        return mStateListAnimator;
    }

    protected int getSuggestedMinimumHeight() {
        int suggested = mMinHeight;
        if (mBackground != null) {
            suggested = Math.max(suggested, mBackground.getMinimumHeight());
        }
        return suggested;
    }

    protected int getSuggestedMinimumWidth() {
        int suggested = mMinWidth;
        if (mBackground != null) {
            suggested = Math.max(suggested, mBackground.getMinimumWidth());
        }
        return suggested;
    }

    public CharSequence getSupplementalDescription() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getSupplementalDescription()Ljava/lang/CharSequence;");
    }

    /** AOSP View.getSystemGestureExclusionRects: retained local-space rects. */
    public List<Rect> getSystemGestureExclusionRects() {
        return mSystemGestureExclusionRects;
    }

    private List<Rect> mSystemGestureExclusionRects = List.of();

    /** AOSP field mSystemUiVisibility; setter/getter below. */
    private int mSystemUiVisibility;

    /** AOSP View.mViewFlags visibility bits: VISIBLE/INVISIBLE/GONE. */
    private int mVisibility = VISIBLE;

    /**
     * AOSP View.getSystemUiVisibility (lines 29011-29013): plain field
     * return of the flags stored by setSystemUiVisibility — the shell
     * stores the same value with no visibility dispatch (nothing presents
     * it at the display layer yet).
     */
    public int getSystemUiVisibility() {
        return mSystemUiVisibility;
    }

    public Object getTag() {
        return mTag;
    }

    /**
     * AOSP View.getTag(int) (lines 28042-28045) — null when no keyed tag
     * was stored. The device holds mKeyedTags in a SparseArray<Object>;
     * the shell mirrors the store through a host HashMap (framework-internal
     * storage only — guests cross it as opaque java.lang.Object).
     */
    public Object getTag(int arg0) {
        if (mKeyedTags != null) {
            return mKeyedTags.get(arg0);
        }
        return null;
    }

    /** AOSP View.getRawTextAlignment: the value set on this view. */
    public int getRawTextAlignment() {
        return mTextAlignment;
    }

    /** AOSP View.getRawTextDirection: the value set on this view. */
    public int getRawTextDirection() {
        return mTextDirection;
    }

    /** AOSP View.getTextAlignment: the resolved text alignment. */
    public int getTextAlignment() {
        return mResolvedTextAlignment;
    }

    /**
     * Ported from AOSP View.resolveTextAlignment: an inherited alignment
     * copies the parent's resolved value once the parent is resolved;
     * otherwise the platform default gravity stands. Resolution runs from
     * {@link #measure(int, int)}.
     */
    public boolean resolveTextAlignment() {
        mTextAlignmentResolved = false;
        mResolvedTextAlignment = TEXT_ALIGNMENT_GRAVITY;
        // AOSP gates resolution on ApplicationInfo.hasRtlSupport(); the
        // shell models modern apps, where supportsRtl defaults to true.
        final int textAlignment = getRawTextAlignment();
        switch (textAlignment) {
            case TEXT_ALIGNMENT_INHERIT:
                if (!canResolveTextAlignment()) {
                    // No parent to inherit from: keep the default and leave
                    // resolution pending, exactly like AOSP.
                    return false;
                }
                if (!mParent.isTextAlignmentResolved()) {
                    return false;
                }
                int parentAlignment = mParent.getTextAlignment();
                switch (parentAlignment) {
                    case TEXT_ALIGNMENT_GRAVITY:
                    case TEXT_ALIGNMENT_TEXT_START:
                    case TEXT_ALIGNMENT_TEXT_END:
                    case TEXT_ALIGNMENT_CENTER:
                    case TEXT_ALIGNMENT_VIEW_START:
                    case TEXT_ALIGNMENT_VIEW_END:
                        mResolvedTextAlignment = parentAlignment;
                        break;
                    default:
                        break;
                }
                break;
            case TEXT_ALIGNMENT_GRAVITY:
            case TEXT_ALIGNMENT_TEXT_START:
            case TEXT_ALIGNMENT_TEXT_END:
            case TEXT_ALIGNMENT_CENTER:
            case TEXT_ALIGNMENT_VIEW_START:
            case TEXT_ALIGNMENT_VIEW_END:
                mResolvedTextAlignment = textAlignment;
                break;
            default:
                break;
        }
        mTextAlignmentResolved = true;
        return true;
    }

    /** AOSP View.resetResolvedTextAlignment. */
    public void resetResolvedTextAlignment() {
        mTextAlignmentResolved = false;
        mResolvedTextAlignment = TEXT_ALIGNMENT_GRAVITY;
    }

    /** AOSP View.isTextAlignmentInherited. */
    public boolean isTextAlignmentInherited() {
        return getRawTextAlignment() == TEXT_ALIGNMENT_INHERIT;
    }

    /** AOSP View.getTextDirection: the resolved text direction. */
    public int getTextDirection() {
        return mResolvedTextDirection;
    }

    /**
     * Ported from AOSP View.resolveTextDirection: an inherited direction
     * copies the parent's resolved value once the parent is resolved;
     * otherwise the platform default first-strong stands.
     */
    public boolean resolveTextDirection() {
        mTextDirectionResolved = false;
        mResolvedTextDirection = TEXT_DIRECTION_FIRST_STRONG;
        final int textDirection = getRawTextDirection();
        switch (textDirection) {
            case TEXT_DIRECTION_INHERIT:
                if (!canResolveTextDirection()) {
                    return false;
                }
                if (!mParent.isTextDirectionResolved()) {
                    return false;
                }
                int parentDirection = mParent.getTextDirection();
                switch (parentDirection) {
                    case TEXT_DIRECTION_FIRST_STRONG:
                    case TEXT_DIRECTION_ANY_RTL:
                    case TEXT_DIRECTION_LTR:
                    case TEXT_DIRECTION_RTL:
                    case TEXT_DIRECTION_LOCALE:
                    case TEXT_DIRECTION_FIRST_STRONG_LTR:
                    case TEXT_DIRECTION_FIRST_STRONG_RTL:
                        mResolvedTextDirection = parentDirection;
                        break;
                    default:
                        break;
                }
                break;
            case TEXT_DIRECTION_FIRST_STRONG:
            case TEXT_DIRECTION_ANY_RTL:
            case TEXT_DIRECTION_LTR:
            case TEXT_DIRECTION_RTL:
            case TEXT_DIRECTION_LOCALE:
            case TEXT_DIRECTION_FIRST_STRONG_LTR:
            case TEXT_DIRECTION_FIRST_STRONG_RTL:
                mResolvedTextDirection = textDirection;
                break;
            default:
                break;
        }
        mTextDirectionResolved = true;
        return true;
    }

    /** AOSP View.resetResolvedTextDirection. */
    public void resetResolvedTextDirection() {
        mTextDirectionResolved = false;
        mResolvedTextDirection = TEXT_DIRECTION_FIRST_STRONG;
    }

    /** AOSP View.isTextDirectionInherited. */
    public boolean isTextDirectionInherited() {
        return getRawTextDirection() == TEXT_DIRECTION_INHERIT;
    }

    /**
     * AOSP {@code View.getTooltipText}: the tooltip set by
     * {@link #setTooltipText(CharSequence)}, or null. The desktop window
     * shows no hover tooltips yet, so the value is state only.
     */
    public CharSequence getTooltipText() {
        return mTooltipText;
    }

    /** Ported from AOSP {@code View#getTop} field getter. */
    public final int getTop() {
        return mTop;
    }

    protected float getTopFadingEdgeStrength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getTopFadingEdgeStrength()F");
    }

    protected int getTopPaddingOffset() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getTopPaddingOffset()I");
    }

    public TouchDelegate getTouchDelegate() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getTouchDelegate()Landroid/view/TouchDelegate;");
    }

    public ArrayList<View> getTouchables() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getTouchables()Ljava/util/ArrayList;");
    }

    public float getTransitionAlpha() {
        // AOSP View.java: transitions alpha (transition/overlay path, default 1).
        return 1;
    }

    public String getTransitionName() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getTransitionName()Ljava/lang/String;");
    }

    /**
     * Ported from the same file (getTranslationX/Y/Z): direct RenderNode
     * reads.
     */
    public float getTranslationX() {
        return mRenderNode.getTranslationX();
    }

    public float getTranslationY() {
        return mRenderNode.getTranslationY();
    }

    public float getTranslationZ() {
        return mRenderNode.getTranslationZ();
    }

    /** AOSP View.sNextDrawingId: process-unique drawing ids. */
    private static final AtomicLong NEXT_DRAWING_ID = new AtomicLong(1);

    /** AOSP View.mUniqueDrawingId, assigned at construction. */
    private final long mUniqueDrawingId = NEXT_DRAWING_ID.getAndIncrement();

    /** AOSP View.getUniqueDrawingId: this view's stable drawing id. */
    public long getUniqueDrawingId() {
        return mUniqueDrawingId;
    }

    public int getVerticalFadingEdgeLength() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getVerticalFadingEdgeLength()I");
    }

    public int getVerticalScrollbarPosition() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getVerticalScrollbarPosition()I");
    }

    public Drawable getVerticalScrollbarThumbDrawable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getVerticalScrollbarThumbDrawable()Landroid/graphics/drawable/Drawable;");
    }

    public Drawable getVerticalScrollbarTrackDrawable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getVerticalScrollbarTrackDrawable()Landroid/graphics/drawable/Drawable;");
    }

    public int getVerticalScrollbarWidth() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getVerticalScrollbarWidth()I");
    }

    public ViewTranslationResponse getViewTranslationResponse() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getViewTranslationResponse()Landroid/view/translation/ViewTranslationResponse;");
    }

    /** AOSP View.getViewTreeObserver (View.java:27442-27450): the attach
     * info's observer when attached, else a lazily-created floating one. */
    private ViewTreeObserver mFloatingTreeObserver;

    public ViewTreeObserver getViewTreeObserver() {
        if (mAttachInfo != null) {
            return mAttachInfo.mTreeObserver;
        }
        if (mFloatingTreeObserver == null) {
            mFloatingTreeObserver = new ViewTreeObserver(mContext);
        }
        return mFloatingTreeObserver;
    }

    public int getVisibility() {
        // AOSP View.getVisibility (mViewFlags & VISIBILITY_MASK).
        return mVisibility;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (getWidth/getHeight): mRight-mLeft
     * and mBottom-mTop.
     */
    public final int getWidth() {
        return mRight - mLeft;
    }

    public final int getHeight() {
        return mBottom - mTop;
    }

    /** AOSP View.getWindowAttachCount: attach handshake bookkeeping. */
    protected int getWindowAttachCount() {
        return mWindowAttachCount;
    }

    public WindowId getWindowId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getWindowId()Landroid/view/WindowId;");
    }

    /** AOSP View.getWindowInsetsController: null until attached. */
    public WindowInsetsController getWindowInsetsController() {
        return mAttachInfo == null ? null
                : mAttachInfo.mViewRootImpl.getWindowInsetsController();
    }

    public int getWindowSystemUiVisibility() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->getWindowSystemUiVisibility()I");
    }

    public IBinder getWindowToken() {
        return mAttachInfo != null ? mAttachInfo.mWindowToken : null;
    }

    /** AOSP View.getWindowVisibility: an unattached view reports GONE. */
    public int getWindowVisibility() {
        return mAttachInfo != null ? mAttachInfo.mWindowVisibility : GONE;
    }

    /**
     * AOSP View.getWindowVisibleDisplayFrame: the attached window's visible
     * display rect. The desktop has no status/navigation-bar insets, so the
     * whole decor is visible; an unattached view has no window frame.
     */
    public void getWindowVisibleDisplayFrame(Rect arg0) {
        if (mAttachInfo == null || mAttachInfo.mRootView == null) {
            arg0.setEmpty();
            return;
        }
        mAttachInfo.mRootView.getGlobalVisibleRect(arg0);
    }

    /** AOSP View.getX: layout left plus horizontal translation. */
    public float getX() {
        return mLeft + getTranslationX();
    }

    /** AOSP View.getY: layout top plus vertical translation. */
    public float getY() {
        return mTop + getTranslationY();
    }

    /** AOSP View.getZ: base elevation plus translationZ. */
    public float getZ() {
        return getElevation() + getTranslationZ();
    }

    public boolean hasFocus() {
        // AOSP View.hasFocus: PFLAG_FOCUSED is this view's own focus bit;
        // ViewGroup widens it to "this group or a descendant".
        return mFocused;
    }

    /**
     * AOSP {@code View#hasFocusable()}: true when this view is visible and
     * enabled and can take focus, and no ancestor blocks focus for touch mode.
     * Modern targets resolve {@code sHasFocusableExcludeAutoFocusable} to
     * false, so the auto-focusable exclusion does not apply here.
     */
    public boolean hasFocusable() {
        return hasFocusable(true, false);
    }

    /**
     * AOSP {@code View#hasExplicitFocusable()}: as {@link #hasFocusable()},
     * but a view whose {@code getFocusable()} is {@link #FOCUSABLE_AUTO} never
     * counts.
     */
    public boolean hasExplicitFocusable() {
        return hasFocusable(false, true);
    }

    boolean hasFocusable(boolean allowAutoFocus, boolean dispatchExplicit) {
        // AOSP View.java hasFocusable(allowAutoFocus, dispatchExplicit): when
        // not focusable in touch mode, any ancestor that blocks touchscreen
        // focus stops the walk. (dispatchExplicit is unused on this leg;
        // ViewGroup overrides to dispatch it to descendants.)
        if (!isFocusableInTouchMode()) {
            for (ViewParent p = getParent(); p instanceof ViewGroup;
                    p = p.getParent()) {
                if (((ViewGroup) p).shouldBlockFocusForTouchscreen()) {
                    return false;
                }
            }
        }

        // Invisible, gone, or disabled views are never focusable.
        if (getVisibility() != VISIBLE || !isEnabled()) {
            return false;
        }

        // Only use the effective focusable value when allowed.
        return (allowAutoFocus || getFocusable() != FOCUSABLE_AUTO)
                && isFocusable();
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (hasNestedScrollingParent): true once a
     * nested scroll started and an ancestor accepted it.
     */
    public boolean hasNestedScrollingParent() {
        return mNestedScrollingParent != null;
    }

    public boolean hasOnClickListeners() {
        return mOnClickListener != null;
    }

    public boolean hasOnLongClickListeners() {
        return mOnLongClickListener != null;
    }

    public boolean hasOverlappingRendering() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->hasOverlappingRendering()Z");
    }

    public boolean hasPointerCapture() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->hasPointerCapture()Z");
    }

    /** AOSP View.hasTransientState: PFLAG3_HAS_TRANSIENT_STATE surrogate. */
    public boolean hasTransientState() {
        return mTransientStateCount > 0;
    }

    public boolean hasWindowFocus() {
        return mAttachInfo != null && mAttachInfo.mHasWindowFocus;
    }

    /** AOSP View.inflate delegates to the context's LayoutInflater. */
    public static View inflate(Context context, int resource, ViewGroup root) {
        return LayoutInflater.from(context).inflate(resource, root);
    }

    /**
     * Invalidate cluster ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (invalidate()/invalidate(Rect)/
     * invalidate(IIII)/invalidate(boolean)/invalidateInternal/isDirty).
     * Tracked up to observable state on an unattached view: the AOSP body
     * short-circuits (ghost views, skipInvalidate, mAttachInfo-null) and
     * marks PFLAG_DIRTY - our surrogate marks an mDirty boolean (isDirty
     * key {@code View;.mDirty}). The parent-damage propagation leg
     * (AttachInfo + invalidateChild) lands with the wm/draw ports, and
     * scroll offsets stand in as 0 (mScroll untracked).
     */
    protected boolean mDirty;

    public void invalidate() {
        invalidate(true);
    }

    public void invalidate(Rect arg0) {
        invalidateInternal(arg0.left, arg0.top, arg0.right, arg0.bottom, true, false);
    }

    public void invalidate(int arg0, int arg1, int arg2, int arg3) {
        invalidateInternal(arg0, arg1, arg2, arg3, true, false);
    }

    void invalidate(boolean arg0) {
        invalidateInternal(0, 0, mRight - mLeft, mBottom - mTop, arg0, true);
    }

    private void invalidateInternal(int l, int t, int r, int b,
            boolean invalidateCache, boolean fullInvalidate) {
        mDirty = true;
        if (mParent != null) {
            mParent.onDescendantInvalidated(this, this);
        }
    }

    public void invalidateDrawable(Drawable arg0) {
        invalidate();
    }

    public void invalidateOutline() {
        // AOSP View.invalidateOutline: rebuild the outline from the provider,
        // then invalidate. The shell's RenderNode carries no outline yet, so
        // the rebuild is a no-op and the invalidation is the whole effect;
        // androidx Compose calls this from OutlineResolver.updateOutlineResolver
        // after replacing the provider.
        invalidate();
    }

    public boolean isAccessibilityDataSensitive() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isAccessibilityDataSensitive()Z");
    }

    public boolean isAccessibilityFocused() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isAccessibilityFocused()Z");
    }

    public boolean isAccessibilityHeading() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isAccessibilityHeading()Z");
    }

    public boolean isActivated() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isActivated()Z");
    }

    /**
     * AOSP View.java:14146-14148 — attach state is exactly the ViewRootImpl's
     * {@link AttachInfo} reference (null until the window attaches this view
     * tree). Package-private so only framework classes flip it.
     */
    AttachInfo mAttachInfo;

    /**
     * AOSP View.AttachInfo: window-scoped state shared by every view in one
     * attached tree. The shell carries the members the desktop pipeline
     * reads — handler, tree observer, root view, window token, focus and
     * visibility — and omits the display-list/threaded-renderer members.
     */
    static final class AttachInfo {

        final ViewRootImpl mViewRootImpl;
        final ViewTreeObserver mTreeObserver;
        final Handler mHandler;
        final Display mDisplay;

        View mRootView;
        IBinder mWindowToken;
        boolean mHasWindowFocus;
        boolean mInEditMode;
        // AOSP AttachInfo.mDebugLayout: layout-bounds overlay requested by
        // the system; the shell never enables it.
        boolean mDebugLayout;
        int mWindowVisibility = VISIBLE;
        long mDrawingTime;

        AttachInfo(ViewRootImpl viewRootImpl, ViewTreeObserver treeObserver,
                Display display) {
            mViewRootImpl = viewRootImpl;
            mTreeObserver = treeObserver;
            mHandler = new Handler(Looper.getMainLooper());
            mDisplay = display;
        }
    }

    /** AOSP View.mWindowAttachCount (attach/detach bookkeeping). */
    private int mWindowAttachCount;

    /** AOSP View.mFocused flag (single-focused-view model). */
    private boolean mFocused;

    /** AOSP PFLAG_HAS_BOUNDS: set once a layout assigns a nonzero frame. */
    private boolean mHasBounds;

    /** AOSP PFLAG_HAS_BOUNDS test used by ViewGroup key dispatch. */
    boolean hasBounds() {
        return mHasBounds;
    }

    /** AOSP PFLAG_HOVERED, staged as a plain boolean. */
    private boolean mHovered;

    /** AOSP View.mViewFlags reduced to the input/click state the shell
     *  tracks (visibility lives in mVisibility below). */
    private boolean mEnabled = true;
    private boolean mClickable;
    private boolean mLongClickable;
    private boolean mPressed;
    private boolean mSelected;
    private int mFocusable;
    /** AOSP FOCUSABLE_IN_TOUCH_MODE, independent of plain focusability. */
    private boolean mFocusableInTouchMode;
    /** AOSP View.DUPLICATE_PARENT_STATE (0x00400000), as a plain boolean. */
    private boolean mDuplicateParentState;
    /** AOSP PFLAG2_ACCESSIBILITY_LIVE_REGION_*, as a plain int. */
    private int mAccessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_NONE;
    /** AOSP View.mAccessibilityDelegate (AccessibilityDelegate staging). */
    private AccessibilityDelegate mAccessibilityDelegate;
    /** AOSP PFLAG_SCROLL_CONTAINER, staged as a plain boolean. */
    private boolean mScrollContainer;
    /** AOSP mOverScrollMode; default OVER_SCROLL_IF_CONTENT_SCROLLS. */
    private int mOverScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS;
    /** AOSP mPreferredFrameRate; default REQUESTED_FRAME_RATE_CATEGORY_DEFAULT. */
    private float mPreferredFrameRate;
    /** AOSP mImportantForAutofill; default AUTO. */
    private int mImportantForAutofill = IMPORTANT_FOR_AUTOFILL_AUTO;
    /** AOSP View.mAutofillHints (staged; no AutofillManager reads it). */
    private String[] mAutofillHints;

    private OnClickListener mOnClickListener;
    private OnApplyWindowInsetsListener mOnApplyWindowInsetsListener;
    private WindowInsetsAnimation.Callback mWindowInsetsAnimationCallback;
    private OnLongClickListener mOnLongClickListener;
    private OnCreateContextMenuListener mOnCreateContextMenuListener;
    private OnTouchListener mOnTouchListener;
    private OnKeyListener mOnKeyListener;
    private OnFocusChangeListener mOnFocusChangeListener;
    private OnHoverListener mOnHoverListener;
    private OnGenericMotionListener mOnGenericMotionListener;

    /**
     * AOSP View.dispatchAttachedToWindow: record the attach info, notify
     * listeners, then run onAttachedToWindow. ViewGroup overrides to walk
     * its children first.
     */
    void dispatchAttachedToWindow(AttachInfo info, int visibility) {
        mAttachInfo = info;
        mWindowAttachCount++;
        if (mOnAttachStateChangeListeners != null) {
            for (OnAttachStateChangeListener listener
                    : mOnAttachStateChangeListeners) {
                listener.onViewAttachedToWindow(this);
            }
        }
        onAttachedToWindow();
        if (visibility != VISIBLE) {
            dispatchWindowVisibilityChanged(visibility);
        }
        // AOSP marks drawable state dirty on attach and evaluates it after
        // the attach callbacks; this also selects the initial animator state.
        refreshDrawableState();
    }

    /**
     * AOSP View.dispatchDetachedFromWindow: run onDetachedFromWindow, notify
     * listeners, then drop the attach info.
     */
    void dispatchDetachedFromWindow() {
        onDetachedFromWindow();
        if (mOnAttachStateChangeListeners != null) {
            for (OnAttachStateChangeListener listener
                    : mOnAttachStateChangeListeners) {
                listener.onViewDetachedFromWindow(this);
            }
        }
        mAttachInfo = null;
        mWindowAttachCount--;
    }

    public boolean isAttachedToWindow() {
        return mAttachInfo != null;
    }

    public boolean isAutoHandwritingEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isAutoHandwritingEnabled()Z");
    }

    public boolean isClickable() {
        return mClickable;
    }

    public final boolean isContentSensitive() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isContentSensitive()Z");
    }

    public boolean isContextClickable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isContextClickable()Z");
    }

    public boolean isCredential() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isCredential()Z");
    }

    /** Ported from AOSP {@code View#isDirty} (PFLAG_DIRTY surrogate). */
    public boolean isDirty() {
        return mDirty;
    }

    /**
     * Host-driver seam (no SDK counterpart): reads and clears the dirty
     * surrogate, the way ViewRootImpl clears PFLAG_DIRTY at the start of a
     * traversal. A render loop calls this once per frame.
     */
    public boolean tartineConsumeDirty() {
        boolean dirty = mDirty;
        mDirty = false;
        return dirty;
    }

    public boolean isDrawingCacheEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isDrawingCacheEnabled()Z");
    }

    public boolean isDuplicateParentStateEnabled() {
        return mDuplicateParentState;
    }

    public boolean isEnabled() {
        return mEnabled;
    }

    public final boolean isFocusable() {
        return mFocusable == FOCUSABLE;
    }

    public final boolean isFocusableInTouchMode() {
        return mFocusableInTouchMode;
    }

    public boolean isFocused() {
        return mFocused;
    }

    public final boolean isFocusedByDefault() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isFocusedByDefault()Z");
    }

    public boolean isForceDarkAllowed() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isForceDarkAllowed()Z");
    }

    public boolean isHandwritingDelegate() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isHandwritingDelegate()Z");
    }

    /** AOSP isHapticFeedbackEnabled: false without a vibrator (desktop). */
    public boolean isHapticFeedbackEnabled() {
        return false;
    }

    public boolean isHardwareAccelerated() {
        return false;
    }

    public boolean isHorizontalFadingEdgeEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isHorizontalFadingEdgeEnabled()Z");
    }

    public boolean isHorizontalScrollBarEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isHorizontalScrollBarEnabled()Z");
    }

    public boolean isHovered() {
        // AOSP View.isHovered: PFLAG_HOVERED, staged as a plain boolean.
        return mHovered;
    }

    public boolean isImportantForAccessibility() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isImportantForAccessibility()Z");
    }

    public final boolean isImportantForAutofill() {
        // AOSP View.java:isImportantForAutofill: an excluding ancestor wins,
        // then the explicit YES/NO modes; AUTO falls back to the heuristics
        // (an app resource id or autofill hints). Deviation: the platform
        // also verifies the id resolves to an app resource; the shell keeps
        // the id-shape check only.
        ViewParent parent = mParent;
        while (parent instanceof View) {
            final int parentImportance =
                    ((View) parent).getImportantForAutofill();
            if (parentImportance == IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                    || parentImportance
                            == IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS) {
                return false;
            }
            parent = parent.getParent();
        }

        final int importance = getImportantForAutofill();
        if (importance == IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS
                || importance == IMPORTANT_FOR_AUTOFILL_YES) {
            return true;
        }
        if (importance == IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                || importance == IMPORTANT_FOR_AUTOFILL_NO) {
            return false;
        }

        // AUTO heuristics.
        if (mID != NO_ID && !isViewIdGenerated(mID)) {
            return true;
        }
        return getAutofillHints() != null;
    }

    /** AOSP View.isViewIdGenerated: an id minted by View.generateViewId(). */
    private static boolean isViewIdGenerated(int id) {
        return (id & 0xFF000000) == 0 && (id & 0x00FFFFFF) != 0;
    }

    public final boolean isImportantForContentCapture() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isImportantForContentCapture()Z");
    }

    public boolean isInEditMode() {
        // AOSP View.java:isInEditMode reads AttachInfo.mInEditMode; a view
        // that is not attached (and the shell's AttachInfo has no edit-mode
        // flag) is not in edit mode.
        return mAttachInfo != null && mAttachInfo.mInEditMode;
    }

    /** AOSP isInLayout: true only during a ViewRootImpl layout pass. */
    public boolean isInLayout() {
        return false;
    }

    public boolean isInTouchMode() {
        // AOSP frameworks-base core/java/android/view/View.java#isInTouchMode:
        // true while a touch is down; no input exists headless → false
        // (matches the interpreter's headless builtin).
        return false;
    }

    public final boolean isKeyboardNavigationCluster() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isKeyboardNavigationCluster()Z");
    }

    /** AOSP isLaidOut: PFLAG3_IS_LAID_OUT, set after the first layout. */
    public boolean isLaidOut() {
        return mLaidOut;
    }

    public boolean isLayoutDirectionResolved() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isLayoutDirectionResolved()Z");
    }

    public boolean isLayoutRequested() {
        return mLayoutRequested;
    }

    public boolean isLongClickable() {
        return mLongClickable;
    }

    public boolean isNestedScrollingEnabled() {
        return mNestedScrollingEnabled;
    }

    public boolean isOpaque() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isOpaque()Z");
    }

    protected boolean isPaddingOffsetRequired() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isPaddingOffsetRequired()Z");
    }

    public boolean isPaddingRelative() {
        return mUserPaddingStart != UNDEFINED_PADDING
                || mUserPaddingEnd != UNDEFINED_PADDING;
    }

    public boolean isPivotSet() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isPivotSet()Z");
    }

    public final boolean isPreferKeepClear() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isPreferKeepClear()Z");
    }

    public boolean isPressed() {
        return mPressed;
    }

    private boolean mSaveEnabled = true;
    private boolean mSaveFromParentEnabled = true;

    public boolean isSaveEnabled() {
        return mSaveEnabled;
    }

    public boolean isSaveFromParentEnabled() {
        return mSaveFromParentEnabled;
    }

    public boolean isScreenReaderFocusable() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isScreenReaderFocusable()Z");
    }

    public boolean isScrollContainer() {
        // AOSP View.java:isScrollContainer reads PFLAG_SCROLL_CONTAINER;
        // the shell stages that bit as a plain boolean.
        return mScrollContainer;
    }

    public boolean isScrollbarFadingEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isScrollbarFadingEnabled()Z");
    }

    public boolean isSelected() {
        return mSelected;
    }

    public final boolean isShowingLayoutBounds() {
        // AOSP View.isShowingLayoutBounds: the attach-info debug-layout flag.
        return mAttachInfo != null && mAttachInfo.mDebugLayout;
    }

    public boolean isShown() {
        View current = this;
        while (current != null) {
            if (current.getVisibility() != VISIBLE) {
                return false;
            }
            ViewParent parent = current.mParent;
            current = parent instanceof View view ? view : null;
        }
        return true;
    }

    public boolean isSoundEffectsEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isSoundEffectsEnabled()Z");
    }

    public final boolean isTemporarilyDetached() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isTemporarilyDetached()Z");
    }

    /** AOSP View.isTextAlignmentResolved. */
    public boolean isTextAlignmentResolved() {
        return mTextAlignmentResolved;
    }

    /** AOSP View.isTextDirectionResolved. */
    public boolean isTextDirectionResolved() {
        return mTextDirectionResolved;
    }

    public boolean isVerticalFadingEdgeEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isVerticalFadingEdgeEnabled()Z");
    }

    public boolean isVerticalScrollBarEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isVerticalScrollBarEnabled()Z");
    }

    public boolean isVisibleToUserForAutofill(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->isVisibleToUserForAutofill(I)Z");
    }

    public void jumpDrawablesToCurrentState() {
        if (mBackground != null) {
            mBackground.jumpToCurrentState();
        }
        if (mStateListAnimator != null) {
            mStateListAnimator.jumpToCurrentState();
        }
    }

    public View keyboardNavigationClusterSearch(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->keyboardNavigationClusterSearch(Landroid/view/View;I)Landroid/view/View;");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (layout): bounds + onLayout callback
     * flow. Omitted legs (documented deviations from the AOSP body):
     * the measure-pending re-measure arm (mPrivateFlags3 not tracked yet),
     * optical-layout arm (default LAYOUT_MODE_UNSPECIFIED never takes it),
     * tracing, round-scrollbar, OnLayoutChangeListener notification,
     * focus-transfer and autofill/content-capture notification.
     */
    public void layout(int arg0, int arg1, int arg2, int arg3) {
        int oldL = mLeft;
        int oldT = mTop;
        int oldB = mBottom;
        int oldR = mRight;

        boolean changed = setFrame(arg0, arg1, arg2, arg3);

        if (changed || mLayoutRequired) {
            onLayout(changed, arg0, arg1, arg2, arg3);
            mLayoutRequired = false;
        }
        // AOSP sets PFLAG3_IS_LAID_OUT here; the shell tracks the same
        // bit as a plain boolean (read by isLaidOut).
        mLaidOut = true;

        // AOSP consumes PFLAG_FORCE_LAYOUT in layout, not measure. Keeping it
        // through measurement lets layout clear requests raised by descendants
        // after their own measure returned but while an ancestor was measuring.
        mLayoutRequested = false;
        // The focus-transfer block is untracked-flag territory.
    }

    /**
     * Ported from the same file (setFrame): bounds-diff assignment pushing
     * into the RenderNode, plus sizeChange when the size differs. Omitted
     * legs: invalidate runs (invalidation machinery unported), ghost
     * views, accessibility subtree notification.
     */
    protected boolean setFrame(int arg0, int arg1, int arg2, int arg3) {
        boolean changed = false;

        if (mLeft != arg0 || mRight != arg2 || mTop != arg1 || mBottom != arg3) {
            changed = true;

            int oldWidth = mRight - mLeft;
            int oldHeight = mBottom - mTop;
            int newWidth = arg2 - arg0;
            int newHeight = arg3 - arg1;
            boolean sizeChanged = (newWidth != oldWidth) || (newHeight != oldHeight);

            mLeft = arg0;
            mTop = arg1;
            mRight = arg2;
            mBottom = arg3;
            mRenderNode.setLeftTopRightBottom(mLeft, mTop, mRight, mBottom);
            // AOSP View.setFrame sets PFLAG_HAS_BOUNDS on a real assignment;
            // key dispatch only visits focused branches that were laid out.
            mHasBounds = true;

            if (sizeChanged) {
                sizeChange(newWidth, newHeight, oldWidth, oldHeight);
            }
        }
        return changed;
    }

    /**
     * Ported from AOSP View.measure with two shell deviations: the
     * PFLAG_MEASURED_DIMENSION_SET contract is enforced leniently (an
     * override that forgets setMeasuredDimension falls back to the default
     * size instead of throwing), and the optical-bounds/skip-measure arms
     * are absent because their models are not carried.
     */
    public final void measure(int arg0, int arg1) {
        boolean forceLayout = mLayoutRequested
                || arg0 != mOldWidthMeasureSpec
                || arg1 != mOldHeightMeasureSpec;
        if (forceLayout) {
            mPrivateFlags &= ~PFLAG_MEASURED_DIMENSION_SET;
            // AOSP resolves relative layout params before onMeasure.
            // ConstraintLayout maps its start/end anchors and margins to the
            // physical left/right fields in this callback.
            if (mLayoutParams != null) {
                mLayoutParams.resolveLayoutDirection(getLayoutDirection());
            }
            // AOSP resolveRtlPropertiesIfNeeded: resolve inherited text
            // direction/alignment and relative padding once the parent chain
            // is resolved.
            resolveTextDirection();
            resolveTextAlignment();
            resolvePadding();
            onMeasure(arg0, arg1);
            if ((mPrivateFlags & PFLAG_MEASURED_DIMENSION_SET)
                    != PFLAG_MEASURED_DIMENSION_SET) {
                setMeasuredDimension(
                        getDefaultSize(getSuggestedMinimumWidth(), arg0),
                        getDefaultSize(getSuggestedMinimumHeight(), arg1));
            }
            mOldWidthMeasureSpec = arg0;
            mOldHeightMeasureSpec = arg1;
            mLayoutRequired = true;
        }
    }

    /**
     * AOSP View.mergeDrawableStates: appends a subclass's extra states to the
     * tail of the base state array.
     */
    protected static int[] mergeDrawableStates(int[] arg0, int[] arg1) {
        int i = arg0.length - 1;
        while (i >= 0 && arg0[i] == 0) {
            i--;
        }
        for (int state : arg1) {
            arg0[++i] = state;
        }
        return arg0;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (offsetLeftAndRight): shift the
     * position both on the node and in the view's own bounds, then dirty the
     * view. Deviations: the AOSP attach-info visibility bookkeeping and the
     * background/foreground bounds sync (no Drawable bounds port) collapse
     * into invalidate() on an attached view.
     */
    public void offsetLeftAndRight(int arg0) {
        if (arg0 == 0) {
            return;
        }
        mLeft += arg0;
        mRight += arg0;
        mRenderNode.offsetLeftAndRight(arg0);
        invalidate();
    }

    /** Ported from the same file (offsetTopAndBottom); see the left twin. */
    public void offsetTopAndBottom(int arg0) {
        if (arg0 == 0) {
            return;
        }
        mTop += arg0;
        mBottom += arg0;
        mRenderNode.offsetTopAndBottom(arg0);
        invalidate();
    }

    /** AOSP View.onAnimationEnd default: subclasses may observe completion. */
    protected void onAnimationEnd() {
    }

    /** AOSP View.onAnimationStart default: subclasses may observe the start. */
    protected void onAnimationStart() {
    }

    public WindowInsets onApplyWindowInsets(WindowInsets arg0) {
        if (mOnApplyWindowInsetsListener != null) {
            return mOnApplyWindowInsetsListener.onApplyWindowInsets(this, arg0);
        }
        return arg0;
    }

    protected void onAttachedToWindow() {
        // AOSP frameworks-base core/java/android/view/View.java:22503+
        // onAttachedToWindow: transparent-region request, drawable jump,
        // AccessibilityNodeIdManager registration, outline rebuild — none
        // have shell counterparts (no accessibility registry, the shell
        // tracks attachment through mAttachInfo alone, set by the driver
        // at setContentView parity). Matches the interpreter's mAttached
        // mark builtin.
    }

    public void onCancelPendingInputEvents() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onCancelPendingInputEvents()V");
    }

    public boolean onCapturedPointerEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onCapturedPointerEvent(Landroid/view/MotionEvent;)Z");
    }

    public boolean onCheckIsTextEditor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onCheckIsTextEditor()Z");
    }

    /** AOSP View.onConfigurationChanged default: subclasses opt in. */
    protected void onConfigurationChanged(Configuration arg0) {
    }

    protected void onCreateContextMenu(ContextMenu arg0) {
    }

    /**
     * AOSP View.onCreateDrawableState: builds the state list every view
     * publishes to its background and selector drawables; subclasses append
     * their own states through {@link #mergeDrawableStates}.
     */
    protected int[] onCreateDrawableState(int arg0) {
        // AOSP View.java:26278: a duplicate-parent-state view takes its
        // parent's state instead of building its own.
        if (mDuplicateParentState && mParent instanceof View) {
            return ((View) mParent).onCreateDrawableState(arg0);
        }
        int[] state = new int[arg0 + 5];
        int count = 0;
        if (isEnabled()) {
            state[count++] = StateSet.STATE_ENABLED;
        }
        if (isFocused()) {
            state[count++] = StateSet.STATE_FOCUSED;
        }
        if (isHovered()) {
            state[count++] = StateSet.STATE_HOVERED;
        }
        if (isSelected()) {
            state[count++] = StateSet.STATE_SELECTED;
        }
        if (isPressed()) {
            state[count++] = StateSet.STATE_PRESSED;
        }
        if (arg0 > 0) {
            // AOSP: extraSpace slots ride after the active states so
            // subclasses can mergeDrawableStates into the tail.
            int[] full = new int[count + arg0];
            System.arraycopy(state, 0, full, 0, count);
            return full;
        }
        return count == 0 ? StateSet.WILD_CARD
                : StateSet.trimStateSet(state, count);
    }

    /** AOSP View.onCreateInputConnection: non-text views have none. */
    public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        return null;
    }

    public void onCreateViewTranslationRequest(int[] arg0, Consumer<ViewTranslationRequest> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onCreateViewTranslationRequest([ILjava/util/function/Consumer;)V");
    }

    public void onCreateVirtualViewTranslationRequests(long[] arg0, int[] arg1, Consumer<ViewTranslationRequest> arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onCreateVirtualViewTranslationRequests([J[ILjava/util/function/Consumer;)V");
    }

    protected void onDetachedFromWindow() {
        // AOSP View.onDetachedFromWindow: clears pressed state and stops
        // animations; the shell tracks only the pressed flag.
        setPressed(false);
    }

    protected void onDisplayHint(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onDisplayHint(I)V");
    }

    public boolean onDragEvent(DragEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onDragEvent(Landroid/view/DragEvent;)Z");
    }

    protected void onDraw(Canvas arg0) {
        // AOSP View.java:22474: default View draws nothing here; subclasses
        // override (guest overrides dispatch through the interpreter).
    }

    public void onDrawForeground(Canvas arg0) {
        // AOSP View.onDrawForeground: onDrawScrollIndicators/onDrawScrollBars
        // are inert (no scroll-bar model), then the foreground, if any, is
        // placed by gravity and drawn on top of the content.
        final Drawable foreground = mForegroundInfo != null
                ? mForegroundInfo.mDrawable : null;
        if (foreground != null) {
            if (mForegroundInfo.mBoundsChanged) {
                mForegroundInfo.mBoundsChanged = false;
                final Rect selfBounds = mForegroundInfo.mSelfBounds;
                final Rect overlayBounds = mForegroundInfo.mOverlayBounds;
                if (mForegroundInfo.mInsidePadding) {
                    selfBounds.set(0, 0, getWidth(), getHeight());
                } else {
                    selfBounds.set(getPaddingLeft(), getPaddingTop(),
                            getWidth() - getPaddingRight(),
                            getHeight() - getPaddingBottom());
                }
                Gravity.apply(mForegroundInfo.mGravity,
                        foreground.getIntrinsicWidth(),
                        foreground.getIntrinsicHeight(), selfBounds,
                        overlayBounds, getLayoutDirection());
                foreground.setBounds(overlayBounds);
            }
            foreground.draw(arg0);
        }
    }

    protected final void onDrawScrollBars(Canvas arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onDrawScrollBars(Landroid/graphics/Canvas;)V");
    }

    public boolean onFilterTouchEventForSecurity(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onFilterTouchEventForSecurity(Landroid/view/MotionEvent;)Z");
    }

    protected void onFinishInflate() {
        // AOSP View.onFinishInflate is empty; subclasses that override it
        // run through the guest translator when the inflater calls this.
    }

    public void onFinishTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onFinishTemporaryDetach()V");
    }

    protected void onFocusChanged(boolean arg0, int arg1, Rect arg2) {
    }

    public boolean onGenericMotionEvent(MotionEvent arg0) {
        return false;
    }

    public void onHoverChanged(boolean arg0) {
    }

    public boolean onHoverEvent(MotionEvent arg0) {
        // AOSP View.onHoverEvent (minus the accessibility hover-event and
        // scrollbar legs, both unmodelled): a hoverable or already-hovered
        // view flips its hovered state on ENTER/EXIT, then hands the event
        // to onGenericMotionEvent for legacy hover handlers.
        if (isHoverable() || isHovered()) {
            final int action = arg0.getActionMasked();
            if (action == MotionEvent.ACTION_HOVER_ENTER) {
                setHovered(true);
            } else if (action == MotionEvent.ACTION_HOVER_EXIT) {
                setHovered(false);
            }
            onGenericMotionEvent(arg0);
            return true;
        }
        return false;
    }

    /** AOSP View.isHoverable: disabled views never hover; context-clickable
     * is not modelled on the shell yet. */
    private boolean isHoverable() {
        return mEnabled && (mClickable || mLongClickable);
    }

    public void onInitializeAccessibilityEvent(AccessibilityEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onInitializeAccessibilityEvent(Landroid/view/accessibility/AccessibilityEvent;)V");
    }

    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onInitializeAccessibilityNodeInfo(Landroid/view/accessibility/AccessibilityNodeInfo;)V");
    }

    public boolean onKeyDown(int arg0, KeyEvent arg1) {
        if (arg0 == KeyEvent.KEYCODE_DPAD_CENTER
                || arg0 == KeyEvent.KEYCODE_ENTER
                || arg0 == KeyEvent.KEYCODE_SPACE) {
            return mClickable && performClick();
        }
        return false;
    }

    public boolean onKeyLongPress(int arg0, KeyEvent arg1) {
        return false;
    }

    public boolean onKeyMultiple(int arg0, int arg1, KeyEvent arg2) {
        return false;
    }

    public boolean onKeyPreIme(int arg0, KeyEvent arg1) {
        return false;
    }

    public boolean onKeyShortcut(int arg0, KeyEvent arg1) {
        return false;
    }

    public boolean onKeyUp(int arg0, KeyEvent arg1) {
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (onLayout): empty on device; View
     * subclasses with children override. A translated guest subclass is a
     * real JVM subclass, so this mirror-body callback reaches its override
     * through ordinary virtual dispatch (pinned by
     * TranslatedVmTest.guestViewOverridesAreReachableFromFrameworkDispatch).
     */
    protected void onLayout(boolean arg0, int arg1, int arg2, int arg3, int arg4) {
    }

    protected void onMeasure(int arg0, int arg1) {
        setMeasuredDimension(
                getDefaultSize(getSuggestedMinimumWidth(), arg0),
                getDefaultSize(getSuggestedMinimumHeight(), arg1));
    }

    protected void onOverScrolled(int arg0, int arg1, boolean arg2, boolean arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onOverScrolled(IIZZ)V");
    }

    public void onPointerCaptureChange(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onPointerCaptureChange(Z)V");
    }

    public void onPopulateAccessibilityEvent(AccessibilityEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onPopulateAccessibilityEvent(Landroid/view/accessibility/AccessibilityEvent;)V");
    }

    public void onProvideAutofillStructure(ViewStructure arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onProvideAutofillStructure(Landroid/view/ViewStructure;I)V");
    }

    public void onProvideAutofillVirtualStructure(ViewStructure arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onProvideAutofillVirtualStructure(Landroid/view/ViewStructure;I)V");
    }

    public void onProvideContentCaptureStructure(ViewStructure arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onProvideContentCaptureStructure(Landroid/view/ViewStructure;I)V");
    }

    public void onProvideStructure(ViewStructure arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onProvideStructure(Landroid/view/ViewStructure;)V");
    }

    public void onProvideVirtualStructure(ViewStructure arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onProvideVirtualStructure(Landroid/view/ViewStructure;)V");
    }

    public ContentInfo onReceiveContent(ContentInfo arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onReceiveContent(Landroid/view/ContentInfo;)Landroid/view/ContentInfo;");
    }

    /** AOSP View.onResolvePointerIcon: the explicitly assigned icon. */
    public PointerIcon onResolvePointerIcon(MotionEvent event, int pointerIndex) {
        return mPointerIcon;
    }

    /** AOSP View.onRestoreInstanceState: the base view has no extra state. */
    protected void onRestoreInstanceState(Parcelable state) {
    }

    /**
     * Ported from AOSP View.onRtlPropertiesChanged: an empty hook that
     * subclasses override after a layout-direction or resolved text
     * direction/alignment change.
     */
    public void onRtlPropertiesChanged(int arg0) {
    }

    /**
     * AOSP's base implementation returns a non-null empty parent state. A
     * Bundle supplies that sentinel here; guest subclasses wrap it in their
     * own SavedState exactly as they wrap BaseSavedState.EMPTY_STATE.
     */
    protected Parcelable onSaveInstanceState() {
        return new Bundle();
    }

    public void onScreenStateChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onScreenStateChanged(I)V");
    }

    public void onScrollCaptureSearch(Rect arg0, Point arg1, Consumer<ScrollCaptureTarget> arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onScrollCaptureSearch(Landroid/graphics/Rect;Landroid/graphics/Point;Ljava/util/function/Consumer;)V");
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#onScrollChanged: a
     * no-op hook that subclasses override to react to a scroll.
     */
    protected void onScrollChanged(int arg0, int arg1, int arg2, int arg3) {
    }

    protected boolean onSetAlpha(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onSetAlpha(I)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (onSizeChanged): empty hook on
     * device; subclasses size themselves here.
     */
    protected void onSizeChanged(int arg0, int arg1, int arg2, int arg3) {
    }

    /**
     * Ported from the same file (sizeChange): calls the onSizeChanged hook and
     * invalidates drawable bounds so they follow the new view size on the next
     * draw. Omitted legs: frame-rate bookkeeping, size-change listeners.
     */
    private void sizeChange(int newWidth, int newHeight, int oldWidth, int oldHeight) {
        onSizeChanged(newWidth, newHeight, oldWidth, oldHeight);
        if (mBackground != null) {
            mBackgroundSizeChanged = true;
        }
        if (mForegroundInfo != null) {
            mForegroundInfo.mBoundsChanged = true;
        }
    }

    public void onStartTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onStartTemporaryDetach()V");
    }

    public boolean onTouchEvent(MotionEvent arg0) {
        final int action = arg0.getActionMasked();
        if (!mEnabled) {
            return mClickable || mLongClickable;
        }
        if (action == MotionEvent.ACTION_DOWN) {
            if (mClickable || mLongClickable) {
                setPressed(true);
                return true;
            }
            return false;
        }
        if (action == MotionEvent.ACTION_UP) {
            if (mPressed) {
                setPressed(false);
                // AOSP View.onTouchEvent ACTION_UP: the tap that takes touch
                // focus does not also perform the view's click action.
                boolean focusTaken = false;
                if (isFocusable() && isFocusableInTouchMode() && !isFocused()) {
                    focusTaken = requestFocus();
                }
                if (mClickable && !focusTaken) {
                    performClick();
                }
                return true;
            }
            return false;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            if (mPressed) {
                setPressed(false);
                return true;
            }
            return false;
        }
        return mClickable;
    }

    public boolean onTrackballEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onTrackballEvent(Landroid/view/MotionEvent;)Z");
    }

    public void onViewTranslationResponse(ViewTranslationResponse arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onViewTranslationResponse(Landroid/view/translation/ViewTranslationResponse;)V");
    }

    public void onVirtualViewTranslationResponses(LongSparseArray<ViewTranslationResponse> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onVirtualViewTranslationResponses(Landroid/util/LongSparseArray;)V");
    }

    public void onVisibilityAggregated(boolean arg0) {
        // AOSP View.onVisibilityAggregated: base view has no aggregated
        // visibility work; subclasses override.
    }

    protected void onVisibilityChanged(View arg0, int arg1) {
    }

    public void onWindowFocusChanged(boolean arg0) {
    }

    public void onWindowSystemUiVisibilityChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->onWindowSystemUiVisibilityChanged(I)V");
    }

    protected void onWindowVisibilityChanged(int arg0) {
    }

    protected boolean overScrollBy(int arg0, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6, int arg7, boolean arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->overScrollBy(IIIIIIIIZ)Z");
    }

    public boolean performAccessibilityAction(int arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->performAccessibilityAction(ILandroid/os/Bundle;)Z");
    }

    public boolean performClick() {
        if (mOnClickListener != null) {
            mOnClickListener.onClick(this);
            return true;
        }
        return false;
    }

    public boolean performContextClick() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->performContextClick()Z");
    }

    public boolean performContextClick(float arg0, float arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->performContextClick(FF)Z");
    }

    /**
     * AOSP View.performHapticFeedback: asks the window for a vibration cue.
     * A desktop window has no vibrator, so the cue is not performed and the
     * call reports false, exactly like a device without haptics.
     */
    public boolean performHapticFeedback(int arg0) {
        return performHapticFeedback(arg0, 0);
    }

    public boolean performHapticFeedback(int arg0, int arg1) {
        return false;
    }

    public boolean performLongClick() {
        return performLongClick(0f, 0f);
    }

    public boolean performLongClick(float arg0, float arg1) {
        if (mOnLongClickListener != null) {
            return mOnLongClickListener.onLongClick(this);
        }
        return showContextMenu(arg0, arg1);
    }

    public ContentInfo performReceiveContent(ContentInfo arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->performReceiveContent(Landroid/view/ContentInfo;)Landroid/view/ContentInfo;");
    }

    /**
     * AOSP View.playSoundEffect: asks the audio service for a UI cue. The
     * desktop shell plays the cue through {@link tartine.fw.UiSounds}, which
     * synthesizes the system sound pack's effects on the host audio output
     * (and stays silent when the host has no audio device).
     */
    public void playSoundEffect(int arg0) {
        tartine.fw.UiSounds.play(arg0);
    }

    /**
     * AOSP View.post: attached views post through the AttachInfo handler.
     * The shell's Handler delivers inline (see Handler.java), and a view
     * posted to before attach runs inline too instead of waiting in a
     * run queue.
     */
    public boolean post(Runnable action) {
        AttachInfo attachInfo = mAttachInfo;
        if (attachInfo != null) {
            return attachInfo.mHandler.post(action);
        }
        action.run();
        return true;
    }

    /** AOSP View.postDelayed: AttachInfo handler, inline in the shell. */
    public boolean postDelayed(Runnable action, long delayMillis) {
        AttachInfo attachInfo = mAttachInfo;
        if (attachInfo != null) {
            return attachInfo.mHandler.postDelayed(action, delayMillis);
        }
        action.run();
        return true;
    }

    public void postInvalidate() {
        // AOSP posts a no-arg invalidate to the UI handler; delivery is
        // inline in the shell, so invalidate directly.
        invalidate();
    }

    public void postInvalidate(int left, int top, int right, int bottom) {
        invalidate(left, top, right, bottom);
    }

    public void postInvalidateDelayed(long arg0) {
        invalidate();
    }

    public void postInvalidateDelayed(long arg0, int arg1, int arg2, int arg3, int arg4) {
        invalidate(arg1, arg2, arg3, arg4);
    }

    public void postInvalidateOnAnimation() {
        invalidate();
    }

    public void postInvalidateOnAnimation(int arg0, int arg1, int arg2, int arg3) {
        invalidate(arg0, arg1, arg2, arg3);
    }

    /**
     * AOSP View.postOnAnimation: deliver on the animation callback. The
     * desktop Choreographer is pumped by the render loop, so the runnable
     * runs on the next guest frame.
     */
    public void postOnAnimation(Runnable action) {
        Choreographer.getInstance().postFrameCallback(
                frameTimeNanos -> action.run());
    }

    /** AOSP View.postOnAnimationDelayed: delayed animation callback. */
    public void postOnAnimationDelayed(Runnable action, long delayMillis) {
        Choreographer.getInstance().postFrameCallbackDelayed(
                frameTimeNanos -> action.run(), delayMillis);
    }

    public void refreshDrawableState() {
        int[] state = getDrawableState();
        if (mBackground != null && mBackground.isStateful()) {
            mBackground.setState(state);
        }
        drawableStateChanged();
        if (mParent != null) {
            mParent.childDrawableStateChanged(this);
        }
    }

    public void releasePointerCapture() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->releasePointerCapture()V");
    }

    /**
     * AOSP View.removeCallbacks: drop a pending post from the AttachInfo
     * handler. The shell's handler delivers inline, so there is normally
     * nothing queued, but the call must stay reachable from detach paths.
     */
    public boolean removeCallbacks(Runnable action) {
        if (action != null && mAttachInfo != null) {
            mAttachInfo.mHandler.removeCallbacks(action);
        }
        return true;
    }

    /** AOSP View.removeOnAttachStateChangeListener (lines 7842-7848). */
    public void removeOnAttachStateChangeListener(View.OnAttachStateChangeListener arg0) {
        if (mOnAttachStateChangeListeners == null) {
            return;
        }
        mOnAttachStateChangeListeners.remove(arg0);
    }

    public void removeOnLayoutChangeListener(View.OnLayoutChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->removeOnLayoutChangeListener(Landroid/view/View$OnLayoutChangeListener;)V");
    }

    public void removeOnUnhandledKeyEventListener(View.OnUnhandledKeyEventListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->removeOnUnhandledKeyEventListener(Landroid/view/View$OnUnhandledKeyEventListener;)V");
    }

    public void reportAppJankStats(AppJankStats arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->reportAppJankStats(Landroid/app/jank/AppJankStats;)V");
    }

    public void requestApplyInsets() {
        // AOSP View.requestApplyInsets: walk up to the window root, which
        // re-dispatches insets on the next traversal. The shell models no
        // insets (see setOnApplyWindowInsetsListener), so ViewRootImpl's
        // end of the walk is the no-op; the walk itself is still the shape
        // guests expect and keeps the listener plumbing reachable.
        if (mParent != null) {
            mParent.requestFitSystemWindows();
        }
    }

    public void requestFitSystemWindows() {
        // Deprecated AOSP alias for requestApplyInsets().
        requestApplyInsets();
    }

    public final boolean requestFocus() {
        return requestFocus(View.FOCUS_DOWN);
    }

    public final boolean requestFocus(int arg0) {
        return requestFocus(arg0, null);
    }

    public boolean requestFocus(int arg0, Rect arg1) {
        if (!isFocusable() || !mEnabled
                || hasAncestorThatBlocksDescendantFocus()) {
            return false;
        }
        handleFocusGainInternal(arg0, arg1);
        return true;
    }

    /** AOSP View.hasAncestorThatBlocksDescendantFocus. */
    private boolean hasAncestorThatBlocksDescendantFocus() {
        for (ViewParent parent = mParent; parent instanceof ViewGroup;
                parent = parent.getParent()) {
            ViewGroup group = (ViewGroup) parent;
            if (group.getDescendantFocusability()
                    == ViewGroup.FOCUS_BLOCK_DESCENDANTS) {
                return true;
            }
        }
        return false;
    }

    /** AOSP handleFocusGainInternal: claim focus through the parent chain. */
    void handleFocusGainInternal(int direction, Rect previouslyFocusedRect) {
        if (mFocused) {
            return;
        }
        mFocused = true;
        if (mParent != null) {
            mParent.requestChildFocus(this, this);
        }
        if (mOnFocusChangeListener != null) {
            mOnFocusChangeListener.onFocusChange(this, true);
        }
        onFocusChanged(true, direction, previouslyFocusedRect);
        refreshDrawableState();
        invalidate();
    }

    public final boolean requestFocusFromTouch() {
        return requestFocus(View.FOCUS_DOWN);
    }

    public void requestLayout() {
        mLayoutRequested = true;
        mLayoutRequired = true;
        mDirty = true;
        if (mParent != null && !mParent.isLayoutRequested()) {
            mParent.requestLayout();
        }
    }

    public void requestPointerCapture() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->requestPointerCapture()V");
    }

    /** AOSP View.requestRectangleOnScreen: non-animated by default. */
    public boolean requestRectangleOnScreen(Rect rectangle) {
        return requestRectangleOnScreen(rectangle, false);
    }

    /**
     * Ported from AOSP View.requestRectangleOnScreen: offer the rectangle to
     * every ancestor, translating it from each child's content coordinates
     * into that child's parent's coordinates as the request climbs.
     */
    public boolean requestRectangleOnScreen(Rect rectangle, boolean immediate) {
        if (mParent == null) {
            return false;
        }
        View child = this;
        RectF position = new RectF(rectangle);
        ViewParent parent = mParent;
        boolean scrolled = false;
        while (parent != null) {
            rectangle.set((int) position.left, (int) position.top,
                    (int) position.right, (int) position.bottom);
            scrolled |= parent.requestChildRectangleOnScreen(
                    child, rectangle, immediate);
            if (!(parent instanceof View)) {
                break;
            }
            position.offset(child.mLeft - child.getScrollX(),
                    child.mTop - child.getScrollY());
            child = (View) parent;
            parent = child.getParent();
        }
        return scrolled;
    }

    public final void requestUnbufferedDispatch(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->requestUnbufferedDispatch(Landroid/view/MotionEvent;)V");
    }

    public final void requestUnbufferedDispatch(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->requestUnbufferedDispatch(I)V");
    }

    public final <T> T requireViewById(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->requireViewById(I)Landroid/view/View;");
    }

    public void resetPivot() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->resetPivot()V");
    }

    public static int resolveSize(int arg0, int arg1) {
        return resolveSizeAndState(arg0, arg1, 0) & MEASURED_SIZE_MASK;
    }

    /**
     * AOSP View.resolveSizeAndState: an EXACT spec wins; an AT_MOST spec
     * clamps to the spec size and flags the result as too small; an
     * UNSPECIFIED spec keeps the desired size. The child's measured-state
     * bits ride along in the top byte.
     */
    public static int resolveSizeAndState(int arg0, int arg1, int arg2) {
        final int specMode = MeasureSpec.getMode(arg1);
        final int specSize = MeasureSpec.getSize(arg1);
        final int result;
        switch (specMode) {
            case MeasureSpec.MODE_AT_MOST:
                if (specSize < arg0) {
                    result = specSize | MEASURED_STATE_TOO_SMALL;
                } else {
                    result = arg0;
                }
                break;
            case MeasureSpec.MODE_EXACTLY:
                result = specSize;
                break;
            case MeasureSpec.MODE_UNSPECIFIED:
            default:
                result = arg0;
                break;
        }
        return result | (arg2 & MEASURED_STATE_MASK);
    }

    public boolean restoreDefaultFocus() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->restoreDefaultFocus()Z");
    }

    /** AOSP View.restoreHierarchyState delegates to the dispatch hook. */
    public void restoreHierarchyState(SparseArray<Parcelable> container) {
        dispatchRestoreInstanceState(container);
    }

    /**
     * AOSP saveAttributeDataForStyleable: records attribute provenance for
     * the layout inspector. The shell has no inspector, so the body is
     * inert (AOSP itself only stores data under a debug flag).
     */
    public final void saveAttributeDataForStyleable(Context arg0, int[] arg1,
            AttributeSet arg2, TypedArray arg3, int arg4, int arg5) {
    }

    /** AOSP View.saveHierarchyState delegates to the dispatch hook. */
    public void saveHierarchyState(SparseArray<Parcelable> container) {
        dispatchSaveInstanceState(container);
    }

    public void scheduleDrawable(Drawable arg0, Runnable arg1, long arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->scheduleDrawable(Landroid/graphics/drawable/Drawable;Ljava/lang/Runnable;J)V");
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#scrollBy: relative
     * scroll by (dx, dy) over the current position.
     */
    public void scrollBy(int arg0, int arg1) {
        scrollTo(mScrollX + arg0, mScrollY + arg1);
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#scrollTo: offset the
     * view's drawing origin, notify the scroll-changed hook and invalidate.
     * invalidateParentCaches and awakenScrollBars stay unported, so
     * postInvalidateOnAnimation runs unconditionally (our invalidate(), which
     * propagates the damage up to the view root). Without that leg a drag or
     * fling would move the offsets without ever scheduling the redraw.
     */
    public void scrollTo(int arg0, int arg1) {
        if (mScrollX != arg0 || mScrollY != arg1) {
            int oldX = mScrollX;
            int oldY = mScrollY;
            mScrollX = arg0;
            mScrollY = arg1;
            onScrollChanged(mScrollX, mScrollY, oldX, oldY);
            postInvalidateOnAnimation();
        }
    }

    public void sendAccessibilityEvent(int arg0) {
        // AOSP View.java:sendAccessibilityEventInternal early-returns unless
        // an AccessibilityManager is enabled; the shell has no accessibility
        // service connection, so the event has nowhere to go.
    }

    public void sendAccessibilityEventUnchecked(AccessibilityEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->sendAccessibilityEventUnchecked(Landroid/view/accessibility/AccessibilityEvent;)V");
    }

    public void setAccessibilityDataSensitive(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAccessibilityDataSensitive(I)V");
    }

    public void setAccessibilityDelegate(View.AccessibilityDelegate delegate) {
        // AOSP View.java:setAccessibilityDelegate stores the delegate; the
        // notify-accessibility-state-changed leg is inert headless.
        mAccessibilityDelegate = delegate;
    }

    public void setAccessibilityHeading(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAccessibilityHeading(Z)V");
    }

    public void setAccessibilityLiveRegion(int arg0) {
        // AOSP View.java:20908 stores the mode in PFLAG2; with no
        // accessibility services the notification leg is inert here.
        mAccessibilityLiveRegion = arg0;
    }

    public void setAccessibilityPaneTitle(CharSequence arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAccessibilityPaneTitle(Ljava/lang/CharSequence;)V");
    }

    public void setAccessibilityTraversalAfter(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAccessibilityTraversalAfter(I)V");
    }

    public void setAccessibilityTraversalBefore(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAccessibilityTraversalBefore(I)V");
    }

    public void setActivated(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setActivated(Z)V");
    }

    public void setAllowClickWhenDisabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAllowClickWhenDisabled(Z)V");
    }

    public void setAllowedHandwritingDelegatePackage(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAllowedHandwritingDelegatePackage(Ljava/lang/String;)V");
    }

    public void setAllowedHandwritingDelegatorPackage(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAllowedHandwritingDelegatorPackage(Ljava/lang/String;)V");
    }

    public void setAlpha(float arg0) {
        // AOSP View.setAlpha: the transformation info holds the value and
        // syncs it to the render node. The shell has no transformation-info
        // object; the node itself is the single store consumed by the child
        // software draw path.
        if (arg0 != getAlpha()) {
            mRenderNode.setAlpha(arg0);
            invalidate();
        }
    }

    /** AOSP setAnimation: attach the descriptor without changing start time. */
    public void setAnimation(Animation arg0) {
        mAnimation = arg0;
        invalidate();
    }

    public void setAnimationMatrix(Matrix arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAnimationMatrix(Landroid/graphics/Matrix;)V");
    }

    public void setAutoHandwritingEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAutoHandwritingEnabled(Z)V");
    }

    public void setAutofillHints(String[] arg0) {
        // AOSP View.java:setAutofillHints stores the hints and notifies the
        // host; with no AutofillManager the notification leg is inert.
        mAutofillHints = arg0;
    }

    public void setAutofillId(AutofillId arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setAutofillId(Landroid/view/autofill/AutofillId;)V");
    }

    /**
     * AOSP {@code View#setBackground}: the newer name forwards to the legacy
     * {@link #setBackgroundDrawable}. The direction matters: subclasses such
     * as Material's {@code MaterialButton} override <em>both</em> and, in the
     * legacy one, call {@code super.setBackgroundDrawable(...)}. Were this the
     * implementation and {@code setBackgroundDrawable} the delegate, that
     * super call would re-dispatch to the subclass's {@code setBackground},
     * which forwards back to {@code setBackgroundDrawable} - an infinite
     * recursion (observed as a {@code StackOverflowError} during inflation).
     */
    public void setBackground(Drawable arg0) {
        //noinspection deprecation
        setBackgroundDrawable(arg0);
    }

    public void setBackgroundColor(int arg0) {
        if (arg0 == 0) {
            setBackground(null);
        } else {
            setBackground(new android.graphics.drawable.ColorDrawable(arg0));
        }
    }

    /**
     * AOSP {@code View#setBackgroundDrawable}: the legacy setter that holds
     * the actual implementation. Reduced from AOSP (no drawable padding
     * promotion, visibility or tint reapplication); the callback/state wiring
     * a guest drawable relies on is kept.
     */
    public void setBackgroundDrawable(Drawable arg0) {
        if (arg0 == mBackground) {
            return;
        }
        boolean requestLayout = false;
        if (mBackground != null) {
            if (isAttachedToWindow()) {
                mBackground.setVisible(false, false);
            }
            mBackground.setCallback(null);
            unscheduleDrawable(mBackground);
        }
        if (arg0 != null) {
            Rect padding = new Rect();
            arg0.setLayoutDirection(getLayoutDirection());
            if (arg0.getPadding(padding)) {
                resetResolvedPaddingInternal();
                switch (arg0.getLayoutDirection()) {
                    case LAYOUT_DIRECTION_RTL:
                        mUserPaddingLeftInitial = padding.right;
                        mUserPaddingRightInitial = padding.left;
                        internalSetPadding(padding.right, padding.top,
                                padding.left, padding.bottom);
                        break;
                    case LAYOUT_DIRECTION_LTR:
                    default:
                        mUserPaddingLeftInitial = padding.left;
                        mUserPaddingRightInitial = padding.right;
                        internalSetPadding(padding.left, padding.top,
                                padding.right, padding.bottom);
                        break;
                }
                mLeftPaddingDefined = false;
                mRightPaddingDefined = false;
            }
            if (mBackground == null
                    || mBackground.getMinimumHeight() != arg0.getMinimumHeight()
                    || mBackground.getMinimumWidth() != arg0.getMinimumWidth()) {
                requestLayout = true;
            }
            // Set mBackground before state/visible/tint calls so a drawable
            // invalidating during those updates sees itself as ours.
            mBackground = arg0;
            if (arg0.isStateful()) {
                arg0.setState(getDrawableState());
            }
            if (isAttachedToWindow()) {
                arg0.setVisible(getWindowVisibility() == VISIBLE && isShown(),
                        false);
            }
            applyBackgroundTint();
            arg0.setCallback(this);
            if ((mPrivateFlags & PFLAG_SKIP_DRAW) != 0) {
                mPrivateFlags &= ~PFLAG_SKIP_DRAW;
                requestLayout = true;
            }
        } else {
            mBackground = null;
            if (mWillNotDraw && (mForegroundInfo == null
                    || mForegroundInfo.mDrawable == null)) {
                mPrivateFlags |= PFLAG_SKIP_DRAW;
            }
            // Removing a background leaves padding in place, but the old
            // background's minimum size may have sized the view.
            requestLayout = true;
        }
        if (requestLayout) {
            requestLayout();
        }
        mBackgroundSizeChanged = true;
        invalidate(true);
        invalidateOutline();
    }

    public void setBackgroundResource(int arg0) {
        setBackground(arg0 == 0 ? null : mContext.getResources().getDrawable(
                arg0, mContext.getTheme()));
    }

    public void setBackgroundTintBlendMode(BlendMode arg0) {
        if (mBackgroundTint == null) {
            mBackgroundTint = new BackgroundTintInfo();
        }
        mBackgroundTint.mTintBlendMode = arg0;
        mBackgroundTint.mTintMode = null;
        mBackgroundTint.mHasTintMode = arg0 != null;
        applyBackgroundTint();
    }

    public void setBackgroundTintList(ColorStateList arg0) {
        if (mBackgroundTint == null) {
            mBackgroundTint = new BackgroundTintInfo();
        }
        mBackgroundTint.mTintList = arg0;
        mBackgroundTint.mHasTintList = true;
        applyBackgroundTint();
    }

    public void setBackgroundTintMode(PorterDuff.Mode arg0) {
        if (mBackgroundTint == null) {
            mBackgroundTint = new BackgroundTintInfo();
        }
        mBackgroundTint.mTintMode = arg0;
        mBackgroundTint.mTintBlendMode = null;
        mBackgroundTint.mHasTintMode = arg0 != null;
        applyBackgroundTint();
    }

    /**
     * AOSP {@code View#applyBackgroundTint}: re-tint the installed
     * background. {@code android:backgroundTint} in a layout is normally
     * applied when the background is set, but a programmatic setter after
     * that must reach the live drawable too (AppCompat's
     * {@code AppCompatBackgroundHelper} calls
     * {@code ViewCompat.setBackgroundTintList} while a widget is being
     * constructed).
     */
    private void applyBackgroundTint() {
        if (mBackground == null || mBackgroundTint == null) {
            return;
        }
        if (mBackgroundTint.mHasTintList || mBackgroundTint.mHasTintMode) {
            mBackgroundTint.tint(mBackground);
            if (mBackground.isStateful()) {
                mBackground.setState(getDrawableState());
            }
        } else {
            mBackground.setTintList(null);
            mBackground.setTintMode(null);
        }
    }

    /** AOSP View's {@code TintInfo}: the pending background tint state. */
    private static final class BackgroundTintInfo {
        ColorStateList mTintList;
        PorterDuff.Mode mTintMode;
        BlendMode mTintBlendMode;
        boolean mHasTintList;
        boolean mHasTintMode;

        void tint(Drawable drawable) {
            if (mHasTintList) {
                drawable.setTintList(mTintList);
            }
            if (mHasTintMode) {
                drawable.setTintMode(mTintMode);
            }
            if (mTintBlendMode != null) {
                drawable.setTintBlendMode(mTintBlendMode);
            }
        }
    }

    /** AOSP's PorterDuff-to-BlendMode mapping for the tint getter. */
    private static BlendMode blendModeFor(PorterDuff.Mode mode) {
        if (mode == null) {
            return null;
        }
        switch (mode) {
            case SRC_OVER:
                return BlendMode.SRC_OVER;
            case SRC_IN:
                return BlendMode.SRC_IN;
            case SRC_ATOP:
                return BlendMode.SRC_ATOP;
            case MULTIPLY:
                return BlendMode.MULTIPLY;
            case SCREEN:
                return BlendMode.SCREEN;
            case ADD:
                return BlendMode.PLUS;
            default:
                return null;
        }
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setBottom): move the bottom edge,
     * report a size change, and mirror the new bounds onto the node.
     */
    public final void setBottom(int arg0) {
        if (arg0 != mBottom) {
            int oldHeight = mBottom - mTop;
            mBottom = arg0;
            int newHeight = mBottom - mTop;
            sizeChange(mRight - mLeft, newHeight, mRight - mLeft, oldHeight);
            mRenderNode.setLeftTopRightBottom(mLeft, mTop, mRight, mBottom);
        }
    }

    public void setCameraDistance(float arg0) {
        // Ported from AOSP setCameraDistance: Math.abs(distance) / dpi;
        // dpi = 1 pending the Resources hand-field (mirrors the getter).
        mRenderNode.setCameraDistance(Math.abs(arg0) / 1.0f);
    }

    public void setClickable(boolean arg0) {
        mClickable = arg0;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setClipBounds): identity/equals
     * guarded, mClipBounds copy-or-set, RenderNode delegation; the
     * invalidateViewProperty leg is unported invalidation machinery.
     */
    public void setClipBounds(Rect arg0) {
        if (arg0 == mClipBounds
                || (arg0 != null && arg0.equals(mClipBounds))) {
            return;
        }
        if (arg0 != null) {
            if (mClipBounds == null) {
                mClipBounds = new Rect(arg0);
            } else {
                mClipBounds.set(arg0);
            }
        } else {
            mClipBounds = null;
        }
        mRenderNode.setClipRect(mClipBounds);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setClipToOutline): change-guarded
     * RenderNode delegation; the damageInParent leg is unported
     * invalidation machinery.
     */
    public void setClipToOutline(boolean arg0) {
        if (getClipToOutline() != arg0) {
            mRenderNode.setClipToOutline(arg0);
        }
    }

    public void setContentCaptureSession(ContentCaptureSession arg0) {
        // AOSP frameworks-base core/java/android/view/View.java:10976-10978
        // setContentCaptureSession: mContentCaptureSession = contentCapture-
        // Session. The shell stores no session (nothing reads it).
    }

    public void setContentDescription(CharSequence arg0) {
        mContentDescription = arg0;
    }

    private CharSequence mContentDescription;

    public final void setContentSensitivity(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setContentSensitivity(I)V");
    }

    public void setContextClickable(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setContextClickable(Z)V");
    }

    public void setDefaultFocusHighlightEnabled(boolean defaultFocusHighlightEnabled) {
        // AOSP frameworks-base core/java/android/view/View.java#setDefaultFocusHighlightEnabled:
        // focus highlight styling; no focus UI headless → no-op.
    }

    public void setDrawingCacheBackgroundColor(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setDrawingCacheBackgroundColor(I)V");
    }

    public void setDrawingCacheEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setDrawingCacheEnabled(Z)V");
    }

    public void setDrawingCacheQuality(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setDrawingCacheQuality(I)V");
    }

    public void setDuplicateParentStateEnabled(boolean arg0) {
        // AOSP routes through setFlags(DUPLICATE_PARENT_STATE); with the
        // flag staged as a boolean this is the same state write. AOSP also
        // documents that it must be set before the view joins its parent,
        // which is when the parent records its notify-children bit.
        mDuplicateParentState = arg0;
    }

    /**
     * Ported from AOSP setElevation: guard + sanitize + RenderNode write;
     * invalidation legs omitted (no draw pipeline yet).
     */
    public void setElevation(float arg0) {
        if (arg0 != getElevation()) {
            arg0 = sanitizeFloatPropertyValue(arg0, "elevation");
            mRenderNode.setElevation(arg0);
        }
    }

    public void setEnabled(boolean arg0) {
        if (mEnabled != arg0) {
            mEnabled = arg0;
            if (!arg0) {
                setPressed(false);
            }
            refreshDrawableState();
            invalidate();
        }
    }

    public void setFadingEdgeLength(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setFadingEdgeLength(I)V");
    }

    public void setFilterTouchesWhenObscured(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setFilterTouchesWhenObscured(Z)V");
    }

    /** Desktop system insets are empty; retain the policy for compat queries. */
    public void setFitsSystemWindows(boolean fitsSystemWindows) {
        mFitsSystemWindows = fitsSystemWindows;
    }

    public void setFocusable(boolean focusable) {
        setFocusable(focusable ? FOCUSABLE : NOT_FOCUSABLE);
    }

    public void setFocusable(int focusable) {
        mFocusable = focusable;
        if (focusable == NOT_FOCUSABLE) {
            mFocusableInTouchMode = false;
        }
    }

    public void setFocusableInTouchMode(boolean focusableInTouchMode) {
        mFocusableInTouchMode = focusableInTouchMode;
        if (focusableInTouchMode) {
            mFocusable = FOCUSABLE;
        }
    }

    public void setFocusedByDefault(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setFocusedByDefault(Z)V");
    }

    public void setForceDarkAllowed(boolean arg0) {
        // AOSP frameworks-base core/java/android/view/View.java#setForceDarkAllowed:
        // force-dark is a display feature; no headless effect → no-op
        // (matches the interpreter's builtin).
    }

    public void setForeground(Drawable arg0) {
        if (mForegroundInfo == null) {
            if (arg0 == null) {
                return;
            }
            mForegroundInfo = new ForegroundInfo();
        }
        if (arg0 == mForegroundInfo.mDrawable) {
            return;
        }
        if (mForegroundInfo.mDrawable != null) {
            if (isAttachedToWindow()) {
                mForegroundInfo.mDrawable.setVisible(false, false);
            }
            mForegroundInfo.mDrawable.setCallback(null);
            unscheduleDrawable(mForegroundInfo.mDrawable);
        }
        mForegroundInfo.mDrawable = arg0;
        mForegroundInfo.mBoundsChanged = true;
        if (arg0 != null) {
            mPrivateFlags &= ~PFLAG_SKIP_DRAW;
            arg0.setLayoutDirection(getLayoutDirection());
            if (arg0.isStateful()) {
                arg0.setState(getDrawableState());
            }
            // applyForegroundTint: no tint model yet (the foreground-tint
            // setters are gaps); AOSP applies a stored TintInfo here.
            if (isAttachedToWindow()) {
                arg0.setVisible(getWindowVisibility() == VISIBLE && isShown(),
                        false);
            }
            arg0.setCallback(this);
        }
        requestLayout();
        invalidate();
    }

    public void setForegroundGravity(int arg0) {
        if (mForegroundInfo == null) {
            mForegroundInfo = new ForegroundInfo();
        }
        if (mForegroundInfo.mGravity != arg0) {
            int gravity = arg0;
            if ((gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK) == 0) {
                gravity |= Gravity.START;
            }
            if ((gravity & Gravity.VERTICAL_GRAVITY_MASK) == 0) {
                gravity |= Gravity.TOP;
            }
            mForegroundInfo.mGravity = gravity;
            requestLayout();
        }
    }

    public void setForegroundTintBlendMode(BlendMode arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setForegroundTintBlendMode(Landroid/graphics/BlendMode;)V");
    }

    public void setForegroundTintList(ColorStateList arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setForegroundTintList(Landroid/content/res/ColorStateList;)V");
    }

    public void setForegroundTintMode(PorterDuff.Mode arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setForegroundTintMode(Landroid/graphics/PorterDuff$Mode;)V");
    }

    public void setFrameContentVelocity(float arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setFrameContentVelocity(F)V");
    }

    public void setHandwritingBoundsOffsets(float arg0, float arg1, float arg2, float arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHandwritingBoundsOffsets(FFFF)V");
    }

    public void setHandwritingDelegateFlags(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHandwritingDelegateFlags(I)V");
    }

    public void setHandwritingDelegatorCallback(Runnable arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHandwritingDelegatorCallback(Ljava/lang/Runnable;)V");
    }

    public void setHapticFeedbackEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHapticFeedbackEnabled(Z)V");
    }

    /**
     * AOSP View.setHasTransientState: count the callers and notify the parent
     * only on the 0->1 and 1->0 transitions.
     */
    public void setHasTransientState(boolean hasTransientState) {
        mTransientStateCount = hasTransientState
                ? mTransientStateCount + 1 : mTransientStateCount - 1;
        if (mTransientStateCount < 0) {
            mTransientStateCount = 0;
            android.util.Log.e("View", "hasTransientState decremented below 0: "
                    + "unmatched pair of setHasTransientState calls");
        }
        boolean nowHasTransientState = mTransientStateCount > 0;
        if (hasTransientState == nowHasTransientState && mParent != null) {
            try {
                mParent.childHasTransientStateChanged(this, nowHasTransientState);
            } catch (AbstractMethodError e) {
                android.util.Log.e("View", mParent.getClass().getSimpleName()
                        + " does not fully implement ViewParent", e);
            }
        }
    }

    public void setHorizontalFadingEdgeEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHorizontalFadingEdgeEnabled(Z)V");
    }

    public void setHorizontalScrollBarEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHorizontalScrollBarEnabled(Z)V");
    }

    public void setHorizontalScrollbarThumbDrawable(Drawable arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHorizontalScrollbarThumbDrawable(Landroid/graphics/drawable/Drawable;)V");
    }

    public void setHorizontalScrollbarTrackDrawable(Drawable arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setHorizontalScrollbarTrackDrawable(Landroid/graphics/drawable/Drawable;)V");
    }

    public void setHovered(boolean arg0) {
        // AOSP View.setHovered: the flag flips, drawable state refreshes and
        // onHoverChanged reports the edge; only edges do any of that.
        if (mHovered != arg0) {
            mHovered = arg0;
            refreshDrawableState();
            onHoverChanged(arg0);
        }
    }

    /**
     * AOSP View.setId (lines 27941-27946) — device body stores the id and
     * auto-reserves one when clearing to NO_ID while mLabelForId points
     * at another view; the shell carries the store only (the labelFor
     * auto-id branch lands with the labelFor port).
     */
    public void setId(int arg0) {
        mID = arg0;
    }

    public void setImportantForAccessibility(int importantForAccessibility) {
        // AOSP frameworks-base core/java/android/view/View.java#setImportantForAccessibility:
        // flags; no accessibility services headless → no-op
        // (matches the interpreter's headless builtin).
    }

    public void setImportantForAutofill(int arg0) {
        // AOSP View.java:setImportantForAutofill stores the mode and
        // notifies the AutofillManager; the notification is inert headless.
        mImportantForAutofill = arg0;
    }

    public void setImportantForContentCapture(int arg0) {
        // AOSP frameworks-base core/java/android/view/View.java:10712-10718
        // setImportantForContentCapture: reset then re-set the PFLAG4_
        // IMPORTANT_FOR_CONTENT_CAPTURE_MASK bits. The shell keeps no
        // capture flags (no capture pipeline reads them).
    }

    public void setIsCredential(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setIsCredential(Z)V");
    }

    public void setIsHandwritingDelegate(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setIsHandwritingDelegate(Z)V");
    }

    public void setKeepScreenOn(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setKeepScreenOn(Z)V");
    }

    public void setKeyboardNavigationCluster(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setKeyboardNavigationCluster(Z)V");
    }

    public void setLabelFor(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setLabelFor(I)V");
    }

    public void setLayerPaint(Paint arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setLayerPaint(Landroid/graphics/Paint;)V");
    }

    public void setLayerType(int arg0, Paint arg1) {
        // AOSP View.setLayerType: validates the enum and stores the paint;
        // the shell has no layer compositing, so only the enum round-trips.
        if (arg0 < LAYER_TYPE_NONE || arg0 > LAYER_TYPE_HARDWARE) {
            throw new IllegalArgumentException(
                    "Layer type must be LAYER_TYPE_NONE, LAYER_TYPE_SOFTWARE, "
                            + "or LAYER_TYPE_HARDWARE");
        }
        if (mLayerType != arg0) {
            mLayerType = arg0;
            invalidate();
        }
    }

    /** AOSP View.setLayoutDirection: store, resolve and refresh this view. */
    public void setLayoutDirection(int arg0) {
        if (mRawLayoutDirection != arg0) {
            mRawLayoutDirection = arg0;
            resetResolvedPaddingInternal();
            int resolved = getLayoutDirection();
            if (mLayoutParams != null) {
                mLayoutParams.resolveLayoutDirection(resolved);
            }
            resolvePadding();
            requestLayout();
            invalidate(true);
        }
    }

    public void setLayoutParams(ViewGroup.LayoutParams arg0) {
        mLayoutParams = arg0;
        // Parents such as ConstraintLayout build their solver graph before
        // measuring the child, so relative params must already be physical
        // when assigned (AOSP reaches the same state during addView's RTL
        // resolution). measure() repeats this for later direction updates.
        if (arg0 != null) {
            arg0.resolveLayoutDirection(getLayoutDirection());
        }
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setLeft): move the left edge, report
     * a size change, and mirror the new bounds onto the node.
     */
    public final void setLeft(int arg0) {
        if (arg0 != mLeft) {
            int oldWidth = mRight - mLeft;
            mLeft = arg0;
            int newWidth = mRight - mLeft;
            sizeChange(newWidth, mBottom - mTop, oldWidth, mBottom - mTop);
            mRenderNode.setLeftTopRightBottom(mLeft, mTop, mRight, mBottom);
        }
    }

    /** Ported from the same file (setLeftTopRightBottom): setFrame. */
    public final void setLeftTopRightBottom(int arg0, int arg1, int arg2, int arg3) {
        setFrame(arg0, arg1, arg2, arg3);
    }

    public void setLongClickable(boolean arg0) {
        mLongClickable = arg0;
    }

    protected final void setMeasuredDimension(int measuredWidth, int measuredHeight) {
        mMeasuredWidth = measuredWidth;
        mMeasuredHeight = measuredHeight;
        mPrivateFlags |= PFLAG_MEASURED_DIMENSION_SET;
    }

    public void setMinimumHeight(int arg0) {
        mMinHeight = arg0;
        requestLayout();
    }

    public void setMinimumWidth(int arg0) {
        mMinWidth = arg0;
        requestLayout();
    }

    /**
     * AOSP hidden {@code View.setMinHeight} (widget measurement; not in the
     * public stub jar). The platform setter writes the field without a
     * layout pass.
     */
    public void setMinHeight(int arg0) {
        mMinHeight = arg0;
    }

    /** AOSP hidden {@code View.setMinWidth}. */
    public void setMinWidth(int arg0) {
        mMinWidth = arg0;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setNestedScrollingEnabled): enabling
     * sets the AOSP PFLAG3_NESTED_SCROLLING_ENABLED bit (a boolean here);
     * disabling also stops any scroll in progress.
     */
    public void setNestedScrollingEnabled(boolean arg0) {
        if (arg0) {
            mNestedScrollingEnabled = true;
        } else {
            stopNestedScroll();
            mNestedScrollingEnabled = false;
        }
    }

    public void setNextClusterForwardId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextClusterForwardId(I)V");
    }

    public void setNextFocusDownId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextFocusDownId(I)V");
    }

    public void setNextFocusForwardId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextFocusForwardId(I)V");
    }

    public void setNextFocusLeftId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextFocusLeftId(I)V");
    }

    public void setNextFocusRightId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextFocusRightId(I)V");
    }

    public void setNextFocusUpId(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setNextFocusUpId(I)V");
    }

    public void setOnApplyWindowInsetsListener(View.OnApplyWindowInsetsListener arg0) {
        mOnApplyWindowInsetsListener = arg0;
    }

    public void setOnCapturedPointerListener(View.OnCapturedPointerListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setOnCapturedPointerListener(Landroid/view/View$OnCapturedPointerListener;)V");
    }

    public void setOnClickListener(View.OnClickListener arg0) {
        if (!mClickable) {
            setClickable(true);
        }
        mOnClickListener = arg0;
    }

    public void setOnContextClickListener(View.OnContextClickListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setOnContextClickListener(Landroid/view/View$OnContextClickListener;)V");
    }

    public void setOnCreateContextMenuListener(View.OnCreateContextMenuListener arg0) {
        mOnCreateContextMenuListener = arg0;
        if (arg0 != null) {
            setLongClickable(true);
        }
    }

    public void setOnDragListener(View.OnDragListener listener) {
        // AOSP frameworks-base core/java/android/view/View.java#setOnDragListener:
        // drag handling; no drag input headless → no-op
        // (matches the interpreter's headless builtin).
    }

    public void setOnFocusChangeListener(View.OnFocusChangeListener arg0) {
        mOnFocusChangeListener = arg0;
    }

    public void setOnGenericMotionListener(View.OnGenericMotionListener arg0) {
        mOnGenericMotionListener = arg0;
    }

    public void setOnHoverListener(View.OnHoverListener arg0) {
        mOnHoverListener = arg0;
    }

    public void setOnKeyListener(View.OnKeyListener arg0) {
        mOnKeyListener = arg0;
    }

    public void setOnLongClickListener(View.OnLongClickListener arg0) {
        if (!mLongClickable) {
            setLongClickable(true);
        }
        mOnLongClickListener = arg0;
    }

    public void setOnReceiveContentListener(String[] arg0, OnReceiveContentListener arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setOnReceiveContentListener([Ljava/lang/String;Landroid/view/OnReceiveContentListener;)V");
    }

    public void setOnScrollChangeListener(View.OnScrollChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setOnScrollChangeListener(Landroid/view/View$OnScrollChangeListener;)V");
    }

    public void setOnSystemUiVisibilityChangeListener(View.OnSystemUiVisibilityChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setOnSystemUiVisibilityChangeListener(Landroid/view/View$OnSystemUiVisibilityChangeListener;)V");
    }

    public void setOnTouchListener(View.OnTouchListener arg0) {
        mOnTouchListener = arg0;
    }

    /** Ported from AOSP {@code View#setOutlineAmbientShadowColor} semantics. */
    public void setOutlineAmbientShadowColor(int arg0) {
        if (arg0 != mRenderNode.getAmbientShadowColor()) {
            mRenderNode.setAmbientShadowColor(arg0);
            invalidate();
        }
    }

    /** Ported from AOSP {@code View#setOutlineSpotShadowColor} semantics. */
    public void setOutlineSpotShadowColor(int arg0) {
        if (arg0 != mRenderNode.getSpotShadowColor()) {
            mRenderNode.setSpotShadowColor(arg0);
            invalidate();
        }
    }

    public void setOverScrollMode(int arg0) {
        // AOSP View.java:setOverScrollMode rejects unknown modes.
        if (arg0 != OVER_SCROLL_ALWAYS
                && arg0 != OVER_SCROLL_IF_CONTENT_SCROLLS
                && arg0 != OVER_SCROLL_NEVER) {
            throw new IllegalArgumentException(
                    "Invalid overscroll mode " + arg0);
        }
        mOverScrollMode = arg0;
    }

    public void setPadding(int arg0, int arg1, int arg2, int arg3) {
        resetResolvedPaddingInternal();
        mUserPaddingStart = UNDEFINED_PADDING;
        mUserPaddingEnd = UNDEFINED_PADDING;
        mUserPaddingLeftInitial = arg0;
        mUserPaddingRightInitial = arg2;
        mLeftPaddingDefined = true;
        mRightPaddingDefined = true;
        internalSetPadding(arg0, arg1, arg2, arg3);
    }

    /** AOSP View.internalSetPadding: store resolved padding and refresh. */
    protected void internalSetPadding(int left, int top, int right,
            int bottom) {
        mUserPaddingLeft = left;
        mUserPaddingRight = right;
        mUserPaddingBottom = bottom;
        boolean changed = false;
        if (mPaddingLeft != left) {
            changed = true;
            mPaddingLeft = left;
        }
        if (mPaddingTop != top) {
            changed = true;
            mPaddingTop = top;
        }
        if (mPaddingRight != right) {
            changed = true;
            mPaddingRight = right;
        }
        if (mPaddingBottom != bottom) {
            changed = true;
            mPaddingBottom = bottom;
        }
        if (changed) {
            requestLayout();
            invalidateOutline();
        }
    }

    public void setPaddingRelative(int start, int top, int end, int bottom) {
        resetResolvedPaddingInternal();
        mUserPaddingStart = start;
        mUserPaddingEnd = end;
        mLeftPaddingDefined = true;
        mRightPaddingDefined = true;
        switch (getLayoutDirection()) {
            case LAYOUT_DIRECTION_RTL:
                mUserPaddingLeftInitial = end;
                mUserPaddingRightInitial = start;
                internalSetPadding(end, top, start, bottom);
                break;
            case LAYOUT_DIRECTION_LTR:
            default:
                mUserPaddingLeftInitial = start;
                mUserPaddingRightInitial = end;
                internalSetPadding(start, top, end, bottom);
                break;
        }
    }

    public void setPendingCredentialRequest(GetCredentialRequest arg0, OutcomeReceiver<GetCredentialResponse, GetCredentialException> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setPendingCredentialRequest(Landroid/credentials/GetCredentialRequest;Landroid/os/OutcomeReceiver;)V");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setPivotX): conditionally delegates
     * to the RenderNode; the invalidateViewProperty /
     * invalidateParentIfNeededAndWasQuickRejected legs are unported
     * invalidation machinery (no draw pipeline yet).
     */
    public void setPivotX(float arg0) {
        if (!mRenderNode.isPivotExplicitlySet() || arg0 != getPivotX()) {
            mRenderNode.setPivotX(arg0);
        }
    }

    public void setPivotY(float arg0) {
        if (!mRenderNode.isPivotExplicitlySet() || arg0 != getPivotY()) {
            mRenderNode.setPivotY(arg0);
        }
    }

    /** AOSP View.setPointerIcon: remember the hover cursor. */
    public void setPointerIcon(PointerIcon icon) {
        mPointerIcon = icon;
    }

    public final void setPreferKeepClear(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setPreferKeepClear(Z)V");
    }

    public final void setPreferKeepClearRects(List<Rect> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setPreferKeepClearRects(Ljava/util/List;)V");
    }

    public void setPressed(boolean arg0) {
        if (mPressed != arg0) {
            mPressed = arg0;
            refreshDrawableState();
            invalidate();
        }
    }

    /** Ported from AOSP {@code View#setRenderEffect} semantics. */
    public void setRenderEffect(RenderEffect arg0) {
        if (arg0 != mRenderNode.getRenderEffect()) {
            mRenderNode.setRenderEffect(arg0);
            invalidate();
        }
    }

    public void setRequestedFrameRate(float arg0) {
        // AOSP View.setRequestedFrameRate: the view's preferred frame rate
        // (a rendering hint valid while the view is invalidated). The shell's
        // pacing is host VSync-bound, so the hint is recorded, not scheduled.
        mPreferredFrameRate = arg0;
    }

    public final void setRevealOnFocusHint(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setRevealOnFocusHint(Z)V");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setRight): move the right edge,
     * report a size change, and mirror the new bounds onto the node.
     */
    public final void setRight(int arg0) {
        if (arg0 != mRight) {
            int oldWidth = mRight - mLeft;
            mRight = arg0;
            int newWidth = mRight - mLeft;
            sizeChange(newWidth, mBottom - mTop, oldWidth, mBottom - mTop);
            mRenderNode.setLeftTopRightBottom(mLeft, mTop, mRight, mBottom);
        }
    }

    /**
     * Rotation setters ported from the same file (setRotation delegates to
     * the node's rotationZ): change-guarded writes; invalidation and
     * accessibility-notification legs omitted.
     */
    public void setRotation(float arg0) {
        if (arg0 != getRotation()) {
            mRenderNode.setRotationZ(arg0);
        }
    }

    public void setRotationX(float arg0) {
        if (arg0 != getRotationX()) {
            mRenderNode.setRotationX(arg0);
        }
    }

    public void setRotationY(float arg0) {
        if (arg0 != getRotationY()) {
            mRenderNode.setRotationY(arg0);
        }
    }

    public void setSaveEnabled(boolean enabled) {
        mSaveEnabled = enabled;
    }

    public void setSaveFromParentEnabled(boolean enabled) {
        mSaveFromParentEnabled = enabled;
    }

    /**
     * Scale setters ported from AOSP setScaleX/setScaleY: guard + sanitize
     * (scale values clamp); invalidation legs omitted.
     */
    public void setScaleX(float arg0) {
        if (arg0 != getScaleX()) {
            arg0 = sanitizeFloatPropertyValue(arg0, "scaleX");
            mRenderNode.setScaleX(arg0);
        }
    }

    public void setScaleY(float arg0) {
        if (arg0 != getScaleY()) {
            arg0 = sanitizeFloatPropertyValue(arg0, "scaleY");
            mRenderNode.setScaleY(arg0);
        }
    }

    public void setScreenReaderFocusable(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScreenReaderFocusable(Z)V");
    }

    public void setScrollBarDefaultDelayBeforeFade(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollBarDefaultDelayBeforeFade(I)V");
    }

    public void setScrollBarFadeDuration(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollBarFadeDuration(I)V");
    }

    public void setScrollBarSize(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollBarSize(I)V");
    }

    public void setScrollBarStyle(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollBarStyle(I)V");
    }

    public final void setScrollCaptureCallback(ScrollCaptureCallback arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollCaptureCallback(Landroid/view/ScrollCaptureCallback;)V");
    }

    public void setScrollCaptureHint(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollCaptureHint(I)V");
    }

    public void setScrollContainer(boolean arg0) {
        // AOSP View.java:setScrollContainer sets/clears
        // PFLAG_SCROLL_CONTAINER and registers with AttachInfo; with no
        // scroll-container registry, stage the bit.
        mScrollContainer = arg0;
    }

    public void setScrollIndicators(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollIndicators(I)V");
    }

    public void setScrollIndicators(int arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollIndicators(II)V");
    }

    public void setScrollX(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollX(I)V");
    }

    public void setScrollY(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollY(I)V");
    }

    public void setScrollbarFadingEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setScrollbarFadingEnabled(Z)V");
    }

    public void setSelected(boolean arg0) {
        if (mSelected != arg0) {
            mSelected = arg0;
            refreshDrawableState();
            invalidate();
        }
    }

    public void setSoundEffectsEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setSoundEffectsEnabled(Z)V");
    }

    public void setStateDescription(CharSequence arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setStateDescription(Ljava/lang/CharSequence;)V");
    }

    /**
     * AOSP View.setStateListAnimator: detach the old target, attach the new
     * one, and select its current state immediately when already attached.
     */
    public void setStateListAnimator(StateListAnimator stateListAnimator) {
        if (mStateListAnimator == stateListAnimator) {
            return;
        }
        if (mStateListAnimator != null) {
            mStateListAnimator.setTarget(null);
        }
        mStateListAnimator = stateListAnimator;
        if (stateListAnimator != null) {
            stateListAnimator.setTarget(this);
            if (isAttachedToWindow()) {
                stateListAnimator.setState(getDrawableState());
            }
        }
    }

    public void setSupplementalDescription(CharSequence arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setSupplementalDescription(Ljava/lang/CharSequence;)V");
    }

    /**
     * AOSP View.setSystemGestureExclusionRects: retain a snapshot in view-local
     * coordinates. The desktop has no system gesture interceptor to notify.
     */
    public void setSystemGestureExclusionRects(List<Rect> arg0) {
        List<Rect> rects = List.copyOf(arg0);
        if (!mSystemGestureExclusionRects.equals(rects)) {
            mSystemGestureExclusionRects = rects;
        }
    }

    /**
     * AOSP View.setSystemUiVisibility (lines 28990+): the device stores the
     * flag and dispatches visibility changes; the shell keeps the field
     * store only (no window/display layer listens yet). The androidx
     * shim layer reads the same value back through getSystemUiVisibility
     * and merges system-ui flags on top, so round-tripping the int is what
     * the compat path needs.
     */
    public void setSystemUiVisibility(int arg0) {
        mSystemUiVisibility = arg0;
    }

    /**
     * AOSP View.setTag(int, Object) (lines 28068-28077): rejects keys
     * below the 0x02000000 package-id floor (undefined/framework keys) the
     * same way, then stores the keyed tag.
     */
    public void setTag(int arg0, Object arg1) {
        if ((arg0 >>> 24) < 2) {
            throw new IllegalArgumentException("The key must be an application-specific "
                    + "resource id.");
        }
        if (mKeyedTags == null) {
            mKeyedTags = new HashMap<Integer, Object>();
        }
        mKeyedTags.put(arg0, arg1);
    }

    private HashMap<Integer, Object> mKeyedTags;

    /** AOSP View.setTag(Object): plain mTag store. */
    public void setTag(Object arg0) {
        mTag = arg0;
    }

    private Object mTag;

    /**
     * Ported from AOSP View.setTextAlignment: reset the resolved value,
     * store the new raw alignment, resolve immediately, then refresh.
     */
    public void setTextAlignment(int arg0) {
        if (arg0 != getRawTextAlignment()) {
            resetResolvedTextAlignment();
            mTextAlignment = arg0;
            resolveTextAlignment();
            onRtlPropertiesChanged(getLayoutDirection());
            requestLayout();
            invalidate(true);
        }
    }

    /**
     * Ported from AOSP View.setTextDirection: same reset/store/resolve
     * sequence as {@link #setTextAlignment(int)}.
     */
    public void setTextDirection(int arg0) {
        if (arg0 != getRawTextDirection()) {
            resetResolvedTextDirection();
            mTextDirection = arg0;
            resolveTextDirection();
            onRtlPropertiesChanged(getLayoutDirection());
            requestLayout();
            invalidate(true);
        }
    }

    /**
     * AOSP {@code View.setTooltipText}: stores the hover tooltip. AOSP also
     * records it on the accessibility node; the desktop shell has no
     * accessibility tree yet, so only the text is kept.
     */
    public void setTooltipText(CharSequence arg0) {
        mTooltipText = arg0;
    }

    private CharSequence mTooltipText;

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (setTop): move the top edge, report a
     * size change, and mirror the new bounds onto the node.
     */
    public final void setTop(int arg0) {
        if (arg0 != mTop) {
            int oldHeight = mBottom - mTop;
            mTop = arg0;
            int newHeight = mBottom - mTop;
            sizeChange(mRight - mLeft, newHeight, mRight - mLeft, oldHeight);
            mRenderNode.setLeftTopRightBottom(mLeft, mTop, mRight, mBottom);
        }
    }

    public void setTouchDelegate(TouchDelegate arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setTouchDelegate(Landroid/view/TouchDelegate;)V");
    }

    public void setTransitionAlpha(float arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setTransitionAlpha(F)V");
    }

    public final void setTransitionName(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setTransitionName(Ljava/lang/String;)V");
    }

    public void setTransitionVisibility(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setTransitionVisibility(I)V");
    }

    /**
     * Translation setters ported from the same file: guard writes;
     * setTranslationZ sanitizes like AOSP; the PFLAG4_HAS_MOVED and
     * invalidation legs are untracked-flag/unported-machinery territory.
     */
    public void setTranslationX(float arg0) {
        if (arg0 != getTranslationX()) {
            mRenderNode.setTranslationX(arg0);
        }
    }

    public void setTranslationY(float arg0) {
        if (arg0 != getTranslationY()) {
            mRenderNode.setTranslationY(arg0);
        }
    }

    public void setTranslationZ(float arg0) {
        if (arg0 != getTranslationZ()) {
            arg0 = sanitizeFloatPropertyValue(arg0, "translationZ");
            mRenderNode.setTranslationZ(arg0);
        }
    }

    public void setVerticalFadingEdgeEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setVerticalFadingEdgeEnabled(Z)V");
    }

    public void setVerticalScrollBarEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setVerticalScrollBarEnabled(Z)V");
    }

    public void setVerticalScrollbarPosition(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setVerticalScrollbarPosition(I)V");
    }

    public void setVerticalScrollbarThumbDrawable(Drawable arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setVerticalScrollbarThumbDrawable(Landroid/graphics/drawable/Drawable;)V");
    }

    public void setVerticalScrollbarTrackDrawable(Drawable arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setVerticalScrollbarTrackDrawable(Landroid/graphics/drawable/Drawable;)V");
    }

    public void setViewTranslationCallback(ViewTranslationCallback arg0) {
        // AOSP frameworks-base core/java/android/view/View.java:33964-33966
        // setViewTranslationCallback: mViewTranslationCallback = callback.
        // The shell stores no callback (no translation pipeline reads it).
    }

    public void setVisibility(int arg0) {
        if (mVisibility != arg0) {
            mVisibility = arg0;
            if (arg0 != VISIBLE) {
                mPressed = false;
                if (hasFocus()) {
                    clearFocus();
                }
            }
            requestLayout();
            invalidate();
        }
    }

    public void setWillNotCacheDrawing(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->setWillNotCacheDrawing(Z)V");
    }

    public void setWillNotDraw(boolean arg0) {
        mWillNotDraw = arg0;
        if (arg0) {
            if (mBackground != null || (mForegroundInfo != null
                    && mForegroundInfo.mDrawable != null)) {
                mPrivateFlags &= ~PFLAG_SKIP_DRAW;
            } else {
                mPrivateFlags |= PFLAG_SKIP_DRAW;
            }
        } else {
            mPrivateFlags &= ~PFLAG_SKIP_DRAW;
        }
        invalidate(true);
    }

    public void setWindowInsetsAnimationCallback(WindowInsetsAnimation.Callback arg0) {
        mWindowInsetsAnimationCallback = arg0;
    }

    /** AOSP View.setX: preserve layout left and adjust translationX. */
    public void setX(float x) {
        setTranslationX(x - mLeft);
    }

    /** AOSP View.setY: preserve layout top and adjust translationY. */
    public void setY(float y) {
        setTranslationY(y - mTop);
    }

    /** AOSP View.setZ: preserve elevation and adjust translationZ. */
    public void setZ(float z) {
        setTranslationZ(z - getElevation());
    }

    public boolean showContextMenu() {
        return showContextMenu(0.0f, 0.0f);
    }

    public boolean showContextMenu(float arg0, float arg1) {
        if (mParent != null) {
            return mParent.showContextMenuForChild(this, arg0, arg1);
        }
        if (mContext instanceof android.app.Activity) {
            return ((android.app.Activity) mContext)
                    .showContextMenuForView(this);
        }
        return false;
    }

    public ActionMode startActionMode(ActionMode.Callback arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->startActionMode(Landroid/view/ActionMode$Callback;)Landroid/view/ActionMode;");
    }

    public ActionMode startActionMode(ActionMode.Callback arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->startActionMode(Landroid/view/ActionMode$Callback;I)Landroid/view/ActionMode;");
    }

    /** AOSP startAnimation: begin on the next drawing frame and invalidate. */
    public void startAnimation(Animation arg0) {
        if (arg0 == null) {
            clearAnimation();
            return;
        }
        arg0.start();
        mAnimation = arg0;
        onAnimationStart();
        invalidate();
    }

    public final boolean startDrag(ClipData arg0, View.DragShadowBuilder arg1, Object arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->startDrag(Landroid/content/ClipData;Landroid/view/View$DragShadowBuilder;Ljava/lang/Object;I)Z");
    }

    public final boolean startDragAndDrop(ClipData arg0, View.DragShadowBuilder arg1, Object arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->startDragAndDrop(Landroid/content/ClipData;Landroid/view/View$DragShadowBuilder;Ljava/lang/Object;I)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (startNestedScroll): walk ancestors
     * looking for a cooperative nested-scrolling parent. An
     * AbstractMethodError from an ancient ViewParent is logged and the search
     * continues, matching AOSP.
     */
    public boolean startNestedScroll(int arg0) {
        if (hasNestedScrollingParent()) {
            // Already in progress
            return true;
        }
        if (isNestedScrollingEnabled()) {
            ViewParent p = mParent;
            View child = this;
            while (p != null) {
                try {
                    if (p.onStartNestedScroll(child, this, arg0)) {
                        mNestedScrollingParent = p;
                        p.onNestedScrollAccepted(child, this, arg0);
                        return true;
                    }
                } catch (AbstractMethodError e) {
                    android.util.Log.e(VIEW_LOG_TAG, "ViewParent " + p
                            + " does not implement interface method onStartNestedScroll", e);
                    // Allow the search upward to continue
                }
                if (p instanceof View viewParent) {
                    child = viewParent;
                }
                p = p.getParent();
            }
        }
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/View.java (stopNestedScroll): notify the parent
     * and clear the reference; harmless when no scroll is in progress.
     */
    public void stopNestedScroll() {
        if (mNestedScrollingParent != null) {
            mNestedScrollingParent.onStopNestedScroll(this);
            mNestedScrollingParent = null;
        }
    }

    /**
     * AOSP View.toString: class name, identity hash, visibility letter, state
     * letters, bounds and the id with its resource name. RecyclerView builds
     * every one of its "cannot call this method while ..." messages through
     * {@code exceptionLabel()}, which calls this, so it must never throw.
     * The state letters use the shell's dirty/layout surrogates; the drawing
     * cache and drawable-state bits have no model yet.
     */
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(128);
        text.append(getClass().getName());
        text.append('{');
        text.append(Integer.toHexString(System.identityHashCode(this)));
        text.append(' ');
        switch (getVisibility()) {
            case VISIBLE:
                text.append('V');
                break;
            case INVISIBLE:
                text.append('I');
                break;
            case GONE:
                text.append('G');
                break;
            default:
                text.append('.');
                break;
        }
        text.append(' ');
        text.append(mDirty ? 'D' : '.');
        text.append(mLayoutRequested ? 'L' : '.');
        text.append(' ');
        text.append(mLeft).append(',').append(mTop).append('-');
        text.append(mRight).append(',').append(mBottom);
        int id = getId();
        if (id != NO_ID) {
            text.append(" #").append(Integer.toHexString(id));
            Resources resources = getResources();
            if (resources != null) {
                try {
                    text.append(' ').append(resources.getResourceName(id));
                } catch (Resources.NotFoundException e) {
                    // AOSP leaves an unresolvable id as the bare hex too.
                }
            }
        }
        text.append('}');
        return text.toString();
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#transformMatrixToGlobal:
     * recurse to the parent, subtract the parent's scroll, then add this
     * view's position and pre-concat its own RenderNode transform, so the
     * result maps local points into window coordinates. A non-View parent
     * (the framework ViewRootImpl) ends the walk, matching the desktop window
     * root having no extra transform.
     */
    public void transformMatrixToGlobal(Matrix arg0) {
        if (mParent instanceof View parent) {
            parent.transformMatrixToGlobal(arg0);
            arg0.preTranslate(-parent.mScrollX, -parent.mScrollY);
        }
        arg0.preTranslate(mLeft, mTop);
        if (!hasIdentityMatrix()) {
            arg0.preConcat(getMatrix());
        }
    }

    /**
     * Ported from AOSP core/java/android/view/View.java#transformMatrixToLocal:
     * the inverse walk - undo this view's transform and position, then add
     * the parent's scroll and recurse up.
     */
    public void transformMatrixToLocal(Matrix arg0) {
        if (!hasIdentityMatrix()) {
            Matrix inverse = new Matrix();
            mRenderNode.getInverseMatrix(inverse);
            arg0.postConcat(inverse);
        }
        arg0.postTranslate(-mLeft, -mTop);
        if (mParent instanceof View parent) {
            arg0.postTranslate(parent.mScrollX, parent.mScrollY);
            parent.transformMatrixToLocal(arg0);
        }
    }

    /**
     * AOSP {@code View#unscheduleDrawable(Drawable)}: cancels the pending
     * animation callbacks a drawable scheduled through the view. The shell
     * drives frames from the host render loop rather than a Choreographer,
     * so there is nothing to cancel.
     */
    public void unscheduleDrawable(Drawable arg0) {
        // no-op: no Choreographer-backed drawable scheduling in the shell.
    }

    /**
     * AOSP {@code View#unscheduleDrawable(Drawable, Runnable)}: as above, plus
     * the attached handler's pending callback for that runnable. Neither the
     * Choreographer nor the attach info's handler is modelled here.
     */
    public void unscheduleDrawable(Drawable arg0, Runnable arg1) {
        // no-op: see unscheduleDrawable(Drawable).
    }

    public final void updateDragShadow(View.DragShadowBuilder arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->updateDragShadow(Landroid/view/View$DragShadowBuilder;)V");
    }

    protected boolean verifyDrawable(Drawable arg0) {
        return arg0 == mBackground;
    }

    public boolean willNotCacheDrawing() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View;->willNotCacheDrawing()Z");
    }

    public boolean willNotDraw() {
        return mWillNotDraw;
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public View() {
        }
        public static class AccessibilityDelegate {

        public AccessibilityDelegate() {
            // AOSP frameworks-base core/java/android/view/View.java:32839:
            // AccessibilityDelegate has no explicit constructor and no
            // fields, so the implicit <init> body is empty. The
            // androidx core adapter subclasses this class and the compat
            // <clinit> allocates a plain DEFAULT_DELEGATE.
        }

        public void addExtraDataToAccessibilityNodeInfo(View arg0, AccessibilityNodeInfo arg1, String arg2, Bundle arg3) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->addExtraDataToAccessibilityNodeInfo(Landroid/view/View;Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/String;Landroid/os/Bundle;)V");
        }

        public boolean dispatchPopulateAccessibilityEvent(View arg0, AccessibilityEvent arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->dispatchPopulateAccessibilityEvent(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)Z");
        }

        public AccessibilityNodeProvider getAccessibilityNodeProvider(View arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->getAccessibilityNodeProvider(Landroid/view/View;)Landroid/view/accessibility/AccessibilityNodeProvider;");
        }

        public void onInitializeAccessibilityEvent(View arg0, AccessibilityEvent arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->onInitializeAccessibilityEvent(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)V");
        }

        public void onInitializeAccessibilityNodeInfo(View arg0, AccessibilityNodeInfo arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->onInitializeAccessibilityNodeInfo(Landroid/view/View;Landroid/view/accessibility/AccessibilityNodeInfo;)V");
        }

        public void onPopulateAccessibilityEvent(View arg0, AccessibilityEvent arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->onPopulateAccessibilityEvent(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)V");
        }

        public boolean onRequestSendAccessibilityEvent(ViewGroup arg0, View arg1, AccessibilityEvent arg2) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->onRequestSendAccessibilityEvent(Landroid/view/ViewGroup;Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)Z");
        }

        public boolean performAccessibilityAction(View arg0, int arg1, Bundle arg2) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->performAccessibilityAction(Landroid/view/View;ILandroid/os/Bundle;)Z");
        }

        public void sendAccessibilityEvent(View arg0, int arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->sendAccessibilityEvent(Landroid/view/View;I)V");
        }

        public void sendAccessibilityEventUnchecked(View arg0, AccessibilityEvent arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$AccessibilityDelegate;->sendAccessibilityEventUnchecked(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)V");
        }
        }
        public static class DragShadowBuilder {

        public DragShadowBuilder() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$DragShadowBuilder;-><init>()V");
        }

        public DragShadowBuilder(View arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$DragShadowBuilder;-><init>(Landroid/view/View;)V");
        }

        public final View getView() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$DragShadowBuilder;->getView()Landroid/view/View;");
        }

        public void onDrawShadow(Canvas arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$DragShadowBuilder;->onDrawShadow(Landroid/graphics/Canvas;)V");
        }

        public void onProvideShadowMetrics(Point arg0, Point arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$DragShadowBuilder;->onProvideShadowMetrics(Landroid/graphics/Point;Landroid/graphics/Point;)V");
        }
        }
        public static interface OnApplyWindowInsetsListener {

        public abstract WindowInsets onApplyWindowInsets(View arg0, WindowInsets arg1);
        }
        public static interface OnAttachStateChangeListener {

        public abstract void onViewAttachedToWindow(View arg0);

        public abstract void onViewDetachedFromWindow(View arg0);
        }
        public static interface OnCapturedPointerListener {

        public abstract boolean onCapturedPointer(View arg0, MotionEvent arg1);
        }
        public static interface OnClickListener {

        public abstract void onClick(View arg0);
        }
        public static interface OnContextClickListener {

        public abstract boolean onContextClick(View arg0);
        }
        public static interface OnCreateContextMenuListener {

        public abstract void onCreateContextMenu(ContextMenu arg0, View arg1, ContextMenu.ContextMenuInfo arg2);
        }
        public static interface OnDragListener {

        public abstract boolean onDrag(View arg0, DragEvent arg1);
        }
        public static interface OnFocusChangeListener {

        public abstract void onFocusChange(View arg0, boolean arg1);
        }
        public static interface OnGenericMotionListener {

        public abstract boolean onGenericMotion(View arg0, MotionEvent arg1);
        }
        public static interface OnHoverListener {

        public abstract boolean onHover(View arg0, MotionEvent arg1);
        }
        public static interface OnKeyListener {

        public abstract boolean onKey(View arg0, int arg1, KeyEvent arg2);
        }
        public static interface OnLayoutChangeListener {

        public abstract void onLayoutChange(View arg0, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6, int arg7, int arg8);
        }
        public static interface OnLongClickListener {

        public abstract boolean onLongClick(View arg0);

        public default boolean onLongClickUseDefaultHapticFeedback(View arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/View$OnLongClickListener;->onLongClickUseDefaultHapticFeedback(Landroid/view/View;)Z");
        }
        }
        public static interface OnScrollChangeListener {

        public abstract void onScrollChange(View arg0, int arg1, int arg2, int arg3, int arg4);
        }
        public static interface OnSystemUiVisibilityChangeListener {

        public abstract void onSystemUiVisibilityChange(int arg0);
        }
        public static interface OnTouchListener {

        public abstract boolean onTouch(View arg0, MotionEvent arg1);
        }
        public static interface OnUnhandledKeyEventListener {

        public abstract boolean onUnhandledKeyEvent(View arg0, KeyEvent arg1);
        }

        /**
         * MeasureSpec packs a dimension size and its mode into a single int:
         * mode occupies the top two bits (bits 30-31), size the lower 30 bits.
         * Pure arithmetic — no state. Ported verbatim from AOSP's
         * View.MeasureSpec makeMeasureSpec encoding.
         */
        public static final class MeasureSpec {

            /** MeasureSpec mode: the parent has not imposed any constraint on the child. */
            public static final int MODE_UNSPECIFIED = 0;
            /** MeasureSpec mode: the parent has determined an exact size for the child. */
            public static final int MODE_EXACTLY = 0x1 << 30;
            /** MeasureSpec mode: the child can be as large as it wants up to the specified size. */
            public static final int MODE_AT_MOST = 0x2 << 30;

            // AOSP also publishes the modes without the MODE_ prefix; guest
            // code (RecyclerView included) reads those names.
            /** AOSP MeasureSpec.UNSPECIFIED, alias of MODE_UNSPECIFIED. */
            public static final int UNSPECIFIED = MODE_UNSPECIFIED;
            /** AOSP MeasureSpec.EXACTLY, alias of MODE_EXACTLY. */
            public static final int EXACTLY = MODE_EXACTLY;
            /** AOSP MeasureSpec.AT_MOST, alias of MODE_AT_MOST. */
            public static final int AT_MOST = MODE_AT_MOST;

            private static final int MODE_MASK = 0x3 << 30;

            private MeasureSpec() {
            }

            /**
             * AOSP frameworks-base core/java/android/view/View.java
             * makeMeasureSpec(size, mode): (size & ~MODE_MASK) | (mode & MODE_MASK).
             */
            public static int makeMeasureSpec(int size, int mode) {
                return (size & ~MODE_MASK) | (mode & MODE_MASK);
            }

            /**
             * AOSP MeasureSpec.makeSafeMeasureSpec: UNSPECIFIED specs for
             * pre-M apps carry a zero size hint instead of the parent's size.
             */
            public static int makeSafeMeasureSpec(int size, int mode) {
                if (sUseZeroUnspecifiedMeasureSpec
                        && mode == MODE_UNSPECIFIED) {
                    return 0;
                }
                return makeMeasureSpec(size, mode);
            }

            /**
             * AOSP .../View.java getMode(spec): spec & MODE_MASK.
             */
            public static int getMode(int spec) {
                return spec & MODE_MASK;
            }

            /**
             * AOSP .../View.java getSize(spec): spec & ~MODE_MASK.
             */
            public static int getSize(int spec) {
                return spec & ~MODE_MASK;
            }
        }
    }

