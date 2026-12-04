package tartine.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.GuestLinks;

/** Behavioral pins for the guest-path seam (tartine.runtime.Vfs). */
class VfsTest {
    @TempDir
    Path root;

    private Vfs.Sdcard card() {
        // Default-tier shape for tests: the card lives inside the temp root.
        return new Vfs.Sdcard(root.resolve("sdcard"), false);
    }

    private Path guestPath(String guest) {
        return Vfs.target(guest, root, card());
    }

    @Test
    void sdcardMapsToTheVirtualCard() {
        Path card = root.resolve("sdcard");
        assertEquals(card, guestPath("/sdcard"));
        assertEquals(card.resolve("Documents").resolve("a.txt"),
                guestPath("/sdcard/Documents/a.txt"));
        assertFalse(card().readOnly());
    }

    @Test
    void emulatedStorageAliasesSdcard() {
        assertEquals(root.resolve("sdcard").resolve("Music"),
                    guestPath("/storage/emulated/0/Music"));
    }

    @Test
    void explicitMountReplacesTheCard() {
        Path external = root.resolve("shared");
        Vfs.Sdcard override = new Vfs.Sdcard(external, false);
        assertEquals(external.resolve("Download"), Vfs.target("/sdcard/Download",
                root, override));
        assertEquals(external.resolve("x"), Vfs.target("/storage/emulated/0/x",
                root, override));
        // App-private mounts are unaffected by the card choice.
        assertEquals(root.resolve("data").resolve("com.example").resolve("files"),
                Vfs.target("/data/data/com.example/files", root, override));
    }

    @Test
    void overrideRootsAnswerReadOnlyPerConfig() {
        Vfs.Policy policy = new Vfs.Policy(root, new Vfs.Sdcard(root.resolve("shared"), true));
        assertTrue(policy.readOnlyHost(root.resolve("shared").resolve("Download").resolve("d")));
        assertFalse(policy.readOnlyHost(root.resolve("data").resolve("com.example")));
        Vfs.Policy rw = new Vfs.Policy(root, new Vfs.Sdcard(root.resolve("shared"), false));
        assertFalse(rw.readOnlyHost(root.resolve("shared").resolve("Download").resolve("d")));
    }

    @Test
    void appDataDirsMapUnderRootData() {
        assertEquals(root.resolve("data").resolve("com.example").resolve("files").resolve("f.txt"),
                guestPath("/data/data/com.example/files/f.txt"));
    }

    @Test
    void multiUserDataSpellingMapsTheSame() {
        assertEquals(root.resolve("data").resolve("com.example").resolve("cache").resolve("c"),
                guestPath("/data/user/0/com.example/cache/c"));
    }

    @Test
    void installedAppApkIsGuestVisible() {
        assertEquals(root.resolve("apps").resolve("com.example").resolve("base.apk"),
                guestPath("/data/app/com.example/base.apk"));
    }

    @Test
    void localTmpMapsToRootTmp() {
        assertEquals(root.resolve("tmp").resolve("x"), guestPath("/data/local/tmp/x"));
    }

    @Test
    void longestPrefixWins() {
        // Deep prefixes must never be shadowed by shorter ones.
        Path expected = root.resolve("data").resolve("com.example")
                .resolve("databases").resolve("x.db");
        assertEquals(expected, guestPath("/data/data/com.example/databases/x.db"));
        assertEquals(root.resolve("tmp").resolve("y"), guestPath("/data/local/tmp/y"));
    }

    @Test
    void deviceTreesStayUnmapped() {
        assertNull(guestPath("/system/lib/libc.so"));
        assertNull(guestPath("/proc/self/maps"));
        assertNull(guestPath("/dev/urandom"));
        assertNull(guestPath("/etc/passwd"));
        assertNull(guestPath("/data/private"));
    }

    @Test
    void pathTraversalEscapesAreDenied() {
        assertNull(guestPath("/sdcard/../../etc/passwd"));
        assertNull(guestPath("/data/data/com.example/../../hostfile"));
        assertNull(guestPath("/data/data/com.example/../otherpkg/file"));
    }

    @Test
    void windowsUnsafeSegmentsAreDenied() {
        assertNull(guestPath("/sdcard/a:b"));
        assertNull(guestPath("/sdcard/CON"));
        assertNull(guestPath("/sdcard/report.txt:NtfsStream"));
        assertNull(guestPath("/sdcard/aux.c"));
        assertNull(guestPath("/sdcard/LPT9"));
    }

    @Test
    void relativeAndEmptyGuestPathsDoNotResolve() {
        assertNull(guestPath("relative/path"));
        assertNull(guestPath(""));
    }

    @Test
    void doubleAndTrailingSlashesCleanUp() {
        assertEquals(root.resolve("sdcard").resolve("a").resolve("b"), guestPath("/sdcard//a//b/"));
        assertEquals(root.resolve("sdcard").resolve("x"),
                Vfs.target("/sdcard/./x", root, card()));
    }

    @Test
    void leadingDotNamesAreLegalSegments() {
        // Realm creates <filesDir>/.realm.temp; a Unix hidden name is a legal
        // guest segment (only the exact "." / ".." segments are traversal).
        assertEquals(root.resolve("data").resolve("com.example").resolve("files")
                        .resolve(".realm.temp"),
                guestPath("/data/data/com.example/files/.realm.temp"));
        assertNull(guestPath("/sdcard/.."));
        assertNull(guestPath("/sdcard/a/.."));
    }

    @Test
    void exactMountRootResolvesToItsDirectory() {
        assertEquals(root.resolve("data").resolve("com.example"),
                    guestPath("/data/data/com.example"));
        assertEquals(root.resolve("sdcard"), guestPath("/storage/emulated/0"));
    }

    @Test
    void hostPathsReverseMapToTheCanonicalGuestSpelling() {
        Vfs.Policy policy = new Vfs.Policy(root, card());
        assertEquals("/data/data/com.example/files/f.txt",
                policy.guestPath(root.resolve("data").resolve("com.example")
                        .resolve("files").resolve("f.txt")));
        assertEquals("/data/app/com.example/base.apk",
                policy.guestPath(root.resolve("apps").resolve("com.example")
                        .resolve("base.apk")));
        assertEquals("/data/local/tmp/x",
                policy.guestPath(root.resolve("tmp").resolve("x")));
        assertEquals("/sdcard/Documents/a.txt",
                policy.guestPath(root.resolve("sdcard").resolve("Documents")
                        .resolve("a.txt")));
        assertEquals("/sdcard", policy.guestPath(root.resolve("sdcard")));
    }

    @Test
    void unmappedOrUnsafeHostPathsDoNotReverseMap() {
        Vfs.Policy policy = new Vfs.Policy(root, card());
        assertNull(policy.guestPath(root.resolve("elsewhere").resolve("x")));
        assertNull(policy.guestPath(root.getParent()));
        // The forward mapper rejects Windows device names; a host file with
        // that name must not become a guest path either.
        assertNull(policy.guestPath(root.resolve("sdcard").resolve("CON")));
    }

    @Test
    void secureTargetAllowsLazilyCreatedMounts() {
        Vfs.Policy policy = new Vfs.Policy(root, card());
        // The card and per-app directories are created on first write.
        assertEquals(root.resolve("sdcard").resolve("new").resolve("a.txt"),
                policy.secureTarget("/sdcard/new/a.txt", true));
        assertEquals(root.resolve("data").resolve("pkg").resolve("files")
                        .resolve("a.txt"),
                policy.secureTarget("/data/data/pkg/files/a.txt", true));
        assertEquals(root.resolve("tmp").resolve("x"),
                policy.secureTarget("/data/local/tmp/x", true));
    }

    @Test
    void secureTargetRejectsDirectoryLinkEscapes() throws Exception {
        Path card = root.resolve("sdcard");
        Files.createDirectories(card);
        Path outside = root.resolve("outside");
        Files.createDirectories(outside);
        Files.writeString(outside.resolve("secret.txt"), "secret");
        Path escape = card.resolve("escape");
        assumeTrue(GuestLinks.create(escape, outside),
                "symlink/junction creation unavailable");

        Vfs.Policy policy = new Vfs.Policy(root, card());
        assertNull(policy.secureTarget("/sdcard/escape/secret.txt", false));
        assertNull(policy.secureTarget("/sdcard/escape/new.txt", true));
        assertNull(policy.secureTarget("/sdcard/escape", false));
    }

    @Test
    void secureTargetAllowsLinksInsideTheMount() throws Exception {
        Path card = root.resolve("sdcard");
        Path real = card.resolve("real");
        Files.createDirectories(real);
        Path good = card.resolve("good");
        assumeTrue(GuestLinks.create(good, real),
                "symlink/junction creation unavailable");

        Vfs.Policy policy = new Vfs.Policy(root, card());
        assertEquals(card.resolve("good").resolve("a.txt"),
                policy.secureTarget("/sdcard/good/a.txt", true));
        assertEquals(card.resolve("good").resolve("b.txt"),
                policy.secureTarget("/sdcard/good/b.txt", false));
    }

    @Test
    void secureTargetRejectsFileLinkEscapes() throws Exception {
        Path card = root.resolve("sdcard");
        Files.createDirectories(card);
        Path outside = root.resolve("outside.txt");
        Files.writeString(outside, "secret");
        Path link = card.resolve("secret.txt");
        assumeTrue(GuestLinks.create(link, outside),
                "file symlink creation unavailable");

        Vfs.Policy policy = new Vfs.Policy(root, card());
        assertNull(policy.secureTarget("/sdcard/secret.txt", false));
        assertNull(policy.secureTarget("/sdcard/secret.txt", true));
    }

    @Test
    void secureTargetRejectsDanglingLinkWrites() throws Exception {
        Path card = root.resolve("sdcard");
        Files.createDirectories(card);
        Path missing = root.resolve("missing.txt");
        Path link = card.resolve("dangling.txt");
        assumeTrue(GuestLinks.create(link, missing),
                "dangling symlink creation unavailable");

        Vfs.Policy policy = new Vfs.Policy(root, card());
        // A write through the dangling link must not create the host-side
        // target; a read answers nonexistent.
        assertNull(policy.secureTarget("/sdcard/dangling.txt", true));
        assertNull(policy.secureTarget("/sdcard/dangling.txt", false));
    }

    @Test
    void acceptOverrideRefusesBadMounts() {
        // Missing, relative, root, and root-enclosing mounts are refused
        // (warning path), the static only kept once valid.
        assertNull(Vfs.acceptOverride(""));
        assertNull(Vfs.acceptOverride(null));
        assertNull(Vfs.acceptOverride(root.resolve("not-there").toString()));
        assertNull(Vfs.acceptOverride("C:\\"));
        assertNull(Vfs.acceptOverride("/"));
        // A valid existing directory outside the root is accepted.
        Path shared = root.resolve("shared");
        try {
            Files.createDirectories(shared);
            assertEquals(shared.toRealPath().normalize(), Vfs.acceptOverride(shared.toString()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
