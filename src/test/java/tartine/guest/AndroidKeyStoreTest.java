package tartine.guest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.security.keystore.KeyGenParameterSpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.stream.Stream;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppFiles;
import tartine.fw.PackageConfig;

/** AndroidKeyStore behavior without requiring a TPM in the unit-test suite. */
class AndroidKeyStoreTest {
    @TempDir
    Path temp;

    private final SecureRandom random = new SecureRandom();

    @AfterEach
    void resetSeams() {
        AndroidKeyStoreBackend.resetForTests();
        AppFiles.reset();
        PackageConfig.reset();
    }

    @Test
    void generatedAesKeyIsStoredAndUsableWithAndroidPadding() throws Exception {
        // No AppFiles directory selects the cross-platform in-memory fallback,
        // so this test never touches the host TPM or writes key material.
        PackageConfig.install("com.example.app", 36, 0);
        AndroidKeyStoreBackend.resetForTests();

        KeyStore store = GuestCrypto.getKeyStoreInstance("AndroidKeyStore");
        store.load(null);
        KeyGenerator generator = GuestCrypto.getKeyGenerator("AES");
        generator.init(new KeyGenParameterSpec.Builder("token-key", 3)
                .setBlockModes("CBC")
                .setEncryptionPaddings("PKCS7Padding")
                .build());
        SecretKey generated = generator.generateKey();

        assertSame(generated, store.getKey("token-key", null));
        KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry)
                store.getEntry("token-key", null);
        assertNotNull(entry);
        assertEquals("AES", entry.getSecretKey().getAlgorithm());
        assertTrue(store.containsAlias("token-key"));
        assertEquals(1, store.size());

        byte[] iv = new byte[16];
        random.nextBytes(iv);
        byte[] plaintext = "secret".getBytes(StandardCharsets.UTF_8);
        Cipher cipher = GuestCrypto.getInstance("AES/CBC/PKCS7Padding");
        cipher.init(Cipher.ENCRYPT_MODE, generated, new IvParameterSpec(iv));
        byte[] encrypted = cipher.doFinal(plaintext);
        cipher.init(Cipher.DECRYPT_MODE, generated, new IvParameterSpec(iv));
        assertArrayEquals(plaintext, cipher.doFinal(encrypted));

        store.deleteEntry("token-key");
        assertFalse(store.containsAlias("token-key"));
        assertNull(store.getEntry("token-key", null));
    }

    @Test
    void persistentBackendReloadsOnlyWrappedKeys() throws Exception {
        ReversingProtector protector = new ReversingProtector();
        Path directory = temp.resolve("keystore");
        AndroidKeyStoreBackend first =
                new AndroidKeyStoreBackend(directory, protector);
        byte[] keyBytes = new byte[32];
        random.nextBytes(keyBytes);
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        first.putKey("alias", key);

        Path stored;
        try (Stream<Path> files = Files.list(directory)) {
            stored = files.findFirst().orElseThrow();
        }
        byte[] persisted = Files.readAllBytes(stored);
        assertFalse(Arrays.equals(key.getEncoded(), persisted));
        assertArrayEquals(key.getEncoded(), protector.unwrap(persisted));

        AndroidKeyStoreBackend second =
                new AndroidKeyStoreBackend(directory, protector);
        second.load();
        assertArrayEquals(key.getEncoded(),
                second.getKey("alias").getEncoded());
        assertTrue(second.containsAlias("alias"));
    }

    /** Deterministic reversible protection for persistence tests. */
    private static final class ReversingProtector
            implements AndroidKeyStoreBackend.Protector {
        @Override
        public byte[] wrap(byte[] key) throws GeneralSecurityException {
            return reverse(key);
        }

        @Override
        public byte[] unwrap(byte[] wrapped) throws GeneralSecurityException {
            return reverse(wrapped);
        }

        @Override
        public boolean isPersistent() {
            return true;
        }

        private static byte[] reverse(byte[] input) {
            byte[] output = input.clone();
            for (int left = 0, right = output.length - 1; left < right;
                    left++, right--) {
                byte swap = output[left];
                output[left] = output[right];
                output[right] = swap;
            }
            return output;
        }
    }
}
