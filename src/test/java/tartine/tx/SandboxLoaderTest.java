package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Paint;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.net.Socket;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.guest.GuestFile;
import tartine.guest.GuestSandbox;

/**
 * Loader-side sandbox pins: the allowlist, guest-first resolution, array
 * construction, and the {@code Class.forName} bridge.
 */
class SandboxLoaderTest {
    @TempDir
    Path temp;

    private TranslatedLoader loader;

    @BeforeEach
    void loadFixture() throws Exception {
        Path dexFile = temp.resolve("fixture.dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        loader = new TranslatedLoader(getClass().getClassLoader(), dex);
    }

    @Test
    void allowedHostClassesLoadThroughTheParent() throws Exception {
        assertSame(File.class, loader.loadClass("java.io.File"));
        // The file-backed stream types are loadable; construction is
        // rerouted by SandboxPass to the GuestFile* subclasses.
        assertSame(FileInputStream.class,
                loader.loadGuestClass("java.io.FileInputStream"));
        assertSame(FileOutputStream.class,
                loader.loadGuestClass("java.io.FileOutputStream"));
        assertSame(Socket.class, loader.loadGuestClass("java.net.Socket"));
        // UDP socket fields load as metadata; datagram operations stay denied.
        assertSame(java.net.DatagramSocket.class,
                loader.loadGuestClass("java.net.DatagramSocket"));
        assertSame(String.class, loader.loadClass("java.lang.String"));
        assertSame(Method.class, loader.loadClass("java.lang.reflect.Method"));
        assertSame(Paint.class, loader.loadClass("android.graphics.Paint"));
        assertSame(GuestFile.class, loader.loadClass("tartine.guest.GuestFile"));
        // Vfs-mapped file streams expose their channel (Room's ProcessLock).
        assertSame(java.nio.channels.FileChannel.class,
                loader.loadGuestClass("java.nio.channels.FileChannel"));
    }

    @Test
    void deniedHostClassesFailClosedWithName() {
        String[] names = {
            "java.nio.file.Path",
            "java.nio.channels.SocketChannel",
            "java.lang.ProcessBuilder",
            "java.lang.invoke.MethodHandles",
            "java.util.ServiceLoader",
            "java.util.logging.LogManager",
            "org.objectweb.asm.ClassWriter",
            "tartine.Main",
        };
        for (String name : names) {
            ClassNotFoundException denied = assertThrows(
                    ClassNotFoundException.class,
                    () -> loader.loadGuestClass(name), name);
            assertTrue(denied.getMessage().contains("sandbox denied"),
                    name + ": " + denied.getMessage());
        }
    }

    @Test
    void linkageResolvesDeniedHostTypesWithoutExposingThem() throws Exception {
        // The JVM resolves every descriptor type of a translated class; a
        // framework signature may mention a type the guest can never use.
        assertSame(ClassLoader.class, loader.loadClass("java.lang.ClassLoader"));
        assertSame(Runtime.class, loader.loadClass("java.lang.Runtime"));
        // The loader type itself is guest-reachable (Bundle.getClassLoader),
        // while a host-runtime type still fails closed.
        assertSame(ClassLoader.class,
                loader.loadGuestClass("java.lang.ClassLoader"));
        assertThrows(ClassNotFoundException.class,
                () -> loader.loadGuestClass("java.lang.invoke.MethodHandles"));
    }

    @Test
    void guestClassesResolveThroughTheDexSet() throws Exception {
        Class<?> hello = loader.loadClass("test.Hello");
        assertSame(loader, hello.getClassLoader());
        assertEquals("test.Hello", hello.getName());
        Class<?> counter = loader.loadClass("test.Counter");
        assertSame(loader, counter.getClassLoader());
        assertTrue(loader.isGuest("test/Counter"));
        assertFalse(loader.isGuest("java/io/File"));
    }

    @Test
    void arraysResolveThroughTheLoader() throws Exception {
        Class<?> counter = loader.loadClass("test.Counter");
        Class<?> array = loader.loadClass("[Ltest.Counter;");
        assertTrue(array.isArray());
        assertSame(counter, array.getComponentType());
        assertSame(int[].class, loader.loadClass("[I"));
        Class<?> nested = loader.loadClass("[[Ltest.Counter;");
        assertSame(array, nested.getComponentType());
    }

    @Test
    void guestForNameUsesTheGuestLoaderOnly() throws Exception {
        Class<?> hello = loader.loadClass("test.Hello");
        assertSame(String.class, GuestSandbox.forName("java.lang.String", hello));
        assertSame(hello, GuestSandbox.forName("test.Hello", hello));
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.ProcessBuilder", hello));
        // A host caller is refused rather than falling back to the host loader.
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.String", String.class));
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.String", null));
    }

    @Test
    void loaderResourcesStayHidden() {
        assertNull(loader.getResource("any.txt"));
        assertNull(loader.getResourceAsStream("any.txt"));
        assertFalse(loader.getResources("any.txt").hasMoreElements());
    }
}
