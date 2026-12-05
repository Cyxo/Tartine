package tartine.guest;

import com.sun.jna.Platform;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStoreException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import tartine.fw.AppFiles;
import tartine.fw.PackageConfig;

/**
 * Shared per-application AndroidKeyStore state.
 *
 * <p>On Windows with a usable TPM, a per-package RSA key in the Microsoft
 * Platform Crypto Provider wraps every persisted AES key with RSA-OAEP-SHA256.
 * Only wrapped bytes are written below the app's Tartine data directory. If no
 * TPM is available, entries remain in memory for the current process and are
 * never written unprotected to disk.
 */
// KeyStoreSpi exposes java.util.Date in its public API; Instant cannot be used.
@SuppressWarnings("PMD.ReplaceJavaUtilDate")
final class AndroidKeyStoreBackend {
    private static final Logger log =
            Logger.getLogger(AndroidKeyStoreBackend.class.getName());
    private static final String STORE_DIRECTORY = "android-keystore";
    private static final String KEY_SUFFIX = ".key";

    private static AndroidKeyStoreBackend current;

    private final Path directory;
    private final Protector protector;
    private final Map<String, SecretKey> keys = new ConcurrentHashMap<>();
    private final Map<String, Date> creationDates = new ConcurrentHashMap<>();
    private volatile boolean loaded;

    AndroidKeyStoreBackend(Path directory, Protector protector) {
        this.directory = directory;
        this.protector = protector;
    }

    /** The launched app's backend; Tartine runs one guest app per process. */
    static synchronized AndroidKeyStoreBackend current() throws KeyStoreException {
        if (current == null) {
            current = create(PackageConfig.packageName(), AppFiles.dataDir());
        }
        return current;
    }

    /** Test seam: drop process-local keys and backend selection. */
    static synchronized void resetForTests() {
        current = null;
    }

    private static AndroidKeyStoreBackend create(String packageName, Path dataDir)
            throws KeyStoreException {
        Path directory = dataDir == null ? null
                : dataDir.resolve(STORE_DIRECTORY);
        if (directory != null && Platform.isWindows()) {
            try {
                String keyName = "Tartine-" + sanitize(packageName) + "-wrap";
                return new AndroidKeyStoreBackend(directory,
                        new TpmProtector(keyName));
            } catch (GeneralSecurityException | RuntimeException | LinkageError e) {
                log.log(Level.WARNING,
                        "AndroidKeyStore: TPM unavailable; keys stay in memory", e);
            }
        }
        return new AndroidKeyStoreBackend(directory, new MemoryProtector());
    }

    private static String sanitize(String packageName) {
        String value = packageName == null || packageName.isEmpty()
                ? "default" : packageName;
        return value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    synchronized void load() throws KeyStoreException {
        if (loaded) {
            return;
        }
        if (directory == null || !protector.isPersistent()) {
            loaded = true;
            return;
        }
        try {
            Files.createDirectories(directory);
            try (DirectoryStream<Path> files =
                    Files.newDirectoryStream(directory, "*" + KEY_SUFFIX)) {
                for (Path file : files) {
                    loadEntry(file);
                }
            }
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            throw new KeyStoreException("Cannot load AndroidKeyStore", e);
        }
        loaded = true;
    }

    private void loadEntry(Path file) throws IOException, GeneralSecurityException {
        Path filename = file.getFileName();
        if (filename == null) {
            return;
        }
        String name = filename.toString();
        String encodedAlias = name.substring(0,
                name.length() - KEY_SUFFIX.length());
        String alias = new String(Base64.getUrlDecoder().decode(encodedAlias),
                StandardCharsets.UTF_8);
        byte[] unwrapped = protector.unwrap(Files.readAllBytes(file));
        keys.put(alias, new SecretKeySpec(unwrapped, "AES"));
        creationDates.put(alias, new Date(Files.getLastModifiedTime(file).toMillis()));
    }

    synchronized SecretKey getKey(String alias) {
        return keys.get(alias);
    }

    synchronized Date getCreationDate(String alias) {
        Date date = creationDates.get(alias);
        return date == null ? null : new Date(date.getTime());
    }

    synchronized List<String> aliases() {
        return new ArrayList<>(keys.keySet());
    }

    synchronized boolean containsAlias(String alias) {
        return keys.containsKey(alias);
    }

    synchronized void putKey(String alias, SecretKey key) throws KeyStoreException {
        if (alias == null || alias.isEmpty()) {
            throw new KeyStoreException("alias must not be empty");
        }
        byte[] encoded = key.getEncoded();
        if (encoded == null) {
            throw new KeyStoreException("key has no exportable encoding");
        }
        try {
            byte[] wrapped = protector.wrap(encoded);
            if (directory != null && protector.isPersistent()) {
                Files.createDirectories(directory);
                Files.write(entryPath(alias), wrapped);
            }
            keys.put(alias, key);
            creationDates.put(alias, new Date());
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            throw new KeyStoreException("Cannot save AndroidKeyStore entry", e);
        }
    }

    synchronized void deleteEntry(String alias) throws KeyStoreException {
        keys.remove(alias);
        creationDates.remove(alias);
        if (directory != null && protector.isPersistent()) {
            try {
                Files.deleteIfExists(entryPath(alias));
            } catch (IOException e) {
                throw new KeyStoreException("Cannot delete AndroidKeyStore entry", e);
            }
        }
    }

    private Path entryPath(String alias) {
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(alias.getBytes(StandardCharsets.UTF_8));
        return directory.resolve(encoded + KEY_SUFFIX);
    }

    /** Key protection boundary, replaceable by an in-memory test protector. */
    interface Protector {
        byte[] wrap(byte[] key) throws GeneralSecurityException;

        byte[] unwrap(byte[] wrapped) throws GeneralSecurityException;

        boolean isPersistent();
    }

    /** TPM-backed protector; only wrapped key blobs leave this object. */
    private static final class TpmProtector implements Protector {
        private final WindowsTpm tpm;

        TpmProtector(String keyName) throws GeneralSecurityException {
            tpm = new WindowsTpm(keyName);
        }

        @Override
        public byte[] wrap(byte[] key) throws GeneralSecurityException {
            return tpm.wrap(key);
        }

        @Override
        public byte[] unwrap(byte[] wrapped) throws GeneralSecurityException {
            return tpm.unwrap(wrapped);
        }

        @Override
        public boolean isPersistent() {
            return true;
        }
    }

    /** Safe fallback: process-local entries, never persisted in plaintext. */
    private static final class MemoryProtector implements Protector {
        @Override
        public byte[] wrap(byte[] key) {
            return key.clone();
        }

        @Override
        public byte[] unwrap(byte[] wrapped) {
            return wrapped.clone();
        }

        @Override
        public boolean isPersistent() {
            return false;
        }
    }
}
