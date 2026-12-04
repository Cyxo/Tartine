package android.net.http;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;
import javax.net.ssl.X509TrustManager;

/**
 * AOSP {@code android.net.http.X509TrustManagerExtensions}.
 *
 * <p>OkHttp's {@code AndroidCertificateChainCleaner} uses the extensions to
 * validate and order a presented chain. Tartine's TLS is the host JDK's, so
 * validation delegates to the wrapped {@link X509TrustManager}; the JDK has
 * no Conscrypt chain-cleaning pass, so the validated chain is returned in
 * presentation order (a valid, already server-ordered chain is unchanged).
 */
public class X509TrustManagerExtensions {
    private final X509TrustManager mDelegate;

    public X509TrustManagerExtensions(X509TrustManager delegate) {
        if (delegate == null) {
            throw new NullPointerException("delegate");
        }
        mDelegate = delegate;
    }

    /**
     * AOSP checkServerTrusted(chain, authType, host): validate the chain and
     * return the cleaned chain. Hostname verification itself is performed by
     * the JDK's TLS endpoint identification during the handshake.
     */
    public List<X509Certificate> checkServerTrusted(X509Certificate[] chain,
            String authType, String host) throws CertificateException {
        mDelegate.checkServerTrusted(chain, authType);
        return Arrays.asList(chain);
    }

    /** AOSP isUserAddedCertificate: the shell has no user-added CA store. */
    public boolean isUserAddedCertificate(X509Certificate cert) {
        return false;
    }

    /** AOSP isKnownRoot; the JDK trust store answer is not exposed here. */
    public boolean isKnownRoot(X509Certificate cert) {
        return false;
    }
}
