package android.app;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * Tartine: desktop notification data holder. Ported per-field from
 * aosp-frameworks-base/core/java/android/app/Notification.java (AOSP): the
 * public fields guests read and write are modelled so a notification built by
 * a guest survives intact, but the shell has no status-bar presenter, so a
 * Notification is never displayed.
 *
 * <p>{@code Notification.Builder} and the style nested classes are not
 * modelled yet; guests that build notifications through the builder surface
 * name the gap when they reach it.
 */
public class Notification implements Parcelable {

    /** AOSP Notification.java: PRIORITY_MIN. */
    public static final int PRIORITY_MIN = -2;
    /** AOSP Notification.java: PRIORITY_LOW. */
    public static final int PRIORITY_LOW = -1;
    /** AOSP Notification.java: PRIORITY_DEFAULT. */
    public static final int PRIORITY_DEFAULT = 0;
    /** AOSP Notification.java: PRIORITY_HIGH. */
    public static final int PRIORITY_HIGH = 1;
    /** AOSP Notification.java: PRIORITY_MAX. */
    public static final int PRIORITY_MAX = 2;

    /** AOSP Notification.java: FLAG_SHOW_LIGHTS. */
    public static final int FLAG_SHOW_LIGHTS = 0x00000001;
    /** AOSP Notification.java: FLAG_ONGOING_EVENT. */
    public static final int FLAG_ONGOING_EVENT = 0x00000002;
    /** AOSP Notification.java: FLAG_INSISTENT. */
    public static final int FLAG_INSISTENT = 0x00000004;
    /** AOSP Notification.java: FLAG_ONLY_ALERT_ONCE. */
    public static final int FLAG_ONLY_ALERT_ONCE = 0x00000008;
    /** AOSP Notification.java: FLAG_AUTO_CANCEL. */
    public static final int FLAG_AUTO_CANCEL = 0x00000010;
    /** AOSP Notification.java: FLAG_NO_CLEAR. */
    public static final int FLAG_NO_CLEAR = 0x00000020;
    /** AOSP Notification.java: FLAG_FOREGROUND_SERVICE. */
    public static final int FLAG_FOREGROUND_SERVICE = 0x00000040;

    /** AOSP Notification.EXTRA_TITLE. */
    public static final String EXTRA_TITLE = "android.title";
    /** AOSP Notification.EXTRA_TEXT. */
    public static final String EXTRA_TEXT = "android.text";

    /** AOSP Notification.java: DEFAULT_ALL. */
    public static final int DEFAULT_ALL = ~0;
    /** AOSP Notification.java: DEFAULT_SOUND. */
    public static final int DEFAULT_SOUND = 1;
    /** AOSP Notification.java: DEFAULT_VIBRATE. */
    public static final int DEFAULT_VIBRATE = 2;
    /** AOSP Notification.java: DEFAULT_LIGHTS. */
    public static final int DEFAULT_LIGHTS = 4;

    /** AOSP Notification.java: VISIBILITY_PRIVATE. */
    public static final int VISIBILITY_PRIVATE = 0;
    /** AOSP Notification.java: VISIBILITY_PUBLIC. */
    public static final int VISIBILITY_PUBLIC = 1;
    /** AOSP Notification.java: VISIBILITY_SECRET. */
    public static final int VISIBILITY_SECRET = -1;

    /** AOSP Notification.java: the small icon resource. */
    public int icon;
    /** AOSP Notification.java: the small icon level. */
    public int iconLevel;
    /** AOSP Notification.java: the ticker text. */
    public CharSequence tickerText;
    /** AOSP Notification.java: the time to show, in wall-clock millis. */
    public long when;
    /** AOSP Notification.java: the flag bitmask. */
    public int flags;
    /** AOSP Notification.java: the default-behavior bitmask. */
    public int defaults;
    /** AOSP Notification.java: the priority bucket. */
    public int priority;
    /** AOSP Notification.java: the sound to play. */
    public Uri sound;
    /** AOSP Notification.java: the vibrate pattern. */
    public long[] vibrate;
    /** AOSP Notification.java: the LED color. */
    public int ledARGB;
    /** AOSP Notification.java: the LED on duration. */
    public int ledOnMS;
    /** AOSP Notification.java: the LED off duration. */
    public int ledOffMS;
    /** AOSP Notification.java: fired when the notification is opened. */
    public PendingIntent contentIntent;
    /** AOSP Notification.java: fired when the notification is dismissed. */
    public PendingIntent deleteIntent;
    /** AOSP Notification.java: the extras bundle, never null. */
    public Bundle extras = new Bundle();

    private String mGroupKey;

    public Notification() {
    }

    /** AOSP's legacy icon/ticker/time constructor used by pre-Holo apps. */
    public Notification(int arg0, CharSequence arg1, long arg2) {
        icon = arg0;
        tickerText = arg1;
        when = arg2;
    }

    /**
     * AOSP's legacy setLatestEventInfo populated the standard title/text
     * RemoteViews and content intent. There is no status-bar presenter, so
     * the shell retains the same title, text and intent in its data model.
     */
    @Deprecated
    public void setLatestEventInfo(Context arg0, CharSequence arg1,
            CharSequence arg2, PendingIntent arg3) {
        extras.putCharSequence(EXTRA_TITLE, arg1);
        extras.putCharSequence(EXTRA_TEXT, arg2);
        contentIntent = arg3;
    }

    /** AOSP Notification.getGroup: the notification's group key. */
    public String getGroup() {
        return mGroupKey;
    }

    /** AOSP Notification.CREATOR: no parceling, fresh instance per unparcel. */
    public static final Parcelable.Creator<Notification> CREATOR =
            new Parcelable.Creator<Notification>() {
                @Override
                public Notification createFromParcel(Parcel arg0) {
                    return new Notification();
                }

                @Override
                public Notification[] newArray(int arg0) {
                    return new Notification[arg0];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel arg0, int arg1) {
        // No Binder driver runs, so a Notification is never parceled.
    }
}
