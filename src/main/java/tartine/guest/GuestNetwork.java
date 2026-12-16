package tartine.guest;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Proxy;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;
import java.util.Map;
import javax.net.SocketFactory;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import tartine.fw.PermissionManager;

/**
 * Android-permission gate in front of guest networking operations.
 *
 * <p>The translator rewrites DNS, socket connection, TLS, and URL operations
 * to these static methods. Ordinary network metadata remains ordinary Java;
 * an operation that can resolve a name, open a connection, or exchange data
 * first consults {@link PermissionManager#networkAllowed()}. A missing
 * {@code android.permission.INTERNET} grant is reported as an
 * {@link IOException}, matching the failure shape apps already handle on a
 * device without network access.
 *
 * <p>URL access is limited to HTTP(S). Host-file and archive URL handlers do
 * not become a route around the Vfs file bridge.
 */
public final class GuestNetwork {
    private static final java.util.logging.Logger log =
            java.util.logging.Logger.getLogger(GuestNetwork.class.getName());
    private static final String INTERNET = "android.permission.INTERNET";

    private GuestNetwork() {
    }

    /** Checks a connected socket constructor before its super call runs. */
    static String permitted(String host) throws IOException {
        requireInternet();
        return host;
    }

    /** Checks a connected socket constructor before its super call runs. */
    static InetAddress permitted(InetAddress address) throws IOException {
        requireInternet();
        return address;
    }

    /** Checks a datagram bind address before the JDK constructor runs. */
    static SocketAddress permittedDatagram(SocketAddress address)
            throws SocketException {
        requireInternet();
        return address;
    }

    private static void requireInternet() throws SocketException {
        if (!PermissionManager.networkAllowed()) {
            throw new SocketException("Permission Denial: network access is not"
                    + " available; " + INTERNET + " is not granted");
        }
    }

    private static void requireNetwork(URL url) throws IOException {
        requireInternet();
        String protocol = url.getProtocol();
        if (!"http".equalsIgnoreCase(protocol)
                && !"https".equalsIgnoreCase(protocol)) {
            throw new IOException("Tartine: URL protocol " + protocol
                    + " is not available; file access must use the guest Vfs");
        }
    }

    private static void requireNetwork(URLConnection connection)
            throws IOException {
        URL url = connection.getURL();
        if (url == null) {
            requireInternet();
        } else {
            requireNetwork(url);
        }
    }

    // DNS and address operations.

    public static InetAddress getByName(String host) throws IOException {
        requireInternet();
        return InetAddress.getByName(host);
    }

    /** Resolves every address for a guest host, logging DNS failures. */
    public static InetAddress[] getAllByName(String host) throws IOException {
        requireInternet();
        try {
            return InetAddress.getAllByName(host);
        } catch (IOException | RuntimeException failure) {
            log.info("net: DNS " + host + " failed: " + failure);
            throw failure;
        }
    }

    public static InetAddress getLocalHost() throws IOException {
        requireInternet();
        return InetAddress.getLocalHost();
    }

    public static String getHostName(InetAddress address) throws IOException {
        requireInternet();
        return address.getHostName();
    }

    public static String getHostName(InetSocketAddress address)
            throws IOException {
        requireInternet();
        return address.getHostName();
    }

    public static String getCanonicalHostName(InetAddress address)
            throws IOException {
        requireInternet();
        return address.getCanonicalHostName();
    }

    public static boolean isReachable(InetAddress address, int timeout)
            throws IOException {
        requireInternet();
        return address.isReachable(timeout);
    }

    public static boolean isReachable(InetAddress address,
            NetworkInterface networkInterface, int ttl, int timeout)
            throws IOException {
        requireInternet();
        return address.isReachable(networkInterface, ttl, timeout);
    }

    // Socket connection and data operations.

    public static void connect(Socket socket, SocketAddress endpoint)
            throws IOException {
        requireInternet();
        socket.connect(endpoint);
    }

    /** Connects a guest socket with a timeout, logging connection failures. */
    public static void connect(Socket socket, SocketAddress endpoint,
            int timeout) throws IOException {
        requireInternet();
        try {
            socket.connect(endpoint, timeout);
        } catch (IOException | RuntimeException failure) {
            log.info("net: connect " + endpoint + " failed: " + failure);
            throw failure;
        }
    }

    public static void connect(URLConnection connection) throws IOException {
        requireNetwork(connection);
        connection.connect();
    }

    public static void bind(Socket socket, SocketAddress bindpoint)
            throws IOException {
        requireInternet();
        socket.bind(bindpoint);
    }

    public static InputStream getInputStream(Socket socket) throws IOException {
        requireInternet();
        return socket.getInputStream();
    }

    /** Opens a guest URL response stream, logging the failing URL. */
    public static InputStream getInputStream(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        try {
            return connection.getInputStream();
        } catch (IOException | RuntimeException failure) {
            log.info("net: read " + connection.getURL() + " failed: " + failure);
            throw failure;
        }
    }

    public static OutputStream getOutputStream(Socket socket)
            throws IOException {
        requireInternet();
        return socket.getOutputStream();
    }

    public static OutputStream getOutputStream(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getOutputStream();
    }

    public static void sendUrgentData(Socket socket, int data)
            throws IOException {
        requireInternet();
        socket.sendUrgentData(data);
    }

    public static void shutdownInput(Socket socket) throws IOException {
        requireInternet();
        socket.shutdownInput();
    }

    public static void shutdownOutput(Socket socket) throws IOException {
        requireInternet();
        socket.shutdownOutput();
    }

    /** Sends one guest datagram after checking the current grant. */
    public static void send(DatagramSocket socket, DatagramPacket packet)
            throws IOException {
        requireInternet();
        socket.send(packet);
    }

    /** Receives one guest datagram after checking the current grant. */
    public static void receive(DatagramSocket socket, DatagramPacket packet)
            throws IOException {
        requireInternet();
        socket.receive(packet);
    }

    // Socket factories and TLS.

    public static Socket createSocket(SocketFactory factory, String host,
            int port) throws IOException {
        requireInternet();
        return factory.createSocket(host, port);
    }

    public static Socket createSocket(SocketFactory factory, String host,
            int port, InetAddress localHost, int localPort) throws IOException {
        requireInternet();
        return factory.createSocket(host, port, localHost, localPort);
    }

    public static Socket createSocket(SocketFactory factory, InetAddress host,
            int port) throws IOException {
        requireInternet();
        return factory.createSocket(host, port);
    }

    public static Socket createSocket(SocketFactory factory, InetAddress address,
            int port, InetAddress localAddress, int localPort)
            throws IOException {
        requireInternet();
        return factory.createSocket(address, port, localAddress, localPort);
    }

    public static Socket createSocket(SSLSocketFactory factory, Socket socket,
            String host, int port, boolean autoClose) throws IOException {
        requireInternet();
        return factory.createSocket(socket, host, port, autoClose);
    }

    public static Socket createSocket(SSLSocketFactory factory, Socket socket,
            InputStream consumed, boolean autoClose) throws IOException {
        requireInternet();
        return factory.createSocket(socket, consumed, autoClose);
    }

    /** Performs a guest TLS handshake, logging peer failures. */
    public static void startHandshake(SSLSocket socket) throws IOException {
        requireInternet();
        try {
            socket.startHandshake();
            log.fine("net: TLS handshake with " + socket.getRemoteSocketAddress()
                    + " established");
        } catch (IOException | RuntimeException failure) {
            log.info("net: TLS handshake with "
                    + socket.getRemoteSocketAddress() + " failed: " + failure);
            throw failure;
        }
    }

    public static SSLSession getSession(SSLSocket socket) throws IOException {
        requireInternet();
        return socket.getSession();
    }

    // HTTP(S) URLs and connections.

    /** Opens a guest URL connection behind the network permission gate. */
    public static URLConnection openConnection(URL url) throws IOException {
        requireNetwork(url);
        log.fine("net: open " + url);
        return url.openConnection();
    }

    public static URLConnection openConnection(URL url, Proxy proxy)
            throws IOException {
        requireNetwork(url);
        return url.openConnection(proxy);
    }

    public static InputStream openStream(URL url) throws IOException {
        requireNetwork(url);
        return url.openStream();
    }

    public static Object getContent(URL url) throws IOException {
        requireNetwork(url);
        return url.getContent();
    }

    public static Object getContent(URL url, Class<?>[] classes)
            throws IOException {
        requireNetwork(url);
        return url.getContent(classes);
    }

    public static Object getContent(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getContent();
    }

    public static Object getContent(URLConnection connection, Class<?>[] classes)
            throws IOException {
        requireNetwork(connection);
        return connection.getContent(classes);
    }

    public static int getContentLength(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getContentLength();
    }

    public static long getContentLengthLong(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getContentLengthLong();
    }

    public static String getContentType(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getContentType();
    }

    public static String getContentEncoding(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getContentEncoding();
    }

    public static long getExpiration(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getExpiration();
    }

    public static long getDate(URLConnection connection) throws IOException {
        requireNetwork(connection);
        return connection.getDate();
    }

    public static long getLastModified(URLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getLastModified();
    }

    public static String getHeaderField(URLConnection connection, String name)
            throws IOException {
        requireNetwork(connection);
        return connection.getHeaderField(name);
    }

    public static String getHeaderField(URLConnection connection, int index)
            throws IOException {
        requireNetwork(connection);
        return connection.getHeaderField(index);
    }

    public static Map<String, List<String>> getHeaderFields(
            URLConnection connection) throws IOException {
        requireNetwork(connection);
        return connection.getHeaderFields();
    }

    public static String getHeaderFieldKey(URLConnection connection, int index)
            throws IOException {
        requireNetwork(connection);
        return connection.getHeaderFieldKey(index);
    }

    public static int getHeaderFieldInt(URLConnection connection, String name,
            int defaultValue) throws IOException {
        requireNetwork(connection);
        return connection.getHeaderFieldInt(name, defaultValue);
    }

    public static long getHeaderFieldLong(URLConnection connection, String name,
            long defaultValue) throws IOException {
        requireNetwork(connection);
        return connection.getHeaderFieldLong(name, defaultValue);
    }

    public static long getHeaderFieldDate(URLConnection connection, String name,
            long defaultValue) throws IOException {
        requireNetwork(connection);
        return connection.getHeaderFieldDate(name, defaultValue);
    }

    public static int getResponseCode(HttpURLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getResponseCode();
    }

    public static String getResponseMessage(HttpURLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getResponseMessage();
    }

    public static InputStream getErrorStream(HttpURLConnection connection)
            throws IOException {
        requireNetwork(connection);
        return connection.getErrorStream();
    }
}
