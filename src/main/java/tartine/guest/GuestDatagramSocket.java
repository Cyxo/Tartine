package tartine.guest;

import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.SocketException;

/**
 * Datagram socket allocated by translated guest code.
 *
 * <p>Every constructor checks {@code INTERNET} before the JDK can bind a host
 * port. Packet exchange is mediated separately by {@link GuestNetwork}.
 */
public final class GuestDatagramSocket extends DatagramSocket {
    public GuestDatagramSocket() throws SocketException {
        super(GuestNetwork.permittedDatagram(new InetSocketAddress(0)));
    }

    public GuestDatagramSocket(int port) throws SocketException {
        super(GuestNetwork.permittedDatagram(new InetSocketAddress(port)));
    }

    public GuestDatagramSocket(int port, InetAddress address) throws SocketException {
        super(GuestNetwork.permittedDatagram(new InetSocketAddress(address, port)));
    }

    public GuestDatagramSocket(SocketAddress address) throws SocketException {
        super(GuestNetwork.permittedDatagram(address));
    }
}
