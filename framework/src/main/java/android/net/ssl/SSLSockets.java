package android.net.ssl;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;

/**
 * AOSP {@code android.net.ssl.SSLSockets}: the platform's SSLSocket
 * extensions OkHttp configures ALPN through. The JDK's SSLSocket carries the
 * same state, so the port is a direct mapping rather than a stub:
 * session-creation flags pass through and ALPN protocol lists map onto
 * {@link SSLParameters#setApplicationProtocols(String[])}.
 *
 * <p>NPN (the predecessor of ALPN) has no JDK equivalent and is not used by
 * current OkHttp; those two methods stay named gaps.
 */
public final class SSLSockets {

    private SSLSockets() {
    }

    /** AOSP SSLSockets.setEnableSessionCreation. */
    public static void setEnableSessionCreation(SSLSocket socket,
            boolean flag) {
        socket.setEnableSessionCreation(flag);
    }

    /**
     * AOSP SSLSockets.setUseSessionTickets. JDK 23 removed
     * {@code SSLParameters.setUseSessionTickets}: session tickets are always
     * enabled, which is the value OkHttp asks for. Deviation: {@code false}
     * cannot be honored on the host, so the call is a no-op.
     */
    public static void setUseSessionTickets(SSLSocket socket,
            boolean useSessionTickets) {
        // Intentionally empty on JDK 23+; see the doc comment above.
    }

    /**
     * AOSP SSLSockets.isSupportedSocket: whether the socket can be configured
     * through this class. The JDK's own SSLSocket always qualifies.
     */
    public static boolean isSupportedSocket(SSLSocket socket) {
        return socket != null;
    }

    /** AOSP SSLSockets.setAlpnProtocols: the offered ALPN protocol ids. */
    public static void setAlpnProtocols(SSLSocket socket,
            String[] alpnProtocols) {
        if (alpnProtocols == null) {
            throw new NullPointerException("alpnProtocols == null");
        }
        SSLParameters parameters = socket.getSSLParameters();
        parameters.setApplicationProtocols(alpnProtocols.clone());
        socket.setSSLParameters(parameters);
    }

    /** AOSP SSLSockets.getAlpnProtocols: the offered ALPN protocol ids. */
    public static String[] getAlpnProtocols(SSLSocket socket) {
        String[] protocols = socket.getSSLParameters().getApplicationProtocols();
        return protocols == null ? new String[0] : protocols.clone();
    }

    /** AOSP SSLSockets.getAlpnSelectedProtocol: null before the handshake. */
    public static String getAlpnSelectedProtocol(SSLSocket socket) {
        return socket.getApplicationProtocol();
    }

    /** NPN is not part of the JDK's TLS surface; kept as a named gap. */
    public static void setNpnProtocols(SSLSocket socket,
            byte[][] npnProtocols) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Landroid/net/ssl/SSLSockets;"
                        + "->setNpnProtocols(Ljavax/net/ssl/SSLSocket;[[B)V");
    }

    /** NPN is not part of the JDK's TLS surface; kept as a named gap. */
    public static byte[][] getNpnProtocols(SSLSocket socket) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: Landroid/net/ssl/SSLSockets;"
                        + "->getNpnProtocols(Ljavax/net/ssl/SSLSocket;)[[B");
    }
}
