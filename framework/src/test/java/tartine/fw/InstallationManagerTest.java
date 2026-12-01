package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Install-key, path-sanitization and metadata persistence pins. */
class InstallationManagerTest {
    private static final String PKG = "com.example.app";
    private static final String HASH =
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    private static final String VERSION = "0.2.0";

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
        InstallationManager.save(PKG, HASH, VERSION, 12, 3);

        assertTrue(InstallationManager.isCurrent(PKG, HASH, VERSION));
        assertEquals(12, InstallationManager.find(PKG).installedClasses());
        assertEquals(3, InstallationManager.find(PKG).skippedClasses());
        assertEquals(PKG, InstallationManager.find(PKG).packageName());
    }

    @Test
    void changedHashOrTranslatorInvalidates() throws Exception {
        configure();
        writeJar(PKG);
        InstallationManager.save(PKG, HASH, VERSION, 12, 0);

        assertFalse(InstallationManager.isCurrent(PKG, "deadbeef", VERSION));
        assertFalse(InstallationManager.isCurrent(PKG, HASH, "0.2.1"));
    }

    @Test
    void missingJarIsNotCurrent() throws Exception {
        configure();
        InstallationManager.save(PKG, HASH, VERSION, 12, 0);
        assertFalse(InstallationManager.isCurrent(PKG, HASH, VERSION));

        writeJar(PKG);
        assertTrue(InstallationManager.isCurrent(PKG, HASH, VERSION));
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
