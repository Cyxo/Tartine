package tartine.guest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.FileInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import javax.crypto.Cipher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.tx.TranslatedLoader;

/** Direct pins for the guest facades the translator routes host calls to. */
class GuestFacadesTest {
    @TempDir
    Path temp;

    private TranslatedLoader loader;
    private Class<?> hello;

    @BeforeEach
    void loadFixture() throws Exception {
        Path dexFile = temp.resolve("fixture.dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        loader = new TranslatedLoader(getClass().getClassLoader(), dex);
        hello = loader.loadClass("test.Hello");
    }

    @Test
    void runtimeExposesOnlyReadOnlyQueries() {
        GuestRuntime runtime = GuestRuntime.getRuntime();
        assertSame(runtime, GuestRuntime.getRuntime());
        assertTrue(runtime.availableProcessors() > 0);
        assertTrue(runtime.totalMemory() > 0L);
        assertTrue(runtime.freeMemory() > 0L);
        assertTrue(runtime.maxMemory() > 0L);
        runtime.gc(); // advisory no-op
    }

    @Test
    void systemPropertyAllowlistReturnsDefaultsForEverythingElse() {
        assertNotNull(GuestSystem.getProperty("java.version"));
        assertNotNull(GuestSystem.getProperty("file.separator"));
        assertNotNull(GuestSystem.getProperty("user.language"));
        assertEquals("/data/local/tmp",
                GuestSystem.getProperty("java.io.tmpdir"));
        assertEquals("/data/local/tmp",
                GuestSystem.getProperty("java.io.tmpdir", "fallback"));
        assertNull(GuestSystem.getProperty("user.home"));
        assertNull(GuestSystem.getProperty("java.class.path"));
        assertEquals("fallback",
                GuestSystem.getProperty("user.home", "fallback"));
        assertEquals("fallback",
                GuestSystem.getProperty("tartine.missing", "fallback"));
        assertThrows(NullPointerException.class,
                () -> GuestSystem.getProperty(null));
        assertNull(GuestSystem.getSecurityManager());
    }

    @Test
    void reflectionAllowsGuestDeclaredMembersOnly() throws Exception {
        Class<?> base = loader.loadClass("test.Base");
        Method who = GuestReflect.getMethod(base, "who");
        Object instance = GuestReflect.newInstance(base);
        assertEquals("base", GuestReflect.invoke(who, instance));

        // Inherited guest member: the declaring class is guest-loaded.
        Method inherited = GuestReflect.getMethod(loader.loadClass("test.Sub"),
                "who");
        assertEquals("base", GuestReflect.invoke(inherited, instance));

        // Declared-member lookups and explicit host receivers stay denied...
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.getDeclaredMethod(Object.class, "toString"));
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.getMethod(Object.class, "toString"));
        // ...but an inherited host member reads as Java's "not found" on a
        // guest receiver, keeping the guest universe consistent.
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getMethod(loader.loadClass("test.Sub"),
                        "toString"));
    }

    @Test
    void frameworkReflectionIsLookupVisibleAndInvocable() throws Exception {
        // android.* framework classes participate in guest reflection (the
        // kotlinx-coroutines Dispatchers.Main path looks up
        // Handler.createAsync and invokes Looper.getMainLooper)...
        Method createAsync = GuestReflect.getDeclaredMethod(Handler.class,
                "createAsync", Looper.class);
        assertEquals(Handler.class, createAsync.getDeclaringClass());
        Method getMainLooper = GuestReflect.getDeclaredMethod(Looper.class,
                "getMainLooper");
        // ...including a reflective static invoke. getMainLooper answers null
        // on a thread with no installed main looper, so the point is that the
        // framework bridge itself is allowed; a second invoke on a
        // deterministic static proves the result path too.
        Object mainLooper = GuestReflect.invoke(getMainLooper, null);
        assertTrue(mainLooper == null || mainLooper instanceof Looper);
        Method uptime = GuestReflect.getDeclaredMethod(SystemClock.class,
                "uptimeMillis");
        assertInstanceOf(Long.class, GuestReflect.invoke(uptime, null));
        // A framework field read reports the modeled API level.
        Field sdkInt = GuestReflect.getField(Build.VERSION.class, "SDK_INT");
        assertEquals(36, GuestReflect.getInt(sdkInt, null));
    }

    @Test
    void inheritedHostMembersAreNotFoundAndHostAccessIsDenied()
            throws Exception {
        // test.SubSet extends java.util.TreeSet: contains() is host-declared,
        // so the inheritance-aware lookup answers "not found"...
        Class<?> subSet = loader.loadClass("test.SubSet");
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getMethod(subSet, "contains", Object.class));
        // ...while the guest override is visible and plural lookups filter.
        Method size = GuestReflect.getMethod(subSet, "size");
        assertSame(subSet, size.getDeclaringClass());
        for (Method method : GuestReflect.getMethods(subSet)) {
            assertSame(loader, method.getDeclaringClass().getClassLoader(),
                    method.getName());
        }

        // A host Method/Field obtained anywhere is refused at use.
        Method hostMethod = Object.class.getMethod("toString");
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.invoke(hostMethod, new Object()));
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.setAccessible(hostMethod, true));
        Field hostField = Integer.class.getField("MAX_VALUE");
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.get(hostField, null));
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.setAccessible(hostField, true));
    }

    @Test
    void hostConstructorsFollowTheSandboxMemberTable() throws Exception {
        // Simple XML instantiates collection types this way, including the
        // setAccessible(true) it applies to public constructors.
        Constructor<?> listCtor =
                GuestReflect.getDeclaredConstructor(ArrayList.class);
        GuestReflect.setAccessible(listCtor, true);
        assertInstanceOf(ArrayList.class, GuestReflect.newInstance(listCtor));

        Constructor<?> mapCtor = GuestReflect.getDeclaredConstructor(
                HashMap.class, int.class);
        assertInstanceOf(HashMap.class, GuestReflect.newInstance(mapCtor, 4));
        assertTrue(GuestReflect.getDeclaredConstructors(ArrayList.class).length
                > 0);

        // Simple XML also uses the legacy Class.newInstance shortcut.
        assertInstanceOf(ArrayList.class,
                GuestReflect.newInstance(ArrayList.class));
        assertThrows(InstantiationException.class,
                () -> GuestReflect.newInstance(FileInputStream.class));

        // Reflection may not exceed what guest bytecode could construct.
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getDeclaredConstructor(
                        ProcessBuilder.class, String[].class));
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getDeclaredConstructor(
                        FileInputStream.class, String.class));
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getDeclaredConstructor(Runtime.class));
        assertEquals(0, GuestReflect.getDeclaredConstructors(
                ProcessBuilder.class).length);
        assertEquals(0, GuestReflect.getDeclaredConstructors(
                FileInputStream.class).length);

        // setAccessible still cannot open a private host constructor.
        Constructor<?> privateCtor = Runtime.class.getDeclaredConstructor();
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.setAccessible(privateCtor, true));
    }

    @Test
    void unsafeAllocatorReachesGuestClassesOnly() throws Exception {
        // Gson's UnsafeAllocator resolves sun.misc.Unsafe by name to build
        // model objects without a no-arg constructor.
        Class<?> unsafeClass = GuestSandbox.forName("sun.misc.Unsafe", hello);
        assertEquals("sun.misc.Unsafe", unsafeClass.getName());

        Field singleton = GuestReflect.getDeclaredField(unsafeClass,
                "theUnsafe");
        GuestReflect.setAccessible(singleton, true);
        Object unsafe = GuestReflect.get(singleton, null);
        assertNotNull(unsafe);

        Method allocate = GuestReflect.getMethod(unsafeClass,
                "allocateInstance", Class.class);
        GuestReflect.setAccessible(allocate, true);
        Object instance = GuestReflect.invoke(allocate, unsafe, hello);
        assertSame(hello, instance.getClass());

        // Only the singleton and allocateInstance are reachable, and the
        // allocation target must stay inside the guest universe.
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.invoke(allocate, unsafe, Object.class));
        assertThrows(NoSuchFieldException.class,
                () -> GuestReflect.getDeclaredField(unsafeClass,
                        "addressSize"));
        assertThrows(NoSuchMethodException.class,
                () -> GuestReflect.getMethod(unsafeClass, "allocateMemory",
                        long.class));
        assertThrows(SandboxDenied.class,
                () -> GuestReflect.set(singleton, null, new Object()));
        assertThrows(ClassNotFoundException.class,
                () -> loader.loadGuestClass("sun.misc.Unsafe"));
    }

    @Test
    void cipherNoneModeMapsToHostEcb() throws Exception {
        assertEquals("RSA/ECB/PKCS1Padding",
                GuestCrypto.normalize("RSA/None/PKCS1Padding"));
        assertEquals("AES/CBC/PKCS5Padding",
                GuestCrypto.normalize("AES/CBC/PKCS7Padding"));
        assertEquals("AES/CBC/PKCS5Padding",
                GuestCrypto.normalize("AES/CBC/PKCS5Padding"));
        assertNull(GuestCrypto.normalize(null));

        // Android's spelling resolves through the host provider once the
        // mode alias is normalized.
        Cipher cipher = GuestCrypto.getInstance("RSA/None/PKCS1Padding");
        assertEquals("RSA/ECB/PKCS1Padding", cipher.getAlgorithm());
    }

    @Test
    void nativeStringConstantsDoNotReturnNull() {
        assertEquals("class_", GuestNative.stringValue(
                "Lio/realm/internal/Util;", "nativeGetTablePrefix"));
        assertEquals("", GuestNative.stringValue(
                "Lio/realm/internal/TableQuery;", "nativeValidateQuery"));
        assertNull(GuestNative.stringValue(
                "Lio/realm/internal/Util;", "nativeUnknownString"));
        assertEquals(-1L, GuestNative.longValue(
                "Lio/realm/internal/TableQuery;", "nativeFind"));
        assertEquals(0L, GuestNative.longValue(
                "Lio/realm/internal/Table;", "nativeGetFinalizerPtr"));
        assertEquals(1, GuestNative.intValue(
                "Lio/realm/internal/OsSharedRealm;", "nativeIsInTransaction"));
        assertEquals(2, ((long[]) GuestNative.referenceValue(
                "Lio/realm/internal/OsList;", "nativeCreate", "[J")).length);
        assertEquals("class_", GuestNative.referenceValue(
                "Lio/realm/internal/Util;", "nativeGetTablePrefix",
                "Ljava/lang/String;"));
    }

    @Test
    void serviceLoaderIsEmptyAndIterable() {
        GuestServiceLoader services = GuestServiceLoader.load(Object.class);
        assertInstanceOf(Iterable.class, services);
        assertFalse(services.iterator().hasNext());
        assertFalse(GuestServiceLoader.load(Object.class, null)
                .stream().findAny().isPresent());
        assertFalse(services.findFirst().isPresent());
        assertFalse(services.findNext().isPresent());
        services.reload();
    }

    @Test
    void classLoaderFacadeStaysInsideTheGuest() throws Exception {
        GuestClassLoader guest = GuestReflect.getClassLoader(hello);
        assertNotNull(guest);
        assertEquals("test.Counter",
                guest.loadClass("test.Counter").getName());
        assertNull(guest.getResource("anything"));
        assertNull(guest.getResourceAsStream("anything"));
        assertFalse(guest.getResources("anything").hasMoreElements());
        assertNull(guest.getParent());

        ClassNotFoundException denied = assertThrows(
                ClassNotFoundException.class,
                () -> guest.loadClass("java.lang.ProcessBuilder"));
        assertTrue(denied.getMessage().contains("sandbox denied"),
                denied.getMessage());

        assertSame(hello, GuestSandbox.forName("test.Hello", false, guest));
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.ProcessBuilder", false, guest));
        // A host loader is refused rather than used.
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.String", false,
                        String.class));
        // The translator entry maps a null loader to the caller's guest
        // loader, so guest classes resolve and denied host classes do not.
        assertSame(hello, GuestSandbox.forName("test.Hello", false, null,
                hello));
        assertThrows(ClassNotFoundException.class,
                () -> GuestSandbox.forName("java.lang.ProcessBuilder", false, null,
                        hello));
    }
}
