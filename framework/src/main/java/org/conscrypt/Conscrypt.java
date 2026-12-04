package org.conscrypt;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;

/**
 * The Android platform's Conscrypt TLS provider surface.
 *
 * <p>Tartine's host JVM supplies TLS through its standard provider, not
 * Conscrypt, so {@link #isAvailable()} answers {@code false}: library probes
 * (OkHttp's {@code ConscryptSocketAdapter}) fall back to the platform
 * adapter instead of calling Conscrypt-only extension hooks. The remaining
 * members exist for linkage and express the same capability on a plain
 * {@link SSLSocket} where the JDK has an equivalent.
 */
public final class Conscrypt {
    private Conscrypt() {
    }

    /** Conscrypt is not installed in the host TLS stack. */
    public static boolean isAvailable() {
        return false;
    }

    /** Host sockets are not Conscrypt sockets. */
    public static boolean isConscrypt(SSLSocket socket) {
        return false;
    }

    /** The JDK's ALPN result, when a caller reaches this directly. */
    public static String getApplicationProtocol(SSLSocket socket) {
        return socket == null ? null : socket.getApplicationProtocol();
    }

    /** Applies ALPN protocols through the JDK's {@link SSLParameters}. */
    public static void setApplicationProtocols(SSLSocket socket,
            String[] protocols) {
        if (socket == null) {
            throw new NullPointerException("socket");
        }
        SSLParameters params = socket.getSSLParameters();
        params.setApplicationProtocols(protocols);
        socket.setSSLParameters(params);
    }

    /** The JDK has no session-ticket toggle; keep the provider default. */
    public static void setUseSessionTickets(SSLSocket socket,
            boolean useSessionTickets) {
        if (socket == null) {
            throw new NullPointerException("socket");
        }
    }

    /** The modelled Conscrypt version; unavailable builds report 0.0.0. */
    public static Version version() {
        return new Version(0, 0, 0);
    }

    /** AOSP Conscrypt's {@code Version} value type. */
    public static final class Version {
        private final int major;
        private final int minor;
        private final int patch;

        Version(int major, int minor, int patch) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
        }

        public int major() {
            return major;
        }

        public int minor() {
            return minor;
        }

        public int patch() {
            return patch;
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch;
        }
    }
}
