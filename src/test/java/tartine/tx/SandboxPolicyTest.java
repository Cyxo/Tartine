package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Direct pins for the sandbox policy table the loader and pass share. */
class SandboxPolicyTest {
    @Test
    void hostAllowlist() {
        assertNull(SandboxPolicy.classDenial("java/io/File"));
        assertNull(SandboxPolicy.classDenial("java/lang/String"));
        assertNull(SandboxPolicy.classDenial("java/lang/reflect/Method"));
        assertNull(SandboxPolicy.classDenial("java/util/ArrayList"));
        assertNull(SandboxPolicy.classDenial("javax/crypto/Cipher"));
        assertNull(SandboxPolicy.classDenial("javax/microedition/khronos/opengles/GL10"));
        assertNull(SandboxPolicy.classDenial("android/graphics/Paint"));
        assertNull(SandboxPolicy.classDenial("org/xmlpull/v1/XmlPullParser"));
        assertNull(SandboxPolicy.classDenial("tartine/guest/GuestFile"));
        assertNull(SandboxPolicy.classDenial("tartine/guest/GuestFiles"));
        // Reference-only networking metadata OkHttp loads eagerly.
        assertNull(SandboxPolicy.classDenial("java/net/Proxy"));
        assertNull(SandboxPolicy.classDenial("java/net/ProxySelector"));
        assertNull(SandboxPolicy.classDenial("java/net/SocketAddress"));
        assertNull(SandboxPolicy.classDenial("java/net/Socket"));
        assertNull(SandboxPolicy.classDenial("java/net/InetAddress"));
        assertNull(SandboxPolicy.classDenial("java/net/URL"));
        assertNull(SandboxPolicy.classDenial("java/nio/channels/Channel"));
        assertNull(SandboxPolicy.classDenial("java/nio/channels/ReadableByteChannel"));
        assertNull(SandboxPolicy.classDenial("java/nio/channels/ByteChannel"));
        // Room's ProcessLock needs getChannel().lock() on a Vfs-mapped file.
        assertNull(SandboxPolicy.classDenial("java/nio/channels/FileChannel"));
        assertNull(SandboxPolicy.classDenial("java/nio/channels/FileLock"));
        assertNull(SandboxPolicy.classDenial(
                "java/nio/channels/AbstractInterruptibleChannel"));
        assertNull(SandboxPolicy.classDenial(
                "java/nio/channels/SeekableByteChannel"));
        assertNull(SandboxPolicy.classDenial("java/util/logging/Logger"));
        assertNull(SandboxPolicy.classDenial("java/util/logging/Level"));
        assertNull(SandboxPolicy.classDenial("javax/security/auth/x500/X500Principal"));
        assertNull(SandboxPolicy.classDenial("javax/net/ssl/SSLSocketFactory"));
        assertNull(SandboxPolicy.classDenial("javax/net/ssl/HostnameVerifier"));
        // Android's boot classpath ships JAXP; Simple XML uses it for local
        // document parsing.
        assertNull(SandboxPolicy.classDenial(
                "javax/xml/parsers/DocumentBuilderFactory"));
        assertNull(SandboxPolicy.classDenial(
                "javax/xml/parsers/SAXParserFactory"));
        assertNull(SandboxPolicy.classDenial(
                "javax/xml/transform/TransformerFactory"));
        assertNull(SandboxPolicy.classDenial("javax/xml/xpath/XPathFactory"));
        // The loader type is legal (Bundle.getClassLoader); its system and
        // definition members stay denied, the guest-routed ones do not.
        assertNull(SandboxPolicy.classDenial("java/lang/ClassLoader"));
        assertNull(SandboxPolicy.memberDenial("java/lang/ClassLoader",
                "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/ClassLoader",
                "getParent", "()Ljava/lang/ClassLoader;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/ClassLoader",
                "getSystemClassLoader", "()Ljava/lang/ClassLoader;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/ClassLoader",
                "<init>", "()V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/ClassLoader",
                "defineClass", "([BII)Ljava/lang/Class;", true));
    }

    @Test
    void hostDenies() {
        assertNull(SandboxPolicy.classDenial("java/net/DatagramSocket"));
        assertNull(SandboxPolicy.memberDenial("java/net/DatagramSocket",
                "dsmiSocket", "Ljava/net/DatagramSocket;", false));
        assertNotNull(SandboxPolicy.memberDenial("java/net/DatagramSocket",
                "<init>", "(I)V", true));
        assertNull(SandboxPolicy.memberDenial("java/net/DatagramSocket",
                "setBroadcast", "(Z)V", true));
        assertNull(SandboxPolicy.memberDenial("java/net/DatagramSocket",
                "close", "()V", true));
        assertNotNull(SandboxPolicy.classDenial("java/net/ServerSocket"));
        assertNotNull(SandboxPolicy.classDenial("java/net/http/HttpClient"));
        assertNotNull(SandboxPolicy.classDenial("java/net/URLClassLoader"));
        assertNotNull(SandboxPolicy.classDenial(
                "javax/net/ssl/SSLServerSocket"));
        assertNull(SandboxPolicy.classDenial("java/io/FileInputStream"));
        assertNull(SandboxPolicy.classDenial("java/io/FileOutputStream"));
        assertNull(SandboxPolicy.classDenial("java/io/FileReader"));
        assertNull(SandboxPolicy.classDenial("java/io/FileWriter"));
        assertNull(SandboxPolicy.classDenial("java/io/FileDescriptor"));
        assertNotNull(SandboxPolicy.classDenial("java/io/RandomAccessFile"));
        assertNotNull(SandboxPolicy.classDenial("java/nio/file/Path"));
        assertNotNull(SandboxPolicy.classDenial("java/nio/channels/SocketChannel"));
        // Runtime is a real host type now; only its dangerous members deny.
        assertNull(SandboxPolicy.classDenial("java/lang/Runtime"));
        assertNotNull(SandboxPolicy.classDenial("java/lang/ProcessBuilder"));
        assertNotNull(SandboxPolicy.classDenial("java/lang/ProcessHandle"));
        assertNotNull(SandboxPolicy.classDenial("java/lang/invoke/MethodHandles"));
        assertNotNull(SandboxPolicy.classDenial("java/lang/Module"));
        assertNotNull(SandboxPolicy.classDenial("java/lang/StackWalker"));
        // Dynamic proxies are Android-compatible (Retrofit); creation is
        // bridged to GuestProxy rather than denied.
        assertNull(SandboxPolicy.classDenial("java/lang/reflect/Proxy"));
        assertNotNull(SandboxPolicy.classDenial("java/util/ServiceLoader"));
        assertNotNull(SandboxPolicy.classDenial("java/util/ResourceBundle"));
        assertNotNull(SandboxPolicy.classDenial("java/util/logging/LogManager"));
        assertNotNull(SandboxPolicy.classDenial("java/util/logging/FileHandler"));
        assertNull(SandboxPolicy.classDenial("java/util/logging/Handler"));
        assertNull(SandboxPolicy.classDenial("java/util/logging/LogRecord"));
        assertNotNull(SandboxPolicy.classDenial("java/util/prefs/Preferences"));
        // ZipFile construction is rerouted to the Vfs-mapped GuestZipFile.
        assertNull(SandboxPolicy.classDenial("java/util/zip/ZipFile"));
        assertNotNull(SandboxPolicy.classDenial("java/util/jar/JarFile"));
        assertNotNull(SandboxPolicy.classDenial("java/rmi/Remote"));
        assertNotNull(SandboxPolicy.classDenial("java/sql/DriverManager"));
        // Android's three plain java.util.Date subclasses stay available.
        assertNull(SandboxPolicy.classDenial("java/sql/Date"));
        assertNull(SandboxPolicy.classDenial("java/sql/Time"));
        assertNull(SandboxPolicy.classDenial("java/sql/Timestamp"));
        assertNotNull(SandboxPolicy.classDenial("java/awt/Window"));
        assertNotNull(SandboxPolicy.classDenial("javax/naming/Context"));
        assertNotNull(SandboxPolicy.classDenial("org/objectweb/asm/ClassWriter"));
        assertNotNull(SandboxPolicy.classDenial("jdk/internal/misc/Unsafe"));
        assertNotNull(SandboxPolicy.classDenial("sun/misc/Unsafe"));
        assertNotNull(SandboxPolicy.classDenial("tartine/Main"));
        assertNotNull(SandboxPolicy.classDenial("tartine/tx/TxTranslator"));
        assertNotNull(SandboxPolicy.classDenial("dalvik/system/DexClassLoader"));
        assertNotNull(SandboxPolicy.classDenial("libcore/io/IoUtils"));
        assertNotNull(SandboxPolicy.classDenial("kotlin/io/FilesKt"));
    }

    @Test
    void guestClassesAreAlwaysAvailable() {
        Predicate<String> isGuest = name -> name.equals("com/example/App");
        assertNull(SandboxPolicy.classDenial("com/example/App", isGuest));
        assertNull(SandboxPolicy.typeDenial("Lcom/example/App;", isGuest));
        assertNull(SandboxPolicy.memberDenial("com/example/App", "run", "()V",
                true, isGuest));
        assertNull(SandboxPolicy.typeDenial("[Lcom/example/App;", isGuest));
        assertNull(SandboxPolicy.typeDenial("[Ljava/net/Socket;", isGuest));
        assertNull(SandboxPolicy.typeDenial("[Ljava/net/DatagramSocket;",
                isGuest));
    }

    @Test
    void memberTable() {
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "toPath",
                "()Ljava/nio/file/Path;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "toURI",
                "()Ljava/net/URI;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "deleteOnExit",
                "()V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "createTempFile",
                "(Ljava/lang/String;Ljava/lang/String;)Ljava/io/File;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "listRoots",
                "()[Ljava/io/File;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/File", "<init>",
                "(Ljava/net/URI;)V", true));
        assertNull(SandboxPolicy.memberDenial("java/io/File", "exists",
                "()Z", true));
        assertNull(SandboxPolicy.memberDenial("java/io/File", "<init>",
                "(Ljava/lang/String;)V", true));
        assertNull(SandboxPolicy.memberDenial("java/io/File", "<init>",
                "(Ljava/lang/String;Ljava/lang/String;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/PrintStream", "<init>",
                "(Ljava/io/File;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/PrintWriter", "<init>",
                "(Ljava/lang/String;)V", true));
        assertNull(SandboxPolicy.memberDenial("java/io/PrintStream", "println",
                "(Ljava/lang/Object;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/util/Scanner", "<init>",
                "(Ljava/io/File;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/util/Scanner", "<init>",
                "(Ljava/nio/file/Path;)V", true));
        assertNull(SandboxPolicy.memberDenial("java/util/Scanner", "<init>",
                "(Ljava/lang/String;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/util/Formatter", "<init>",
                "(Ljava/lang/String;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/System",
                "getProperty", "(Ljava/lang/String;)Ljava/lang/String;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/System", "exit",
                "(I)V", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/SecurityManager",
                "getThreadGroup", "()Ljava/lang/ThreadGroup;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/SecurityManager",
                "<init>", "()V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/SecurityManager",
                "checkPermission", "(Ljava/security/Permission;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/System",
                "setProperty",
                "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/System", "getenv",
                "(Ljava/lang/String;)Ljava/lang/String;", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/Runtime",
                "getRuntime", "()Ljava/lang/Runtime;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Runtime", "exec",
                "(Ljava/lang/String;)Ljava/lang/Process;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Runtime", "exit",
                "(I)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Runtime", "halt",
                "(I)V", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/Runtime",
                "addShutdownHook", "(Ljava/lang/Thread;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Runtime", "load",
                "(Ljava/lang/String;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Runtime",
                "loadLibrary", "(Ljava/lang/String;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/System", "in",
                "Ljava/io/InputStream;", false));
        assertNull(SandboxPolicy.memberDenial("java/lang/System", "out",
                "Ljava/io/PrintStream;", false));
        assertNull(SandboxPolicy.memberDenial("java/lang/System", "err",
                "Ljava/io/PrintStream;", false));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Class",
                "getDeclaredMethod",
                "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;",
                true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Class", "getField",
                "(Ljava/lang/String;)Ljava/lang/reflect/Field;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Class", "forName",
                "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;",
                true));
        // SandboxPass rewrites this to the guest facade loader; the table
        // still denies any unhooked path (method handles, reflection).
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Class",
                "getClassLoader", "()Ljava/lang/ClassLoader;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/reflect/Method",
                "invoke", "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;",
                true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/reflect/Field",
                "get", "(Ljava/lang/Object;)Ljava/lang/Object;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/reflect/Constructor",
                "newInstance", "([Ljava/lang/Object;)Ljava/lang/Object;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/reflect/AccessibleObject",
                "setAccessible", "(Z)V", true));
        // Stack inspection is allowed: apps use it for caller logging and
        // ADR-0012 treats the boundary as linkage, not confidentiality.
        assertNull(SandboxPolicy.memberDenial("java/lang/Thread",
                "getStackTrace", "()[Ljava/lang/StackTraceElement;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Thread",
                "getAllStackTraces",
                "()Ljava/util/Map;", true));
        // Bridged to the guest facade loader by SandboxPass; unhooked paths
        // still meet this denial.
        assertNotNull(SandboxPolicy.memberDenial("java/lang/Thread",
                "getContextClassLoader", "()Ljava/lang/ClassLoader;", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/Thread", "currentThread",
                "()Ljava/lang/Thread;", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/Thread", "sleep",
                "(J)V", true));
    }

    @Test
    void networkOperationsFailClosedWithoutFacadeRewrite() {
        assertNotNull(SandboxPolicy.memberDenial("java/net/InetAddress",
                "getByName", "(Ljava/lang/String;)Ljava/net/InetAddress;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/net/Socket", "connect",
                "(Ljava/net/SocketAddress;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/net/Socket", "<init>",
                "(Ljava/lang/String;I)V", true));
        assertNotNull(SandboxPolicy.memberDenial("javax/net/ssl/SSLSocketFactory",
                "createSocket", "(Ljava/net/Socket;Ljava/lang/String;IZ)"
                        + "Ljava/net/Socket;", true));
        assertNotNull(SandboxPolicy.memberDenial("java/net/URL", "openStream",
                "()Ljava/io/InputStream;", true));
        assertNotNull(SandboxPolicy.handleDenial("java/net/InetAddress",
                "getByName", "(Ljava/lang/String;)Ljava/net/InetAddress;"));
        assertNull(SandboxPolicy.memberDenial("javax/net/SocketFactory",
                "createSocket", "()Ljava/net/Socket;", true));
        assertNull(SandboxPolicy.memberDenial("java/net/Socket", "setSoTimeout",
                "(I)V", true));
        assertTrue(SandboxPolicy.networkCtorSupported("java/net/Socket",
                "(Ljava/net/Proxy;)V"));
        assertFalse(SandboxPolicy.networkCtorSupported("java/net/Socket",
                "(Ljava/net/SocketImpl;)V"));
        assertTrue(SandboxPolicy.networkCtorSupported("java/net/DatagramSocket",
                "(I)V"));
        assertTrue(SandboxPolicy.networkCtorSupported("java/net/DatagramSocket",
                "(Ljava/net/SocketAddress;)V"));
        assertFalse(SandboxPolicy.networkCtorSupported("java/net/DatagramSocket",
                "(Ljava/net/DatagramSocketImpl;)V"));
        assertEquals("java/net/DatagramSocket",
                SandboxPolicy.networkFacadeReceiver("java/net/DatagramSocket",
                        "send", "(Ljava/net/DatagramPacket;)V"));
        assertEquals("java/net/DatagramSocket",
                SandboxPolicy.networkFacadeReceiver("java/net/DatagramSocket",
                        "receive", "(Ljava/net/DatagramPacket;)V"));
    }

    @Test
    void facadeAllowlistsAreNarrow() {
        assertTrue(SandboxPolicy.RUNTIME_ALLOWED.contains("maxMemory"));
        assertFalse(SandboxPolicy.RUNTIME_ALLOWED.contains("exec"));
        assertFalse(SandboxPolicy.RUNTIME_ALLOWED.contains("exit"));
        assertFalse(SandboxPolicy.RUNTIME_ALLOWED.contains("halt"));
        assertTrue(SandboxPolicy.CLASS_LOADER_ALLOWED.contains("loadClass"));
        assertFalse(SandboxPolicy.CLASS_LOADER_ALLOWED.contains(
                "getSystemClassLoader"));
        assertTrue(SandboxPolicy.SERVICE_LOADER_ALLOWED.contains("iterator"));
        assertFalse(SandboxPolicy.SERVICE_LOADER_ALLOWED.contains("provider"));
    }

    @Test
    void fileStreamRewritesAreNarrow() {
        // The pass reroutes only the listed file-backed constructors.
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/FileInputStream",
                "(Ljava/io/File;)V"));
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/FileInputStream",
                "(Ljava/lang/String;)V"));
        assertFalse(SandboxPolicy.streamCtorSupported("java/io/FileInputStream",
                "(Ljava/io/FileDescriptor;)V"));
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/FileOutputStream",
                "(Ljava/io/File;Z)V"));
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/FileWriter",
                "(Ljava/lang/String;Ljava/nio/charset/Charset;Z)V"));
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/PrintWriter",
                "(Ljava/io/File;Ljava/nio/charset/Charset;)V"));
        assertTrue(SandboxPolicy.streamCtorSupported("java/io/PrintStream",
                "(Ljava/lang/String;)V"));
        // PrintStream/PrintWriter also wrap an existing stream or writer.
        assertTrue(SandboxPolicy.streamCtorPassthrough("java/io/PrintStream",
                "(Ljava/io/OutputStream;Z)V"));
        assertTrue(SandboxPolicy.streamCtorPassthrough("java/io/PrintWriter",
                "(Ljava/io/Writer;)V"));
        assertFalse(SandboxPolicy.streamCtorPassthrough("java/io/FileReader",
                "(Ljava/io/File;)V"));
        // A missed rewrite (method handle, unsupported descriptor) still
        // fails closed at the policy table.
        assertNotNull(SandboxPolicy.memberDenial("java/io/FileInputStream",
                "<init>", "(Ljava/io/File;)V", true));
        assertNotNull(SandboxPolicy.memberDenial("java/io/FileOutputStream",
                "<init>", "(Ljava/io/FileDescriptor;)V", true));
        assertNull(SandboxPolicy.memberDenial("java/io/FileInputStream",
                "read", "()I", true));
        // A descriptor obtained from an already Vfs-mapped guest stream can
        // be passed to framework media decoders without opening a host path.
        assertNull(SandboxPolicy.memberDenial("java/io/FileInputStream",
                "getFD", "()Ljava/io/FileDescriptor;", true));
    }

    @Test
    void returnTypesAreCheckedAtCallSites() {
        // A host method handing back a denied type is denied even when the
        // owner and name are otherwise fine.
        assertNotNull(SandboxPolicy.memberDenial("java/util/Objects", "fake",
                "()Ljava/nio/file/Path;", true));
        assertNull(SandboxPolicy.memberDenial("java/util/Objects", "fake",
                "()Ljava/lang/String;", true));
        assertNull(SandboxPolicy.memberDenial("java/lang/Math", "max",
                "(II)I", true));
    }

    @Test
    void reservedGuestNames() {
        assertTrue(SandboxPolicy.isReservedGuestName("java.lang.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("javax.crypto.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("android.util.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("tartine.guest.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("org.xmlpull.v1.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("dalvik.system.Evil"));
        assertTrue(SandboxPolicy.isReservedGuestName("libcore.io.Evil"));
        assertFalse(SandboxPolicy.isReservedGuestName("com.example.App"));
        assertFalse(SandboxPolicy.isReservedGuestName("kotlin.Unit"));
    }
}
