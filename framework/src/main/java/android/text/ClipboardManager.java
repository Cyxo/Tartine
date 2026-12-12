package android.text;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.Context;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import tartine.fw.Clipboard;

/**
 * AOSP {@code ClipboardManager}: the process clipboard over the desktop
 * text clipboard. Rich {@link ClipData} stays in memory while its plain text
 * mirrors to the host; a clip set by another desktop application is read
 * back as a {@code text/plain} clip.
 *
 * <p>Without an installed host (headless runs and framework-only tests) the
 * in-memory clip is the whole clipboard, matching the previous behavior
 * except that set/read now round-trip.
 */
public class ClipboardManager {

    private static final Object LOCK = new Object();
    private static final Object LISTENER_LOCK = new Object();

    /**
     * Registered change listeners keyed by identity. The text and content
     * manager each declare their own listener type, so the key is the
     * listener object and the value adapts it to a plain callback.
     */
    private static final Map<Object, Runnable> CHANGE_LISTENERS =
            new IdentityHashMap<>();

    /** Last clip set through this process; shared by every manager handle. */
    private static ClipData sClip;

    private final Context mContext;

    /** AOSP shell constructor: the context coerces URIs and intents. */
    public ClipboardManager(Context context) {
        mContext = context;
    }

    /** AOSP no-arg constructor; coercion then falls back to text/URI forms. */
    public ClipboardManager() {
        mContext = null;
    }

    /**
     * AOSP {@code hasPrimaryClip}: true while the host or the process holds
     * a clip.
     */
    public boolean hasPrimaryClip() {
        return getPrimaryClip() != null;
    }

    /**
     * AOSP {@code getPrimaryClip}: the host's text wins when it is present,
     * preserving a rich process clip whose plain text still matches it.
     */
    public ClipData getPrimaryClip() {
        if (!Clipboard.isConfigured()) {
            synchronized (LOCK) {
                return sClip;
            }
        }
        String text = Clipboard.getText();
        synchronized (LOCK) {
            if (text != null) {
                if (sClip != null && text.equals(plainTextOf(sClip))) {
                    return sClip;
                }
                return ClipData.newPlainText(null, text);
            }
            // A non-text clip has no host mirror; it survives in-process.
            return sClip != null && plainTextOf(sClip) == null ? sClip : null;
        }
    }

    /** AOSP {@code getPrimaryClipDescription}. */
    public ClipDescription getPrimaryClipDescription() {
        ClipData clip = getPrimaryClip();
        return clip == null ? null : clip.getDescription();
    }

    /**
     * AOSP {@code setPrimaryClip}: keeps the rich clip locally and publishes
     * its plain text to the desktop.
     */
    public void setPrimaryClip(ClipData clip) {
        if (clip == null) {
            throw new NullPointerException("clip");
        }
        synchronized (LOCK) {
            sClip = clip;
        }
        Clipboard.setText(plainTextOf(clip));
        fireChanged();
    }

    /** AOSP {@code clearPrimaryClip}. */
    public void clearPrimaryClip() {
        synchronized (LOCK) {
            sClip = null;
        }
        Clipboard.setText(null);
        fireChanged();
    }

    /** AOSP deprecated {@code getText}: the current clip's coerced text. */
    public CharSequence getText() {
        ClipData clip = getPrimaryClip();
        return clip == null || clip.getItemCount() == 0
                ? null : clip.getItemAt(0).coerceToText(mContext);
    }

    /** AOSP deprecated {@code setText}: replaces the clip with plain text. */
    public void setText(CharSequence text) {
        if (text == null) {
            clearPrimaryClip();
        } else {
            setPrimaryClip(ClipData.newPlainText(null, text));
        }
    }

    /** AOSP deprecated {@code hasText}. */
    public boolean hasText() {
        return getText() != null;
    }

    /**
     * AOSP {@code addPrimaryClipChangedListener}: listeners fire on local
     * set/clear, the only changes the process can observe.
     */
    public void addPrimaryClipChangedListener(
            OnPrimaryClipChangedListener listener) {
        if (listener != null) {
            addChangeListener(listener, listener::onPrimaryClipChanged);
        }
    }

    /** AOSP {@code removePrimaryClipChangedListener}. */
    public void removePrimaryClipChangedListener(
            OnPrimaryClipChangedListener listener) {
        if (listener != null) {
            removeChangeListener(listener);
        }
    }

    /** Registers an adapted callback shared with the content manager. */
    protected static void addChangeListener(Object key, Runnable callback) {
        synchronized (LISTENER_LOCK) {
            CHANGE_LISTENERS.put(key, callback);
        }
    }

    /** Removes a callback registered through {@link #addChangeListener}. */
    protected static void removeChangeListener(Object key) {
        synchronized (LISTENER_LOCK) {
            CHANGE_LISTENERS.remove(key);
        }
    }

    /** The clip's first item as plain text, for the desktop mirror. */
    private static String plainTextOf(ClipData clip) {
        if (clip == null || clip.getItemCount() == 0) {
            return null;
        }
        ClipData.Item item = clip.getItemAt(0);
        CharSequence text = item.getText();
        if (text == null) {
            text = item.coerceToText(null);
        }
        return text == null ? null : text.toString();
    }

    private static void fireChanged() {
        List<Runnable> snapshot;
        synchronized (LISTENER_LOCK) {
            snapshot = new ArrayList<>(CHANGE_LISTENERS.values());
        }
        for (Runnable listener : snapshot) {
            listener.run();
        }
    }

    /** Listener contract from android.jar signatures. */
    public interface OnPrimaryClipChangedListener {
        void onPrimaryClipChanged();
    }
}
