package android.app;

import android.media.AudioAttributes;
import android.net.Uri;

/**
 * AOSP {@code android.app.NotificationChannel}: a named notification category
 * with its own importance and alerting preferences. The shell keeps the
 * channel as a plain data holder; {@link NotificationManager} stores it in
 * the process-wide registry so later lookups see the same configuration.
 *
 * <p>Ported field-by-field from AOSP
 * {@code frameworks/base/core/java/android/app/NotificationChannel.java}:
 * every public setter updates the same state its getter reports. Sound,
 * vibration and DND preferences are recorded (no OS status bar plays them).
 */
public final class NotificationChannel {

    private final String mId;
    private CharSequence mName;
    private String mDescription;
    private int mImportance;
    private boolean mShowBadge = true;
    private boolean mLights;
    private int mLightColor;
    private boolean mVibration;
    private long[] mVibrationPattern;
    private Uri mSound;
    private AudioAttributes mAudioAttributes;
    private String mGroup;
    private int mLockscreenVisibility = Notification.VISIBILITY_PRIVATE;
    private boolean mBypassDnd;

    /** AOSP NotificationChannel(String, CharSequence, int). */
    public NotificationChannel(String id, CharSequence name, int importance) {
        if (id == null) {
            throw new NullPointerException("id");
        }
        mId = id;
        mName = name;
        mImportance = importance;
    }

    public String getId() {
        return mId;
    }

    public CharSequence getName() {
        return mName;
    }

    public void setName(CharSequence name) {
        mName = name;
    }

    public String getDescription() {
        return mDescription;
    }

    public void setDescription(String description) {
        mDescription = description;
    }

    public int getImportance() {
        return mImportance;
    }

    public void setImportance(int importance) {
        mImportance = importance;
    }

    /** AOSP NotificationChannel.setShowBadge. */
    public void setShowBadge(boolean showBadge) {
        mShowBadge = showBadge;
    }

    public boolean canShowBadge() {
        return mShowBadge;
    }

    /** AOSP NotificationChannel.enableLights. */
    public void enableLights(boolean lights) {
        mLights = lights;
    }

    public boolean shouldShowLights() {
        return mLights;
    }

    public void setLightColor(int argb) {
        mLightColor = argb;
    }

    public int getLightColor() {
        return mLightColor;
    }

    /** AOSP NotificationChannel.enableVibration. */
    public void enableVibration(boolean vibration) {
        mVibration = vibration;
    }

    public boolean shouldVibrate() {
        return mVibration;
    }

    public void setVibrationPattern(long[] vibrationPattern) {
        mVibrationPattern = vibrationPattern == null
                ? null : vibrationPattern.clone();
        mVibration = vibrationPattern != null;
    }

    public long[] getVibrationPattern() {
        return mVibrationPattern == null ? null : mVibrationPattern.clone();
    }

    /** AOSP NotificationChannel.setSound: custom alert sound and usage. */
    public void setSound(Uri sound, AudioAttributes audioAttributes) {
        mSound = sound;
        mAudioAttributes = audioAttributes;
    }

    public Uri getSound() {
        return mSound;
    }

    public AudioAttributes getAudioAttributes() {
        return mAudioAttributes;
    }

    /** AOSP NotificationChannel.setGroup: the channel-group id, or null. */
    public void setGroup(String groupId) {
        mGroup = groupId;
    }

    public String getGroup() {
        return mGroup;
    }

    public void setLockscreenVisibility(int lockscreenVisibility) {
        mLockscreenVisibility = lockscreenVisibility;
    }

    public int getLockscreenVisibility() {
        return mLockscreenVisibility;
    }

    public void setBypassDnd(boolean bypassDnd) {
        mBypassDnd = bypassDnd;
    }

    public boolean canBypassDnd() {
        return mBypassDnd;
    }

    @Override
    public String toString() {
        return "NotificationChannel{mId=" + mId + ", mName=" + mName
                + ", mImportance=" + mImportance + "}";
    }
}
