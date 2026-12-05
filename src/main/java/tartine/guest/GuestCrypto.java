package tartine.guest;

import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.Provider;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;

/**
 * Android cryptography compatibility entry points used by translated code.
 *
 * <p>Cipher transformations accept Android's {@code None} RSA mode and
 * {@code PKCS7Padding} alias. AndroidKeyStore requests are answered by a JCA
 * store whose AES keys are TPM-wrapped at rest when Windows CNG exposes a TPM;
 * generated keys otherwise retain the host JCE behavior.
 */
// The overloads mirror the JCA Cipher/KeyStore/KeyGenerator factory APIs.
@SuppressWarnings("PMD.SingleMethodSingleton")
public final class GuestCrypto {
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String AES = "AES";
    private static final Provider PROVIDER = new TartineCryptoProvider();

    private GuestCrypto() {
    }

    public static Cipher getInstance(String transformation)
            throws NoSuchAlgorithmException, NoSuchPaddingException {
        return Cipher.getInstance(normalize(transformation));
    }

    public static Cipher getInstance(String transformation, String provider)
            throws NoSuchAlgorithmException, NoSuchProviderException,
            NoSuchPaddingException {
        return Cipher.getInstance(normalize(transformation), provider);
    }

    public static Cipher getInstance(String transformation, Provider provider)
            throws NoSuchAlgorithmException, NoSuchPaddingException {
        return Cipher.getInstance(normalize(transformation), provider);
    }

    /** AndroidKeyStore or an ordinary host JCA KeyStore. */
    public static KeyStore getKeyStoreInstance(String type)
            throws KeyStoreException {
        if (ANDROID_KEYSTORE.equals(type)) {
            return androidKeyStore();
        }
        return KeyStore.getInstance(type);
    }

    /** Resolves a KeyStore by type and provider name. */
    public static KeyStore getKeyStoreInstance(String type, String provider)
            throws KeyStoreException, NoSuchProviderException {
        if (ANDROID_KEYSTORE.equals(type)
                && (ANDROID_KEYSTORE.equals(provider)
                        || PROVIDER.getName().equals(provider))) {
            return androidKeyStore();
        }
        return KeyStore.getInstance(type, provider);
    }

    /** Resolves a KeyStore by type and provider instance. */
    public static KeyStore getKeyStoreInstance(String type, Provider provider)
            throws KeyStoreException {
        if (ANDROID_KEYSTORE.equals(type) && provider == PROVIDER) {
            return androidKeyStore();
        }
        return KeyStore.getInstance(type, provider);
    }

    /** Creates a key generator; AES accepts AndroidKeyStore parameters. */
    public static KeyGenerator getKeyGenerator(String algorithm)
            throws NoSuchAlgorithmException {
        if (AES.equalsIgnoreCase(algorithm)) {
            return androidKeyGenerator();
        }
        return KeyGenerator.getInstance(algorithm);
    }

    /** Creates a key generator from a named provider. */
    public static KeyGenerator getKeyGenerator(String algorithm, String provider)
            throws NoSuchAlgorithmException, NoSuchProviderException {
        if (AES.equalsIgnoreCase(algorithm)
                && (ANDROID_KEYSTORE.equals(provider)
                        || PROVIDER.getName().equals(provider))) {
            return androidKeyGenerator();
        }
        return KeyGenerator.getInstance(algorithm, provider);
    }

    /** Creates a key generator from a provider instance. */
    public static KeyGenerator getKeyGenerator(String algorithm, Provider provider)
            throws NoSuchAlgorithmException {
        if (AES.equalsIgnoreCase(algorithm) && provider == PROVIDER) {
            return androidKeyGenerator();
        }
        return KeyGenerator.getInstance(algorithm, provider);
    }

    private static KeyStore androidKeyStore() throws KeyStoreException {
        return new TartineAndroidKeyStore(
                new AndroidKeyStoreSpi(AndroidKeyStoreBackend.current()));
    }

    private static KeyGenerator androidKeyGenerator()
            throws NoSuchAlgorithmException {
        try {
            return new TartineAndroidKeyGenerator(new AndroidKeyGeneratorSpi(
                    AndroidKeyStoreBackend.current()));
        } catch (KeyStoreException e) {
            throw new NoSuchAlgorithmException("AndroidKeyStore is unavailable", e);
        }
    }

    /**
     * Maps Android spellings to the host provider's spellings. Algorithm,
     * mode, padding and any further components otherwise pass through.
     */
    static String normalize(String transformation) {
        if (transformation == null) {
            return null;
        }
        String[] parts = transformation.split("/", -1);
        boolean changed = false;
        if (parts.length >= 2 && parts[1].equalsIgnoreCase("None")) {
            parts[1] = "ECB";
            changed = true;
        }
        if (parts.length >= 3 && parts[2].equalsIgnoreCase("PKCS7Padding")) {
            parts[2] = "PKCS5Padding";
            changed = true;
        }
        return changed ? String.join("/", parts) : transformation;
    }

    /** Provider identity exposed by the unregistered JCA wrappers. */
    private static final class TartineCryptoProvider extends Provider {
        private static final long serialVersionUID = 1L;

        TartineCryptoProvider() {
            super("TartineAndroidKeyStore", "1.0",
                    "Tartine TPM-protected AndroidKeyStore");
        }
    }

    /** JCA requires a Provider even when the SPI is constructed directly. */
    private static final class TartineAndroidKeyStore extends KeyStore {
        TartineAndroidKeyStore(AndroidKeyStoreSpi spi) {
            super(spi, PROVIDER, ANDROID_KEYSTORE);
        }
    }

    /** Direct-SPI AES generator, avoiding global JCA provider registration. */
    private static final class TartineAndroidKeyGenerator extends KeyGenerator {
        TartineAndroidKeyGenerator(AndroidKeyGeneratorSpi spi) {
            super(spi, PROVIDER, AES);
        }
    }
}
