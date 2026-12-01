package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Install-key, path-sanitization and metadata persistence pins. */
class InstallationManagerTest {
    private static final String PKG = "com.example.app";
    private static final String HASH =
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    private static final String VERSION = "0.2.0";
    private static final String SIGNER =
            "cc7933ae4d841f7711e7f6170cd7063333327cb022f513f973cccd925f9b522f";

    @TempDir
    Path temp;

    @AfterEach
    void resetManager() {
        InstallationManager.reset();
    }

    private void configure() {
        InstallationManager.configure(temp.resolve("installations"));
    }

    private void writeJar(String appPackage) throws Exception {
        Path jar = InstallationManager.jar(appPackage);
        Files.createDirectories(InstallationManager.directory(appPackage));
        Files.write(jar, new byte[] {1, 2, 3});
    }

    @Test
    void unseenPackageIsNotCurrent() {
        configure();
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));
        assertNull(InstallationManager.find(PKG));
    }

    @Test
    void savedKeyMatchesAndSurvivesReread() throws Exception {
        configure();
        writeJar(PKG);
        InstallationManager.save(PKG, HASH, VERSION, SIGNER, 12, 3);

        assertTrue(InstallationManager.isCurrent(PKG, HASH, VERSION));
        assertEquals(12, InstallationManager.find(PKG).installedClasses());
        assertEquals(3, InstallationManager.find(PKG).skippedClasses());
        assertEquals(PKG, InstallationManager.find(PKG).packageName());
        assertEquals(SIGNER, InstallationManager.find(PKG).signerSha256());
        assertTrue(InstallationManager.find(PKG)
                .signerMatches(SIGNER.toUpperCase(Locale.ROOT)));
    }

    @Test
    void changedHashOrTranslatorInvalidates() throws Exception {
        configure();
        writeJar(PKG);
        InstallationManager.save(PKG, HASH, VERSION, SIGNER, 12, 0);

        assertFalse(InstallationManager.isCurrent(PKG, "deadbeef", VERSION));
        assertFalse(InstallationManager.isCurrent(PKG, HASH, "0.2.1"));
    }

    @Test
    void missingJarIsNotCurrent() throws Exception {
        configure();
        InstallationManager.save(PKG, HASH, VERSION, SIGNER, 12, 0);
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));

        writeJar(PKG);
        assertTrue(InstallationManager.isCurrent(PKG, HASH, VERSION));
    }

    @Test
    void legacyMetadataWithoutSignerIsStale() throws Exception {
        configure();
        writeJar(PKG);
        InstallationManager.save(PKG, HASH, VERSION, SIGNER, 12, 0);

        Path metadata = InstallationManager.metadata(PKG);
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(metadata,
                StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        props.remove("signer.sha256");
        try (Writer writer = Files.newBufferedWriter(metadata,
                StandardCharsets.UTF_8)) {
            props.store(writer, "legacy install");
        }

        assertNotNull(InstallationManager.find(PKG));
        assertNull(InstallationManager.find(PKG).signerSha256());
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));
    }

    @Test
    void signerDigestIsRequiredAndComparedCaseInsensitively() throws Exception {
        configure();
        writeJar(PKG);
        assertThrows(IllegalArgumentException.class,
                () -> InstallationManager.save(PKG, HASH, VERSION, " ", 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> InstallationManager.save(PKG, HASH, VERSION, null, 1, 0));

        InstallationManager.save(PKG, HASH, VERSION,
                SIGNER.toUpperCase(Locale.ROOT), 1, 0);
        assertEquals(SIGNER, InstallationManager.find(PKG).signerSha256());
        assertTrue(InstallationManager.find(PKG).signerMatches(SIGNER));
        assertFalse(InstallationManager.find(PKG).signerMatches("deadbeef"));
        assertFalse(InstallationManager.find(PKG).signerMatches(null));
    }

    @Test
    void corruptMetadataReadsAsUninstalled() throws Exception {
        configure();
        writeJar(PKG);
        Path metadata = InstallationManager.metadata(PKG);
        Files.createDirectories(InstallationManager.directory(PKG));
        Files.writeString(metadata, "not a properties file");

        assertNull(InstallationManager.find(PKG));
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));
    }

    @Test
    void sha256MatchesTheStandardDigest() throws Exception {
        Path file = temp.resolve("abc.bin");
        Files.write(file, "abc".getBytes(StandardCharsets.US_ASCII));
        assertEquals(HASH, InstallationManager.sha256(file));
    }

    @Test
    void directoryNamesStayInsideTheInstallationsRoot() {
        configure();
        assertEquals("com.example.app", InstallationManager.directoryName(PKG));
        assertEquals("app", InstallationManager.directoryName(""));
        assertEquals("app", InstallationManager.directoryName(null));
        assertEquals("app", InstallationManager.directoryName(".."));
        assertEquals("a_b", InstallationManager.directoryName("a/b"));
        assertEquals("_con", InstallationManager.directoryName("con"));
        assertEquals("a._", InstallationManager.directoryName("a."));
        assertTrue(InstallationManager.directory("../evil").normalize()
                .startsWith(InstallationManager.root().normalize()));
    }

    @Test
    void unconfiguredManagerAnswersNoInstall() {
        assertNull(InstallationManager.find(PKG));
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));
        assertNull(InstallationManager.root());
    }
}
