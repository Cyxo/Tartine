package android.app;

/**
 * AOSP {@code android.app.NotificationChannelGroup}: a named group of
 * notification channels. Plain data holder; the registry lives in
 * {@link NotificationManager}.
 */
public final class NotificationChannelGroup {

    private final String mId;
    private CharSequence mName;
    private String mDescription;
    private boolean mBlocked;

    /** AOSP NotificationChannelGroup(String, CharSequence). */
    public NotificationChannelGroup(String id, CharSequence name) {
        if (id == null) {
            throw new NullPointerException("id");
        }
        mId = id;
        mName = name;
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

    /** AOSP NotificationChannelGroup.isBlocked: group-level mute switch. */
    public boolean isBlocked() {
        return mBlocked;
    }

    public void setBlocked(boolean blocked) {
        mBlocked = blocked;
    }

    @Override
    public String toString() {
        return "NotificationChannelGroup{mId=" + mId + ", mName=" + mName
                + ", mBlocked=" + mBlocked + "}";
    }
}
