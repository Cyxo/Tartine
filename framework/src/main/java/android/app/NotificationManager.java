package android.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * AOSP {@code android.app.NotificationManager}: the app's client of the
 * system notification service. The shell has no status bar, so the service
 * side is a real in-process registry shared by every manager instance:
 * channels, groups and posted notifications are stored and queried exactly
 * like AOSP's NotificationManagerService would answer them, and a post is
 * logged instead of displayed.
 *
 * <p>State is process-wide (static), matching the fact that AOSP's registry
 * lives in system_server rather than in any Context. Manager instances are
 * therefore interchangeable, as on a device.
 */
public class NotificationManager {
    private static final Logger log =
            Logger.getLogger(NotificationManager.class.getName());

    /** AOSP NotificationManager.IMPORTANCE_NONE. */
    public static final int IMPORTANCE_NONE = 0;
    /** AOSP NotificationManager.IMPORTANCE_MIN. */
    public static final int IMPORTANCE_MIN = 1;
    /** AOSP NotificationManager.IMPORTANCE_LOW. */
    public static final int IMPORTANCE_LOW = 2;
    /** AOSP NotificationManager.IMPORTANCE_DEFAULT. */
    public static final int IMPORTANCE_DEFAULT = 3;
    /** AOSP NotificationManager.IMPORTANCE_HIGH. */
    public static final int IMPORTANCE_HIGH = 4;
    /** AOSP NotificationManager.IMPORTANCE_MAX. */
    public static final int IMPORTANCE_MAX = 5;

    private static final Object LOCK = new Object();
    private static final Map<String, NotificationChannel> CHANNELS =
            new LinkedHashMap<>();
    private static final Map<String, NotificationChannelGroup> GROUPS =
            new LinkedHashMap<>();
    private static final Map<String, Notification> POSTED =
            new LinkedHashMap<>();

    /**
     * Shell construction seam: AOSP builds the manager inside
     * {@code ContextImpl.getSystemService}; the shell's Context does the
     * same. No Context is needed because the registry is process-wide.
     */
    public NotificationManager() {
    }

    /** AOSP NotificationManager.createNotificationChannel. */
    public void createNotificationChannel(NotificationChannel channel) {
        if (channel == null) {
            throw new NullPointerException("channel");
        }
        synchronized (LOCK) {
            CHANNELS.put(channel.getId(), channel);
        }
        log.fine("notification: channel " + channel.getId()
                + " importance " + channel.getImportance());
    }

    /** AOSP NotificationManager.createNotificationChannels. */
    public void createNotificationChannels(List<NotificationChannel> channels) {
        if (channels == null) {
            throw new NullPointerException("channels");
        }
        for (NotificationChannel channel : channels) {
            createNotificationChannel(channel);
        }
    }

    /** AOSP NotificationManager.createNotificationChannelGroup. */
    public void createNotificationChannelGroup(NotificationChannelGroup group) {
        if (group == null) {
            throw new NullPointerException("group");
        }
        synchronized (LOCK) {
            GROUPS.put(group.getId(), group);
        }
    }

    /** AOSP NotificationManager.createNotificationChannelGroups. */
    public void createNotificationChannelGroups(
            List<NotificationChannelGroup> groups) {
        if (groups == null) {
            throw new NullPointerException("groups");
        }
        for (NotificationChannelGroup group : groups) {
            createNotificationChannelGroup(group);
        }
    }

    /** AOSP NotificationManager.getNotificationChannel: null when unknown. */
    public NotificationChannel getNotificationChannel(String channelId) {
        synchronized (LOCK) {
            return CHANNELS.get(channelId);
        }
    }

    /** AOSP NotificationManager.getNotificationChannels. */
    public List<NotificationChannel> getNotificationChannels() {
        synchronized (LOCK) {
            return new ArrayList<>(CHANNELS.values());
        }
    }

    /** AOSP NotificationManager.getNotificationChannelGroup. */
    public NotificationChannelGroup getNotificationChannelGroup(String groupId) {
        synchronized (LOCK) {
            return GROUPS.get(groupId);
        }
    }

    /** AOSP NotificationManager.getNotificationChannelGroups. */
    public List<NotificationChannelGroup> getNotificationChannelGroups() {
        synchronized (LOCK) {
            return new ArrayList<>(GROUPS.values());
        }
    }

    /** AOSP NotificationManager.deleteNotificationChannel. */
    public void deleteNotificationChannel(String channelId) {
        synchronized (LOCK) {
            CHANNELS.remove(channelId);
        }
    }

    /** AOSP NotificationManager.deleteNotificationChannelGroup. */
    public void deleteNotificationChannelGroup(String groupId) {
        synchronized (LOCK) {
            GROUPS.remove(groupId);
        }
    }

    /** AOSP NotificationManager.notify(int, Notification). */
    public void notify(int id, Notification notification) {
        notify(null, id, notification);
    }

    /** AOSP NotificationManager.notify(String, int, Notification). */
    public void notify(String tag, int id, Notification notification) {
        if (notification == null) {
            throw new NullPointerException("notification");
        }
        synchronized (LOCK) {
            POSTED.put(key(tag, id), notification);
        }
        log.fine("notification: notify " + key(tag, id)
                + " ticker=" + notification.tickerText);
    }

    /** AOSP NotificationManager.cancel(int). */
    public void cancel(int id) {
        cancel(null, id);
    }

    /** AOSP NotificationManager.cancel(String, int). */
    public void cancel(String tag, int id) {
        synchronized (LOCK) {
            POSTED.remove(key(tag, id));
        }
    }

    /** AOSP NotificationManager.cancelAll. */
    public void cancelAll() {
        synchronized (LOCK) {
            POSTED.clear();
        }
    }

    /**
     * AOSP NotificationManager.areNotificationsEnabled: the shell never
     * revokes the app's notification permission, so it answers true.
     */
    public boolean areNotificationsEnabled() {
        return true;
    }

    /** AOSP NotificationManager.getImportance: app-wide importance. */
    public int getImportance() {
        return IMPORTANCE_DEFAULT;
    }

    private static String key(String tag, int id) {
        return (tag == null ? "" : tag) + "/" + id;
    }
}
