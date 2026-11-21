package tartine.guest;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.Socket;

/**
 * Socket allocated by translated guest code.
 *
 * <p>Constructors that connect immediately check {@code INTERNET} in a super
 * argument, before the JDK constructor can resolve a name or open a socket.
 * Unconnected constructors need no permission; their later {@code connect}
 * call is rewritten to {@link GuestNetwork}.
 */
@SuppressWarnings("deprecation") // Android still exposes the stream constructors
public final class GuestSocket extends Socket {
    public GuestSocket() {
        super();
    }

    public GuestSocket(Proxy proxy) {
        super(proxy);
    }

    public GuestSocket(String host, int port) throws IOException {
        super(GuestNetwork.permitted(host), port);
    }

    public GuestSocket(InetAddress address, int port) throws IOException {
        super(GuestNetwork.permitted(address), port);
    }

    public GuestSocket(String host, int port, InetAddress localAddress,
            int localPort) throws IOException {
        super(GuestNetwork.permitted(host), port, localAddress, localPort);
    }

    public GuestSocket(InetAddress address, int port, InetAddress localAddress,
            int localPort) throws IOException {
        super(GuestNetwork.permitted(address), port, localAddress, localPort);
    }

    public GuestSocket(String host, int port, boolean stream) throws IOException {
        super(GuestNetwork.permitted(host), port, stream);
    }

    public GuestSocket(InetAddress address, int port, boolean stream)
            throws IOException {
        super(GuestNetwork.permitted(address), port, stream);
    }
}
