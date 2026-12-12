package tartine.fw;

/**
 * Host clipboard seam (the framework module cannot see the graphics seam).
 * The desktop exposes one text clipboard; rich {@link android.content.ClipData}
 * items stay in-process while their plain text mirrors to the host. When no
 * host is installed (headless runs and framework-only tests) the framework
 * keeps its clip in memory and every host call is a no-op.
 */
public final class Clipboard {

    /** Desktop clipboard transport, supplied by the launcher. */
    public interface Host {
        /** Current host text, or {@code null} when the clipboard is empty. */
        String getText();

        /** Replaces the host clipboard with {@code text}; null clears it. */
        void setText(String text);
    }

    private static volatile Host host;

    private Clipboard() {
    }

    /** Installs the transport; null restores the in-memory fallback. */
    public static void configure(Host value) {
        host = value;
    }

    /** Whether a desktop transport is installed. */
    public static boolean isConfigured() {
        return host != null;
    }

    /** Reads the host clipboard, or null when no transport/empty clip. */
    public static String getText() {
        Host current = host;
        return current == null ? null : current.getText();
    }

    /** Writes the host clipboard; a no-op without a transport. */
    public static void setText(String text) {
        Host current = host;
        if (current != null) {
            current.setText(text);
        }
    }
}
