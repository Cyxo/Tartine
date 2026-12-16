package tartine.guest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.Proxy;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.List;
import javax.net.ssl.SSLSocketFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.PermissionManager;

/** Runtime INTERNET checks at each supported host-network chokepoint. */
class GuestNetworkTest {
    private static final String PKG = "com.example.app";
    private static final String INTERNET = "android.permission.INTERNET";

    @BeforeEach
    @AfterEach
    void resetPermissions() {
        PermissionManager.reset();
    }

    private static void internet(boolean granted) {
        PermissionManager.configure(PKG,
                granted ? List.of(INTERNET) : List.of(), 36, null);
    }

    private static IOException deniedNetwork() {
        IOException denied = assertThrows(IOException.class,
                () -> GuestNetwork.getByName("example.invalid"));
        assertTrue(denied.getMessage().contains(INTERNET), denied.getMessage());
        return denied;
    }

    @Test
    void dnsAndConnectedConstructorsCheckBeforeHostWork() throws Exception {
        internet(false);
        deniedNetwork();
        assertThrows(IOException.class,
                () -> GuestNetwork.getAllByName("example.invalid"));
        assertThrows(IOException.class,
                () -> new GuestSocket("example.invalid", 80));
        assertThrows(IOException.class,
                () -> new GuestInetSocketAddress("example.invalid", 80));

        internet(true);
        assertNotNull(GuestNetwork.getByName("localhost"));
        assertNotNull(new GuestInetSocketAddress("localhost", 80).getAddress());
    }

    @Test
    void socketConnectChecksBeforeDelegate() throws Exception {
        try (RecordingSocket socket = new RecordingSocket()) {
            internet(false);
            assertThrows(IOException.class,
                    () -> GuestNetwork.connect(socket, null));
            assertEquals(0, socket.connectCalls);

            internet(true);
            GuestNetwork.connect(socket, null, 10);
            assertEquals(1, socket.connectCalls);
        }
    }

    @Test
    void datagramExchangeChecksBeforeDelegate() throws Exception {
        internet(false);
        assertThrows(IOException.class, () -> new GuestDatagramSocket(0));
        try (RecordingDatagramSocket socket = new RecordingDatagramSocket()) {
            DatagramPacket packet = new DatagramPacket(new byte[1], 1);
            assertThrows(IOException.class,
                    () -> GuestNetwork.send(socket, packet));
            assertThrows(IOException.class,
                    () -> GuestNetwork.receive(socket, packet));
            assertEquals(0, socket.sendCalls);
            assertEquals(0, socket.receiveCalls);

            internet(true);
            GuestNetwork.send(socket, packet);
            GuestNetwork.receive(socket, packet);
            assertEquals(1, socket.sendCalls);
            assertEquals(1, socket.receiveCalls);
        }
        try (GuestDatagramSocket socket = new GuestDatagramSocket(0)) {
            assertTrue(socket.isBound());
        }
    }

    @Test
    void plainAndTlsFactoriesCheckBeforeDelegate() throws Exception {
        RecordingSslSocketFactory factory = new RecordingSslSocketFactory();
        try (Socket socket = new Socket()) {
            internet(false);
            assertThrows(IOException.class, () -> GuestNetwork.createSocket(
                    factory, "example.invalid", 443));
            assertThrows(IOException.class,
                    () -> GuestNetwork.createSocket(factory, socket,
                            "example.invalid", 443, true));
            assertThrows(IOException.class,
                    () -> GuestNetwork.startHandshake(null));
            assertEquals(0, factory.calls);

            internet(true);
            assertNull(GuestNetwork.createSocket(
                    factory, "example.invalid", 443));
            assertNull(GuestNetwork.createSocket(factory, socket,
                    "example.invalid", 443, true));
            assertEquals(2, factory.calls);
        }
    }

    @Test
    void httpUrlChecksPermissionAndRejectsHostFileHandlers() throws Exception {
        RecordingHandler handler = new RecordingHandler();
        URL http = url("http://example.invalid/", handler);
        internet(false);
        assertThrows(IOException.class, () -> GuestNetwork.openConnection(http));
        assertEquals(0, handler.openCalls);

        internet(true);
        URLConnection connection = GuestNetwork.openConnection(http);
        assertEquals(1, handler.openCalls);
        internet(false);
        assertThrows(IOException.class, () -> GuestNetwork.connect(connection));
        assertEquals(0, ((RecordingConnection) connection).connectCalls);
        internet(true);
        GuestNetwork.connect(connection);
        assertEquals(1, ((RecordingConnection) connection).connectCalls);

        URL file = url("file:///host/secret", handler);
        assertThrows(IOException.class, () -> GuestNetwork.openConnection(file));
        assertEquals(1, handler.openCalls);
    }

    @SuppressWarnings("deprecation") // custom handler is the network test seam
    private static URL url(String value, URLStreamHandler handler)
            throws MalformedURLException {
        return new URL(null, value, handler);
    }

    private static final class RecordingSocket extends Socket {
        private int connectCalls;

        @Override
        public void connect(SocketAddress endpoint) {
            connectCalls++;
        }

        @Override
        public void connect(SocketAddress endpoint, int timeout) {
            connectCalls++;
        }
    }

    private static final class RecordingDatagramSocket extends DatagramSocket {
        private int sendCalls;
        private int receiveCalls;

        RecordingDatagramSocket() throws IOException {
            super((SocketAddress) null);
        }

        @Override
        public void send(DatagramPacket packet) {
            sendCalls++;
        }

        @Override
        public void receive(DatagramPacket packet) {
            receiveCalls++;
        }
    }

    private static final class RecordingSslSocketFactory extends SSLSocketFactory {
        private int calls;

        @Override
        public String[] getDefaultCipherSuites() {
            return new String[0];
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return new String[0];
        }

        @Override
        public Socket createSocket(String host, int port) {
            calls++;
            return null;
        }

        @Override
        public Socket createSocket(String host, int port,
                InetAddress localHost, int localPort) {
            calls++;
            return null;
        }

        @Override
        public Socket createSocket(InetAddress host, int port) {
            calls++;
            return null;
        }

        @Override
        public Socket createSocket(InetAddress address, int port,
                InetAddress localAddress, int localPort) {
            calls++;
            return null;
        }

        @Override
        public Socket createSocket(Socket socket, String host, int port,
                boolean autoClose) {
            calls++;
            return null;
        }
    }

    private static final class RecordingHandler extends URLStreamHandler {
        private int openCalls;

        @Override
        protected URLConnection openConnection(URL url) {
            openCalls++;
            return new RecordingConnection(url);
        }

        @Override
        protected URLConnection openConnection(URL url, Proxy proxy) {
            return openConnection(url);
        }
    }

    private static final class RecordingConnection extends URLConnection {
        private int connectCalls;

        RecordingConnection(URL url) {
            super(url);
        }

        @Override
        public void connect() {
            connectCalls++;
            connected = true;
        }
    }
}
