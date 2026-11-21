package tartine.guest;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;

/**
 * Guest socket address whose resolving String constructor checks
 * {@code INTERNET} before the JDK performs DNS. Constructors from an already
 * resolved address, or for the wildcard local address, remain ungated.
 */
public final class GuestInetSocketAddress extends InetSocketAddress {
    private static final long serialVersionUID = 1L;

    public GuestInetSocketAddress(int port) {
        super(port);
    }

    public GuestInetSocketAddress(InetAddress address, int port) {
        super(address, port);
    }

    public GuestInetSocketAddress(String hostname, int port) throws IOException {
        super(GuestNetwork.permitted(hostname), port);
    }
}
