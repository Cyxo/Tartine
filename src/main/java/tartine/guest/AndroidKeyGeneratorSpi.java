package tartine.guest;

import android.security.keystore.KeyGenParameterSpec;
import java.security.InvalidAlgorithmParameterException;
import java.security.KeyStoreException;
import java.security.ProviderException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Arrays;
import javax.crypto.KeyGeneratorSpi;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/** AES key generation, including AndroidKeyStore's KeyGenParameterSpec. */
final class AndroidKeyGeneratorSpi extends KeyGeneratorSpi {
    private final AndroidKeyStoreBackend backend;
    private String alias;
    private int keySize = 256;
    private SecureRandom random = new SecureRandom();

    AndroidKeyGeneratorSpi(AndroidKeyStoreBackend backend) {
        this.backend = backend;
    }

    @Override
    protected void engineInit(SecureRandom random) {
        alias = null;
        keySize = 256;
        this.random = randomOrDefault(random);
    }

    @Override
    protected void engineInit(AlgorithmParameterSpec spec, SecureRandom random)
            throws InvalidAlgorithmParameterException {
        if (!(spec instanceof KeyGenParameterSpec androidSpec)) {
            throw new InvalidAlgorithmParameterException(
                    "Expected android.security.keystore.KeyGenParameterSpec");
        }
        alias = androidSpec.getKeystoreAlias();
        int requestedSize = androidSpec.getKeySize();
        if (requestedSize > 0) {
            checkKeySize(requestedSize);
            keySize = requestedSize;
        }
        this.random = randomOrDefault(random);
    }

    @Override
    protected void engineInit(int keySize, SecureRandom random) {
        checkKeySize(keySize);
        alias = null;
        this.keySize = keySize;
        this.random = randomOrDefault(random);
    }

    @Override
    protected SecretKey engineGenerateKey() {
        byte[] encoded = new byte[keySize / 8];
        random.nextBytes(encoded);
        SecretKeySpec key = new SecretKeySpec(encoded, "AES");
        if (alias != null) {
            try {
                backend.putKey(alias, key);
            } catch (KeyStoreException e) {
                throw new ProviderException("Cannot save generated key", e);
            }
        }
        Arrays.fill(encoded, (byte) 0);
        return key;
    }

    private static SecureRandom randomOrDefault(SecureRandom random) {
        return random == null ? new SecureRandom() : random;
    }

    private static void checkKeySize(int size) {
        if (size != 128 && size != 192 && size != 256) {
            throw new IllegalArgumentException("AES key size must be 128, 192 or 256");
        }
    }
}
