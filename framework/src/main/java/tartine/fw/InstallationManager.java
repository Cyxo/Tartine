package tartine.fw;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Installed-app translation cache and key store.
 *
 * <p>One directory per package lives under the host's installations root
 * (the runtime configures it as {@code <Tartine root>/installations}). The
 * directory holds the whole-app translated classes ({@code classes.jar}) and
 * the metadata that makes the cache valid: the APK's SHA-256, the translator
 * semver and the signer certificate digest. A run reuses the JAR only when
 * the APK and translator match; an unseen package, a changed APK, a missing
 * signer digest, or a translator change triggers a fresh install.
 *
 * <p>The manager is deliberately metadata-only: it never loads DEX, emits
 * bytecode or verifies signatures, so the framework module stays independent
 * of {@code tartine.tx} and {@code tartine.apk}. The host installer verifies
 * the APK, writes the JAR through {@link #jar(String)}, then calls
 * {@link #save} to record the key after the write succeeds. Metadata is
 * written atomically (temp file, then move), so a crash never leaves a
 * half-written key that would make a partial JAR look current.
 */
public final class InstallationManager {
    private static final Logger log =
            Logger.getLogger(InstallationManager.class.getName());

    private static final Object LOCK = new Object();

    /** Metadata file inside each per-package installation directory. */
    private static final String METADATA = "install.properties";

    /** Translated class archive inside each per-package directory. */
    private static final String JAR = "classes.jar";

    private static final int HASH_BUFFER = 64 * 1024;

    private static final String[] WINDOWS_RESERVED = {
        "con", "prn", "aux", "nul",
        "com1", "com2", "com3", "com4", "com5", "com6", "com7", "com8",
        "com9", "lpt1", "lpt2", "lpt3", "lpt4", "lpt5", "lpt6", "lpt7",
        "lpt8", "lpt9"
    };

    /** Root of every per-package installation directory. */
    private static volatile Path installationsRoot;

    private InstallationManager() {
    }

    /**
     * One installed translation. {@code apkSha256} and
     * {@code translatorVersion} are the install key; {@code signerSha256} is
     * the trust anchor recorded on the first install, and the remaining values
     * are diagnostics and progress summary.
     */
    public record Installed(String packageName, Path directory, Path jar,
            String apkSha256, String translatorVersion, String signerSha256,
            int installedClasses, int skippedClasses, long installedAt) {

        /**
         * Whether this install matches the current APK and translator. A
         * legacy install without a signer digest is never current: the host
         * must verify the APK and reinstall to record one.
         */
        public boolean current(String apkHash, String version) {
            return apkHash != null && apkHash.equalsIgnoreCase(apkSha256)
                    && version != null && version.equals(translatorVersion)
                    && signerSha256 != null && !signerSha256.isBlank();
        }

        /** Whether the recorded signer digest equals {@code digest}. */
        public boolean signerMatches(String digest) {
            return digest != null && signerSha256 != null
                    && signerSha256.equalsIgnoreCase(digest);
        }
    }

    /**
     * Points the manager at the host installations root (for example
     * {@code <Tartine root>/installations}). Called once at startup.
     */
    public static void configure(Path root) {
        synchronized (LOCK) {
            installationsRoot = root;
        }
    }

    /** Test seam: forget the root and every cached lookup. */
    public static void reset() {
        synchronized (LOCK) {
            installationsRoot = null;
        }
    }

    /** The configured installations root, or {@code null} before startup. */
    public static Path root() {
        return installationsRoot;
    }

    /**
     * The per-package installation directory. Package names are sanitized to
     * a single filesystem-safe segment; invalid or empty names map to
     * {@code app}, never to a parent directory or a Windows device name.
     */
    public static Path directory(String appPackage) {
        return configuredRoot().resolve(directoryName(appPackage));
    }

    /** The translated class archive for a package. */
    public static Path jar(String appPackage) {
        return directory(appPackage).resolve(JAR);
    }

    /** The installation metadata file for a package. */
    public static Path metadata(String appPackage) {
        return directory(appPackage).resolve(METADATA);
    }

    /**
     * The stored installation for a package, or {@code null} when the
     * package has never been installed (or its metadata is unreadable).
     */
    public static Installed find(String appPackage) {
        Path root = installationsRoot;
        if (root == null) {
            return null;
        }
        Path dir = root.resolve(directoryName(appPackage));
        Path file = dir.resolve(METADATA);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(file,
                StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException | RuntimeException e) {
            log.fine("installation metadata unreadable: " + file + ": " + e);
            return null;
        }
        String hash = props.getProperty("apk.sha256");
        String version = props.getProperty("translator.version");
        if (hash == null || hash.isBlank()
                || version == null || version.isBlank()) {
            return null;
        }
        return new Installed(appPackage, dir, dir.resolve(JAR), hash, version,
                props.getProperty("signer.sha256"),
                parseInt(props.getProperty("classes.installed")),
                parseInt(props.getProperty("classes.skipped")),
                parseLong(props.getProperty("installed.at")));
    }

    /**
     * Whether the package has a current install: matching APK hash,
     * translator version and recorded signer digest, plus the translated JAR
     * on disk.
     */
    public static boolean isCurrent(String appPackage, String apkSha256,
            String translatorVersion) {
        Installed installed = find(appPackage);
        return installed != null
                && installed.current(apkSha256, translatorVersion)
                && Files.isRegularFile(installed.jar());
    }

    /**
     * Records a completed installation and returns the stored view. The JAR
     * must already have been moved into place by the installer; this method
     * only publishes the key atomically. {@code signerSha256} is the verified
     * APK signer digest set (lowercase hex, comma-separated for multi-signer
     * APKs).
     */
    public static Installed save(String appPackage, String apkSha256,
            String translatorVersion, String signerSha256,
            int installedClasses, int skippedClasses) throws IOException {
        if (apkSha256 == null || apkSha256.isBlank()) {
            throw new IllegalArgumentException("missing APK hash");
        }
        if (translatorVersion == null || translatorVersion.isBlank()) {
            throw new IllegalArgumentException("missing translator version");
        }
        if (signerSha256 == null || signerSha256.isBlank()) {
            throw new IllegalArgumentException("missing APK signer digest");
        }
        String signer = signerSha256.toLowerCase(Locale.ROOT);
        Path dir = directory(appPackage);
        Files.createDirectories(dir);
        long installedAt = System.currentTimeMillis();
        Properties props = new Properties();
        props.setProperty("package", appPackage == null ? "" : appPackage);
        props.setProperty("apk.sha256", apkSha256.toLowerCase(Locale.ROOT));
        props.setProperty("translator.version", translatorVersion);
        props.setProperty("signer.sha256", signer);
        props.setProperty("classes.installed",
                Integer.toString(Math.max(0, installedClasses)));
        props.setProperty("classes.skipped",
                Integer.toString(Math.max(0, skippedClasses)));
        props.setProperty("installed.at", Long.toString(installedAt));
        writeAtomically(dir.resolve(METADATA), props);
        return new Installed(appPackage, dir, dir.resolve(JAR),
                apkSha256.toLowerCase(Locale.ROOT), translatorVersion, signer,
                Math.max(0, installedClasses), Math.max(0, skippedClasses),
                installedAt);
    }

    /** Streaming SHA-256 of a file, lowercase hexadecimal. */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
        byte[] buffer = new byte[HASH_BUFFER];
        try (InputStream in = Files.newInputStream(file)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
        }
        StringBuilder hex = new StringBuilder(digest.getDigestLength() * 2);
        for (byte value : digest.digest()) {
            hex.append(Character.forDigit((value >> 4) & 0xF, 16));
            hex.append(Character.forDigit(value & 0xF, 16));
        }
        return hex.toString();
    }

    /** One filesystem-safe directory name for a package. */
    static String directoryName(String appPackage) {
        if (appPackage == null || appPackage.isEmpty()) {
            return "app";
        }
        StringBuilder safe = new StringBuilder(appPackage.length());
        for (int index = 0; index < appPackage.length(); index++) {
            char c = appPackage.charAt(index);
            boolean keep = c >= 'a' && c <= 'z'
                    || c >= 'A' && c <= 'Z'
                    || c >= '0' && c <= '9'
                    || c == '.' || c == '_' || c == '-';
            safe.append(keep ? c : '_');
        }
        String name = safe.toString();
        if (name.equals(".") || name.equals("..") || name.isBlank()) {
            return "app";
        }
        // Windows drops trailing dots and spaces from directory names; keep
        // the cached directory addressable by appending an inert character.
        while (name.endsWith(".")) {
            name += "_";
        }
        String lower = name.toLowerCase(Locale.ROOT);
        int dot = lower.indexOf('.');
        String stem = dot < 0 ? lower : lower.substring(0, dot);
        if (Arrays.asList(WINDOWS_RESERVED).contains(stem)) {
            name = "_" + name;
        }
        return name;
    }

    private static Path configuredRoot() {
        Path root = installationsRoot;
        if (root == null) {
            throw new IllegalStateException(
                    "InstallationManager.configure was not called");
        }
        return root;
    }

    private static void writeAtomically(Path target, Properties props)
            throws IOException {
        Path parent = target.getParent();
        Path temp = Files.createTempFile(parent, "install-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp,
                    StandardCharsets.UTF_8)) {
                props.store(writer, "Tartine installation");
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static int parseInt(String value) {
        if (value == null) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static long parseLong(String value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Math.max(0L, Long.parseLong(value.trim()));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
