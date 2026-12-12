package android.content;

/**
 * AOSP {@code android.content.ClipboardManager}: the modern clipboard
 * service handle. Behavior lives in {@link android.text.ClipboardManager},
 * which mirrors plain text to the desktop clipboard; this class adds the
 * public API surface and its own listener type, matching android.jar.
 */
public class ClipboardManager extends android.text.ClipboardManager {

    /** AOSP constructor: binds the service handle to its context. */
    public ClipboardManager(Context context) {
        super(context);
    }

    @Override
    public boolean hasPrimaryClip() {
        return super.hasPrimaryClip();
    }

    @Override
    public ClipData getPrimaryClip() {
        return super.getPrimaryClip();
    }

    @Override
    public ClipDescription getPrimaryClipDescription() {
        return super.getPrimaryClipDescription();
    }

    @Override
    public void setPrimaryClip(ClipData clip) {
        super.setPrimaryClip(clip);
    }

    @Override
    public void clearPrimaryClip() {
        super.clearPrimaryClip();
    }

    @Override
    public CharSequence getText() {
        return super.getText();
    }

    @Override
    public void setText(CharSequence text) {
        super.setText(text);
    }

    @Override
    public boolean hasText() {
        return super.hasText();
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

    /** AOSP listener contract from android.jar. */
    public interface OnPrimaryClipChangedListener {
        void onPrimaryClipChanged();
    }
}
