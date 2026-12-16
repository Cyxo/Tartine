package tartine.tx;

import java.util.Set;
import java.util.function.Predicate;
import org.objectweb.asm.Type;
import tartine.dex.DexClass;

/**
 * One source of truth for the guest sandbox boundary.
 *
 * <p>The loader applies {@link #classDenial(String)} to every guest-reachable
 * lookup ({@link TranslatedLoader#loadGuestClass}); plain JVM linkage may
 * resolve a denied host type that appears only in a translated signature.
 * The translation pass applies the same policy to every instruction and to
 * class metadata. Keeping both on this table means a class the guest lookup
 * refuses can never be reached through a translated call, and a call the
 * translator refuses cannot be smuggled past the loader.
 *
 * <p>Denials are described, never silently dropped: callers turn the
 * description into a named gap (method) or a named
 * {@code ClassNotFoundException} (class).
 *
 * <p>Guest facades widen the boundary without exposing the host, and
 * {@link SandboxPass} rewrites their call sites before this table's type or
 * member denials run:
 *
 * <ul>
 *   <li>{@code java.lang.Runtime} - a real host type (guest fields and
 *       signatures hold it) gated by the {@code RUNTIME_ALLOWED} member
 *       allowlist: {@code getRuntime}, the memory/CPU queries, and
 *       add/remove shutdown hook (Sentry flushes on exit).
 *       {@code exec}, {@code exit}, {@code halt} and
 *       {@code load}/{@code loadLibrary} stay denied.</li>
 *   <li>{@code tartine.guest.GuestSystem.getProperty} - allowlist:
 *       {@code java.version}, {@code java.vendor}, {@code java.vm.name},
 *       {@code java.vm.version}, {@code java.vm.vendor},
 *       {@code java.specification.version/vendor/name},
 *       {@code java.class.version}, {@code os.name/arch/version},
 *       {@code file.separator}, {@code path.separator},
 *       {@code line.separator}, {@code file.encoding},
 *       {@code native.encoding}, {@code sun.jnu.encoding},
 *       {@code user.language}, {@code user.country}, {@code user.variant},
 *       {@code user.timezone}. Every other key returns the caller's default;
 *       {@code setProperty}/{@code clearProperty}/{@code getenv} stay
 *       denied. {@code GuestSystem.getSecurityManager} answers null, as on
 *       an Android device with no security manager installed. The legacy
 *       SecurityManager type permits only getThreadGroup; construction and
 *       permission operations stay denied.</li>
 *   <li>{@code tartine.guest.GuestReflect} - allowlist:
 *       {@code getDeclared*}, {@code getMethod(s)}, {@code getField(s)},
 *       {@code getConstructor(s)}, {@code getClasses}, {@code newInstance},
 *       {@code Method.invoke}, {@code Constructor.newInstance},
 *       {@code Field.get*}/{@code set*}, and
 *       {@code setAccessible}/{@code trySetAccessible}. A member is allowed
 *       only when its declaring class is guest-loaded: plural lookups filter
 *       host members, the inheritance-aware singular lookups answer
 *       {@code NoSuchMethodException}/{@code NoSuchFieldException}, and
 *       member access re-checks with a named denial.</li>
 *   <li>{@code tartine.guest.GuestClassLoader} and
 *       {@code GuestSandbox.forName} - allowlist:
 *       {@code Class.getClassLoader}, {@code ClassLoader.loadClass},
 *       {@code ClassLoader.getResources}, {@code ClassLoader.getParent}, and
 *       the one-, two-, and three-argument {@code Class.forName}. The loader
 *       must be a {@code GuestClassLoader}; a host loader is refused.
 *       Resource lookups are empty and the parent is {@code null}.</li>
 *   <li>{@code tartine.guest.GuestServiceLoader} - allowlist:
 *       {@code ServiceLoader.load}, {@code loadInstalled}, {@code iterator},
 *       {@code stream}, {@code findFirst}, {@code findNext}, and
 *       {@code reload}. Discovery always reports no providers and never
 *       instantiates one.</li>
 *   <li>{@code tartine.guest.GuestFileStreams} with its
 *       {@code GuestFileInputStream}, {@code GuestFileOutputStream},
 *       {@code GuestFileReader}, {@code GuestFileWriter},
 *       {@code GuestPrintStream}, and {@code GuestPrintWriter} subclasses -
 *       allowlist: the file-backed constructors listed by
 *       {@link #streamCtorSupported}. The pass rewrites {@code NEW} and the
 *       constructor call so the stream opens the Vfs-mapped host path and
 *       honors the read-only mount flag. Unlisted constructors,
 *       {@code Scanner(File)} and {@code Formatter(File/String)} stay
 *       denied.</li>
 * </ul>
 */
public final class SandboxPolicy {
    private SandboxPolicy() {
    }

    /**
     * Guest-reflection facade for {@link #memberDenial}: the same host member
     * table the translator enforces on bytecode, so a reflective call can do
     * exactly what the equivalent guest instruction could do - no more.
     *
     * @param owner internal (slash-separated) declaring class name
     * @param name member name, {@code <init>} for constructors
     * @param descriptor JVM member descriptor
     * @param method true for methods/constructors, false for fields
     * @return the denial reason, or {@code null} when the member is allowed
     */
    public static String hostMemberDenial(String owner, String name,
            String descriptor, boolean method) {
        return memberDenial(owner, name, descriptor, method);
    }

    /** Java I/O types that remain available; everything else is denied. */
    private static final Set<String> JAVA_IO_ALLOWED = Set.of(
            "java.io.BufferedInputStream",
            "java.io.BufferedOutputStream",
            "java.io.BufferedReader",
            "java.io.BufferedWriter",
            "java.io.ByteArrayInputStream",
            "java.io.ByteArrayOutputStream",
            "java.io.CharArrayReader",
            "java.io.CharArrayWriter",
            "java.io.CharConversionException",
            "java.io.Closeable",
            "java.io.DataInput",
            "java.io.DataInputStream",
            "java.io.DataOutput",
            "java.io.DataOutputStream",
            "java.io.EOFException",
            "java.io.Externalizable",
            "java.io.File",
            "java.io.FileDescriptor",
            "java.io.FileFilter",
            "java.io.FileInputStream",
            "java.io.FileNotFoundException",
            "java.io.FileOutputStream",
            "java.io.FileReader",
            "java.io.FileWriter",
            "java.io.FilenameFilter",
            "java.io.FilterInputStream",
            "java.io.FilterOutputStream",
            "java.io.FilterReader",
            "java.io.FilterWriter",
            "java.io.Flushable",
            "java.io.IOError",
            "java.io.IOException",
            "java.io.InputStream",
            "java.io.InputStreamReader",
            "java.io.InterruptedIOException",
            "java.io.InvalidClassException",
            "java.io.InvalidObjectException",
            "java.io.LineNumberInputStream",
            "java.io.LineNumberReader",
            "java.io.NotActiveException",
            "java.io.NotSerializableException",
            "java.io.ObjectInput",
            "java.io.ObjectInputFilter",
            "java.io.ObjectInputStream",
            "java.io.ObjectInputValidation",
            "java.io.ObjectOutput",
            "java.io.ObjectOutputStream",
            "java.io.ObjectStreamConstants",
            "java.io.ObjectStreamException",
            "java.io.OptionalDataException",
            "java.io.OutputStream",
            "java.io.OutputStreamWriter",
            "java.io.PrintStream",
            "java.io.PrintWriter",
            "java.io.PushbackInputStream",
            "java.io.PushbackReader",
            "java.io.Reader",
            "java.io.SequenceInputStream",
            "java.io.Serializable",
            "java.io.StreamCorruptedException",
            "java.io.StringReader",
            "java.io.StringWriter",
            "java.io.SyncFailedException",
            "java.io.UncheckedIOException",
            "java.io.UnsupportedEncodingException",
            "java.io.UTFDataFormatException",
            "java.io.WriteAbortedException",
            "java.io.Writer");

    /** {@code java.lang} classes that must never be reachable. */
    private static final Set<String> JAVA_LANG_DENIED = Set.of(
            "java.lang.Compiler",
            "java.lang.Module",
            "java.lang.ModuleLayer",
            "java.lang.Process",
            "java.lang.ProcessBuilder",
            "java.lang.ProcessHandle",
            "java.lang.StackWalker");

    /** {@code java.lang.Class} operations that expose host reflection. */
    private static final Set<String> CLASS_DENIED = Set.of(
            "getClasses",
            "getClassLoader",
            "getConstructor",
            "getConstructors",
            "getDeclaredClasses",
            "getDeclaredConstructor",
            "getDeclaredConstructors",
            "getDeclaredField",
            "getDeclaredFields",
            "getDeclaredMethod",
            "getDeclaredMethods",
            "getEnclosingClass",
            "getEnclosingConstructor",
            "getEnclosingMethod",
            "getField",
            "getFields",
            "getMethod",
            "getMethods",
            "getModule",
            "getNestHost",
            "getNestMembers",
            "getPermittedSubclasses",
            "getProtectionDomain",
            "getRecordComponents",
            "getResource",
            "getResourceAsStream",
            "getResourceBundle",
            "getSigners",
            "newInstance");

    /** {@code java.lang.System} members that leak or alter the host. */
    private static final Set<String> SYSTEM_DENIED = Set.of(
            "clearProperty",
            "console",
            "exit",
            "getLogger",
            "getProperties",
            "getSecurityManager",
            "getenv",
            "getProperty",
            "inheritedChannel",
            "load",
            "loadLibrary",
            "runFinalization",
            "setErr",
            "setIn",
            "setOut",
            "setProperty",
            "setSecurityManager");

    /**
     * {@code java.lang.Thread} members that expose host loaders or control
     * other threads. {@code getStackTrace} is allowed: apps use it for their
     * own caller logging, and ADR-0012 treats the boundary as linkage
     * compatibility, not a confidentiality sandbox.
     */
    private static final Set<String> THREAD_DENIED = Set.of(
            "getAllStackTraces",
            // Bridged to the guest facade loader by SandboxPass; any unhooked
            // path would answer the host context loader, so it stays denied.
            "getContextClassLoader",
            "setContextClassLoader",
            "resume",
            "stop",
            "suspend");

    /** {@code java.lang.reflect.Field} members that read/write values. */
    private static final Set<String> FIELD_DENIED = Set.of(
            "get",
            "getBoolean",
            "getByte",
            "getChar",
            "getDouble",
            "getFloat",
            "getInt",
            "getLong",
            "getShort",
            "set",
            "setBoolean",
            "setByte",
            "setChar",
            "setDouble",
            "setFloat",
            "setInt",
            "setLong",
            "setShort",
            "setAccessible",
            "trySetAccessible");

    /** Reflection lookups the pass routes to {@code GuestReflect}. */
    static final Set<String> CLASS_REFLECT_LOOKUPS = Set.of(
            "getClasses",
            "getConstructor",
            "getConstructors",
            "getDeclaredClasses",
            "getDeclaredConstructor",
            "getDeclaredConstructors",
            "getDeclaredField",
            "getDeclaredFields",
            "getDeclaredMethod",
            "getDeclaredMethods",
            "getEnclosingClass",
            "getEnclosingConstructor",
            "getEnclosingMethod",
            "getField",
            "getFields",
            "getMethod",
            "getMethods",
            "newInstance");

    /** Field accessors the pass routes to {@code GuestReflect}. */
    static final Set<String> FIELD_REFLECT_ACCESS = Set.of(
            "get",
            "getBoolean",
            "getByte",
            "getChar",
            "getDouble",
            "getFloat",
            "getInt",
            "getLong",
            "getShort",
            "set",
            "setBoolean",
            "setByte",
            "setChar",
            "setDouble",
            "setFloat",
            "setInt",
            "setLong",
            "setShort");

    /** Runtime members the pass lets through to the real host Runtime. */
    static final Set<String> RUNTIME_ALLOWED = Set.of(
            "addShutdownHook",
            "availableProcessors",
            "freeMemory",
            "gc",
            "maxMemory",
            "removeShutdownHook",
            "totalMemory");

    /** ClassLoader members the pass routes to {@code GuestClassLoader}. */
    static final Set<String> CLASS_LOADER_ALLOWED = Set.of(
            "getParent",
            "getResource",
            "getResourceAsStream",
            "getResources",
            "loadClass");

    /** ServiceLoader members the pass routes to {@code GuestServiceLoader}. */
    static final Set<String> SERVICE_LOADER_ALLOWED = Set.of(
            "findFirst",
            "findNext",
            "iterator",
            "load",
            "loadInstalled",
            "reload",
            "stream");

    /** File-backed stream/writer classes rerouted to {@code GuestFile*}. */
    static final Set<String> FILE_STREAM_CLASSES = Set.of(
            "java/io/FileInputStream",
            "java/io/FileOutputStream",
            "java/io/FileReader",
            "java/io/FileWriter",
            "java/io/PrintStream",
            "java/io/PrintWriter");

    /**
     * Whether this file-backed constructor is rewritten by the pass to the
     * matching {@code GuestFile*} subclass. Unlisted descriptors (and the
     * final {@code Scanner}/{@code Formatter}) stay named denials.
     */
    static boolean streamCtorSupported(String owner, String desc) {
        return switch (owner) {
            case "java/io/FileInputStream" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/lang/String;)V");
            case "java/io/FileOutputStream" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/io/File;Z)V")
                    || desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Z)V");
            case "java/io/FileReader" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/io/File;Ljava/nio/charset/Charset;)V")
                    || desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/nio/charset/Charset;)V");
            case "java/io/FileWriter" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/io/File;Z)V")
                    || desc.equals("(Ljava/io/File;Ljava/nio/charset/Charset;)V")
                    || desc.equals("(Ljava/io/File;Ljava/nio/charset/Charset;Z)V")
                    || desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Z)V")
                    || desc.equals("(Ljava/lang/String;Ljava/nio/charset/Charset;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/nio/charset/Charset;Z)V");
            case "java/io/PrintStream" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/io/File;Ljava/lang/String;)V")
                    || desc.equals("(Ljava/io/File;Ljava/nio/charset/Charset;)V")
                    || desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/nio/charset/Charset;)V");
            case "java/io/PrintWriter" -> desc.equals("(Ljava/io/File;)V")
                    || desc.equals("(Ljava/io/File;Ljava/lang/String;)V")
                    || desc.equals("(Ljava/io/File;Ljava/nio/charset/Charset;)V")
                    || desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/nio/charset/Charset;)V");
            default -> false;
        };
    }

    /**
     * Non-file constructors the pass also reroutes to the Guest subclass.
     * {@code PrintStream}/{@code PrintWriter} wrap an existing stream or
     * writer as well as a file, and {@code NEW} is class-wide, so the
     * subclass must carry pass-through constructors for those.
     */
    static boolean streamCtorPassthrough(String owner, String desc) {
        return switch (owner) {
            case "java/io/PrintStream" -> desc.equals("(Ljava/io/OutputStream;)V")
                    || desc.equals("(Ljava/io/OutputStream;Z)V")
                    || desc.equals("(Ljava/io/OutputStream;ZLjava/lang/String;)V")
                    || desc.equals("(Ljava/io/OutputStream;ZLjava/nio/charset/Charset;)V");
            case "java/io/PrintWriter" -> desc.equals("(Ljava/io/Writer;)V")
                    || desc.equals("(Ljava/io/Writer;Z)V")
                    || desc.equals("(Ljava/io/OutputStream;)V")
                    || desc.equals("(Ljava/io/OutputStream;Z)V")
                    || desc.equals("(Ljava/io/OutputStream;ZLjava/nio/charset/Charset;)V");
            default -> false;
        };
    }

    /**
     * Whether this {@code java.util.zip.ZipFile} constructor is rewritten by
     * the pass to {@code GuestZipFile}. The mapped path goes through the Vfs
     * exactly like a guest {@code FileInputStream}; the delete-on-close mode
     * is not part of the read-only archive surface.
     */
    static boolean zipCtorSupported(String desc) {
        return switch (desc) {
            case "(Ljava/lang/String;)V",
                    "(Ljava/io/File;)V",
                    "(Ljava/io/File;I)V",
                    "(Ljava/io/File;Ljava/nio/charset/Charset;)V",
                    "(Ljava/lang/String;Ljava/nio/charset/Charset;)V",
                    "(Ljava/io/File;ILjava/nio/charset/Charset;)V" -> true;
            default -> false;
        };
    }

    /** Host loading policy for a class the dex set does not define. */
    static String classDenial(String internalName) {
        if (internalName == null) {
            return null;
        }
        if (internalName.startsWith("[")) {
            return typeDenial(internalName);
        }
        String name = internalName.replace('/', '.');
        if (name.startsWith("android.")) {
            return null; // the framework module is the guest's Android API
        }
        if (name.startsWith("tartine.guest.")) {
            return null; // the File bridge and Class.forName helper
        }
        if (name.startsWith("tartine.")) {
            return "host internals are not available: " + name;
        }
        if (name.startsWith("org.xmlpull.")) {
            return null; // framework XML pull interfaces
        }
        if (name.startsWith("org.json.")
                || name.startsWith("org.conscrypt.")) {
            // Android boot-classpath packages the framework models: org.json
            // is the platform JSON API, org.conscrypt is the platform TLS
            // provider surface (modelled as unavailable, see Conscrypt).
            return null;
        }
        if (name.startsWith("org.")) {
            return "host library is not available: " + name;
        }
        if (isMetadataOnlyNetwork(name)) {
            // Apps may declare a UDP socket field without using it; the type
            // stays loadable and every constructor/method call is denied
            // below, so no datagram I/O escapes the network chokepoint.
            return null;
        }
        if (name.startsWith("java.")) {
            return javaDenial(name);
        }
        if (name.startsWith("javax.")) {
            return javaxDenial(name);
        }
        return "host class is not available: " + name;
    }

    /** Host loading policy, skipping classes the guest dex set defines. */
    static String classDenial(String internalName, Predicate<String> isGuest) {
        if (internalName == null || isGuest.test(internalName)) {
            return null;
        }
        return classDenial(internalName);
    }

    /**
     * The reason phrase every network-capability denial carries. The
     * translator keys the gap stub's guest-visible exception type on it
     * (a device without network fails these calls with {@code IOException}
     * subclasses, so apps' existing handlers keep working).
     */
    static final String NETWORK_REASON = "network access is not available";

    /** UDP socket types that may appear in guest signatures but never run. */
    private static boolean isMetadataOnlyNetwork(String name) {
        return name.equals("java.net.MulticastSocket")
                || name.equals("java/net/MulticastSocket");
    }

    /** Whether a denial message names the network-capability boundary. */
    static boolean isNetworkDenial(String denialMessage) {
        return denialMessage != null
                && denialMessage.contains(NETWORK_REASON);
    }

    private static String javaDenial(String name) {
        if (name.equals("java.net.URLClassLoader")) {
            return "class loading is not available: " + name;
        }
        if (name.startsWith("java.net.http.")
                || name.startsWith("java.net.spi.")
                || name.equals("java.net.MulticastSocket")
                || name.equals("java.net.ServerSocket")
                || name.equals("java.net.SocketImpl")
                || name.equals("java.net.SocketImplFactory")
                || name.equals("java.net.UnixDomainSocketAddress")) {
            // These surfaces need their own Android-compatible behavior and
            // permission chokepoints; do not expose a host-only bypass while
            // the supported HTTP/DNS/stream-socket path is mediated below.
            return NETWORK_REASON + ": " + name;
        }
        if (name.startsWith("java.net.")) {
            // Android's URL, DNS, address, and stream-socket API is available.
            // Operations that can perform I/O are rewritten to GuestNetwork;
            // networkMemberDenial keeps missed calls and handles fail-closed.
            return null;
        }
        if (name.startsWith("java.nio.file.")) {
            return "host paths are not available: " + name;
        }
        if (name.equals("java.nio.channels.Channel")
                || name.equals("java.nio.channels.ByteChannel")
                || name.equals("java.nio.channels.ReadableByteChannel")
                || name.equals("java.nio.channels.WritableByteChannel")) {
            // Android's channel interfaces: okio declares them on Source and
            // Sink (and therefore Buffer). They are metadata only; every host
            // channel implementation (FileChannel, SocketChannel, ...) stays
            // denied.
            return null;
        }
        if (name.equals("java.nio.channels.FileChannel")
                || name.equals("java.nio.channels.FileLock")
                || name.equals("java.nio.channels.OverlappingFileLockException")
                || name.equals("java.nio.channels.InterruptibleChannel")
                || name.equals("java.nio.channels.AbstractInterruptibleChannel")
                || name.equals("java.nio.channels.SeekableByteChannel")
                || name.equals("java.nio.channels.GatheringByteChannel")
                || name.equals("java.nio.channels.ScatteringByteChannel")
                || name.equals(
                        "java.nio.channels.spi.AbstractInterruptibleChannel")) {
            // Android exposes FileOutputStream/FileInputStream.getChannel()
            // and FileChannel.lock(). Room's ProcessLock needs exactly that
            // for its multi-process lock file. The only channels a guest can
            // obtain come from its own Vfs-mapped file streams, so the file
            // they act on is already inside the sandbox; channel factories
            // (FileChannel.open, SocketChannel, ...) stay denied.
            return null;
        }
        if (name.startsWith("java.nio.channels.")) {
            return "channels are not available: " + name;
        }
        if (name.startsWith("java.lang.invoke.")
                || name.startsWith("java.lang.management.")
                || name.startsWith("java.lang.instrument.")
                || name.startsWith("java.lang.foreign.")
                || name.startsWith("java.lang.constant.")) {
            return "host runtime internals are not available: " + name;
        }
        if (name.equals("java.sql.Date") || name.equals("java.sql.Time")
                || name.equals("java.sql.Timestamp")) {
            // Android's libcore ships these three java.util.Date subclasses,
            // and they are the only java.sql types Gson's SqlTypesSupport
            // touches. They are plain date values with no driver, connection
            // or statement surface, so they stay available while the rest of
            // java.sql remains denied below.
            return null;
        }
        if (name.startsWith("java.rmi.")
                || name.startsWith("java.sql.")
                || name.startsWith("java.awt.")
                || name.startsWith("java.applet.")
                || name.startsWith("java.beans.")) {
            return "host desktop/database access is not available: " + name;
        }
        if (name.equals("java.util.logging.Logger")
                || name.equals("java.util.logging.Level")
                || name.equals("java.util.logging.Handler")
                || name.equals("java.util.logging.LogRecord")
                || name.equals("java.util.logging.Formatter")
                || name.equals("java.util.logging.ErrorManager")) {
            // OkHttp's AndroidLog installs a Handler subclass that forwards
            // log records to android.util.Log; Android's JUL includes this
            // surface. FileHandler/SocketHandler stay denied below because
            // they would write host files/sockets outside the Vfs.
            return null;
        }
        if (name.equals("java.util.logging.FileHandler")
                || name.equals("java.util.logging.SocketHandler")) {
            return "host file/network logging is not available: " + name;
        }
        if (name.startsWith("java.util.logging.")
                || name.startsWith("java.util.prefs.")
                || name.startsWith("java.util.spi.")) {
            return "host configuration/logging is not available: " + name;
        }
        if (name.equals("java.util.ServiceLoader")
                || name.startsWith("java.util.ServiceLoader$")) {
            return "service loading is not available: " + name;
        }
        if (name.equals("java.util.ResourceBundle")
                || name.startsWith("java.util.ResourceBundle$")) {
            return "host resource bundles are not available: " + name;
        }
        if (name.equals("java.util.zip.ZipFile")
                || name.startsWith("java.util.zip.ZipFile$")) {
            // Constructors are rerouted to tartine.guest.GuestZipFile, which
            // resolves the guest path through the Vfs; other uses (getEntry,
            // getInputStream, close) are archive reads on that mapped file.
            return null;
        }
        if (name.equals("java.util.jar.JarFile")
                || name.startsWith("java.util.jar.JarFile$")) {
            return "host archive paths are not available: " + name;
        }
        if (name.equals("java.security.SecureClassLoader")) {
            return "class loading is not available: " + name;
        }
        if (name.startsWith("java.io.")) {
            if (JAVA_IO_ALLOWED.contains(name)) {
                return null;
            }
            return "raw file/stream access is not available: " + name;
        }
        if (name.startsWith("java.lang.")) {
            // java.lang.reflect.Proxy is available (Android supports dynamic
            // proxies; Retrofit builds its API services with them). Creation
            // is bridged to GuestProxy so the guest facade loader is swapped
            // for the real TranslatedLoader; isProxyClass/getInvocationHandler
            // run on the JDK directly.
            for (String denied : JAVA_LANG_DENIED) {
                if (name.equals(denied) || name.startsWith(denied + "$")) {
                    return "host runtime access is not available: " + name;
                }
            }
            if (name.startsWith("java.lang.Process")) {
                return "process access is not available: " + name;
            }
        }
        return null;
    }

    private static String javaxDenial(String name) {
        if (name.equals("javax.net.ssl.SSLServerSocket")
                || name.equals("javax.net.ssl.SSLServerSocketFactory")) {
            return NETWORK_REASON + ": " + name;
        }
        if (name.startsWith("javax.crypto.")
                || name.startsWith("javax.security.cert.")
                // X509Certificate.getSubjectX500Principal (Android API).
                || name.startsWith("javax.security.auth.x500.")
                || name.startsWith("javax.microedition.")
                || name.startsWith("javax.inject.")
                || name.startsWith("javax.annotation.")
                // Android's socket/TLS API (HostnameVerifier, SocketFactory,
                // SSLSocketFactory, X509TrustManager, SSLContext, ...).
                // OkHttp references these in fields and builds its default
                // trust manager while a client is constructed; network I/O
                // calls are rewritten to GuestNetwork for the INTERNET check.
                || name.startsWith("javax.net.")
                // Android ships JAXP in its boot classpath (DocumentBuilderFactory,
                // SAXParserFactory, TransformerFactory, XPathFactory, XMLInputFactory
                // and the rest of javax.xml.*). Libraries such as Simple XML rely
                // on it for local XML parsing; their network URL fetches still go
                // through the guest network policy below.
                || name.startsWith("javax.xml.")) {
            return null;
        }
        return "host extension API is not available: " + name;
    }

    /** Reserved names a guest dex class may never define. */
    static boolean isReservedGuestName(String dottedName) {
        return dottedName.startsWith("java.")
                || dottedName.startsWith("javax.")
                || dottedName.startsWith("jdk.")
                || dottedName.startsWith("sun.")
                || dottedName.startsWith("android.")
                || dottedName.startsWith("tartine.")
                || dottedName.startsWith("org.xmlpull.")
                || dottedName.startsWith("dalvik.")
                || dottedName.startsWith("libcore.");
    }

    /** Class-level metadata denial for a dex-defined guest class. */
    static String guestMetadataDenial(DexClass cls, Predicate<String> isGuest) {
        if (cls.superclass != null) {
            if (cls.superclass.equals("Ljava/io/File;")) {
                return "guest subclasses of java.io.File are not available";
            }
            if (cls.superclass.startsWith("Ljava/io/")
                    && cls.superclass.endsWith(";")) {
                String superInternal = cls.superclass.substring(1,
                        cls.superclass.length() - 1);
                if (FILE_STREAM_CLASSES.contains(superInternal)) {
                    return "guest subclasses of "
                            + superInternal.replace('/', '.')
                            + " are not available";
                }
            }
            String denial = typeDenial(cls.superclass, isGuest);
            if (denial != null) {
                return "superclass " + denial;
            }
        }
        for (String iface : cls.interfaces) {
            String denial = typeDenial(iface, isGuest);
            if (denial != null) {
                return "interface " + denial;
            }
        }
        for (DexClass.DexField field : cls.fields) {
            if (inertMetadataType(field.type)) {
                continue;
            }
            String denial = typeDenial(field.type, isGuest);
            if (denial != null) {
                return "field " + field.name + ": " + denial;
            }
        }
        return null;
    }

    /**
     * Storage-only types a guest class may declare but never operate on.
     *
     * <p>{@code java.lang.ClassLoader} is denied as a live host object
     * because every guest-reachable loader operation is rewritten to
     * {@code GuestClassLoader}. Appcompat nevertheless stores a loader in
     * private fields (for example {@code FragmentTransaction.mClassLoader})
     * that only carry {@code GuestClassLoader} values or null. Allowing the
     * descriptor keeps that metadata loadable; value uses still meet the
     * class and member denials.
     */
    static boolean inertMetadataType(String descriptor) {
        String desc = descriptor;
        while (desc != null && desc.startsWith("[")) {
            desc = desc.substring(1);
        }
        return "Ljava/lang/ClassLoader;".equals(desc);
    }

    /** Denial for a JVM type descriptor, or {@code null} when allowed. */
    static String typeDenial(String descriptor) {
        return typeDenial(descriptor, guestName -> false);
    }

    /** Type denial that treats {@code isGuest} classes as available. */
    static String typeDenial(String descriptor, Predicate<String> isGuest) {
        if (descriptor == null || descriptor.isEmpty()) {
            return null;
        }
        String desc = descriptor;
        while (desc.startsWith("[")) {
            desc = desc.substring(1);
        }
        if (desc.startsWith("L") && desc.endsWith(";")) {
            return classDenial(desc.substring(1, desc.length() - 1), isGuest);
        }
        return null; // primitive or void
    }

    /** Denial for a method/field reference, or {@code null} when allowed. */
    static String memberDenial(String owner, String name, String desc,
            boolean method) {
        return memberDenial(owner, name, desc, method, guestName -> false);
    }

    /** Member denial that treats {@code isGuest} owners as available. */
    static String memberDenial(String owner, String name, String desc,
            boolean method, Predicate<String> isGuest) {
        String ownerDenial = classDenial(owner, isGuest);
        if (ownerDenial != null) {
            return ownerDenial;
        }
        if (isGuest.test(owner)) {
            return null;
        }
        if (isMetadataOnlyNetwork(owner)) {
            if (!method) {
                return null;
            }
            return NETWORK_REASON + ": " + owner.replace('/', '.')
                    + "." + name;
        }
        if (owner.equals("java/lang/ClassLoader")) {
            // The type is legal: Bundle.getClassLoader() and friends hand the
            // guest's own loader back. Only the members SandboxPass rewrites
            // to GuestClassLoader are callable; system loaders, constructors
            // and defineClass stay host-runtime denials.
            if (method && CLASS_LOADER_ALLOWED.contains(name)) {
                return null;
            }
            return "host class loader access is not available: ClassLoader."
                    + name;
        }
        if (!method) {
            return fieldDenial(owner, name, desc, isGuest);
        }
        if (owner.equals("java/io/File")) {
            return fileMethodDenial(name, desc);
        }
        if (FILE_STREAM_CLASSES.contains(owner) && name.equals("<init>")) {
            // The pass rewrites the supported file-backed constructors to
            // the tartine.guest.GuestFile* subclasses before this table
            // runs; anything reaching here (unsupported descriptor, method
            // handle, missed rewrite) is a named denial.
            boolean fileBacked = !owner.equals("java/io/PrintStream")
                    && !owner.equals("java/io/PrintWriter")
                    || fileConstructor(desc);
            if (fileBacked) {
                return "file-backed " + owner.replace('/', '.')
                        + " construction is not available";
            }
        }
        if (owner.equals("java/util/Scanner") && name.equals("<init>")
                && (desc.startsWith("(Ljava/io/File;")
                    || desc.startsWith("(Ljava/nio/file/Path;"))) {
            return "file-backed Scanner construction is not available";
        }
        if (owner.equals("java/util/Formatter") && name.equals("<init>")
                && (desc.startsWith("(Ljava/io/File;")
                    || desc.startsWith("(Ljava/lang/String;")
                    || desc.startsWith("(Ljava/nio/file/Path;"))) {
            return "file-backed Formatter construction is not available";
        }
        String networkDenial = networkMemberDenial(owner, name, desc);
        if (networkDenial != null) {
            return networkDenial;
        }
        if (owner.equals("java/lang/Runtime")) {
            // Runtime is a real host type; only the allowlisted members pass
            // (getRuntime, the memory/CPU queries, shutdown hooks). Process
            // control and native loading stay denied, as in SandboxPass.
            if (name.equals("getRuntime") || RUNTIME_ALLOWED.contains(name)) {
                return null;
            }
            return "Runtime." + name + " is not available";
        }
        if (owner.equals("java/lang/SecurityManager")) {
            // The type is linkage-compatible with Android's legacy API, but
            // guests cannot construct one. Lottie's thread factory only reads
            // its group on the unreachable non-null branch of the null probe.
            if (name.equals("getThreadGroup")
                    && desc.equals("()Ljava/lang/ThreadGroup;")) {
                return null;
            }
            return "SecurityManager." + name + " is not available";
        }
        if (owner.equals("java/lang/System")) {
            if (SYSTEM_DENIED.contains(name)) {
                return "System." + name + " is not available";
            }
        }
        if (owner.equals("java/lang/Thread")
                && THREAD_DENIED.contains(name)) {
            return "Thread." + name + " is not available";
        }
        if (owner.equals("java/lang/Class")) {
            if (CLASS_DENIED.contains(name)) {
                return "Class." + name + " is not available";
            }
            if (name.equals("forName")) {
                return "Class.forName outside the guest loader is not available";
            }
        }
        if (owner.equals("java/lang/reflect/AccessibleObject")
                && (name.equals("setAccessible") || name.equals("trySetAccessible"))) {
            return "reflective accessibility is not available";
        }
        if (owner.equals("java/lang/reflect/Method")
                && (name.equals("invoke") || name.equals("setAccessible")
                    || name.equals("trySetAccessible"))) {
            return "reflective invocation is not available";
        }
        if (owner.equals("java/lang/reflect/Constructor")
                && (name.equals("newInstance") || name.equals("setAccessible")
                    || name.equals("trySetAccessible"))) {
            return "reflective construction is not available";
        }
        if (owner.equals("java/lang/reflect/Field")
                && FIELD_DENIED.contains(name)) {
            return "reflective field access is not available";
        }
        String returnDenial = returnTypeDenial(desc, isGuest);
        if (returnDenial != null) {
            return returnDenial;
        }
        return null;
    }

    /** Whether a socket constructor is rewritten to its guest subclass. */
    static boolean networkCtorSupported(String owner, String desc) {
        if (owner.equals("java/net/Socket")) {
            return oneOf(desc,
                    "()V",
                    "(Ljava/net/Proxy;)V",
                    "(Ljava/lang/String;I)V",
                    "(Ljava/net/InetAddress;I)V",
                    "(Ljava/lang/String;ILjava/net/InetAddress;I)V",
                    "(Ljava/net/InetAddress;ILjava/net/InetAddress;I)V",
                    "(Ljava/lang/String;IZ)V",
                    "(Ljava/net/InetAddress;IZ)V");
        }
        if (owner.equals("java/net/InetSocketAddress")) {
            return oneOf(desc,
                    "(I)V",
                    "(Ljava/net/InetAddress;I)V",
                    "(Ljava/lang/String;I)V");
        }
        if (owner.equals("java/net/DatagramSocket")) {
            return oneOf(desc,
                    "()V",
                    "(I)V",
                    "(ILjava/net/InetAddress;)V",
                    "(Ljava/net/SocketAddress;)V");
        }
        return false;
    }

    /**
     * Returns the GuestNetwork receiver type for a mediated call, or null
     * when the call is ordinary metadata/configuration. Static DNS methods
     * also return their owner; {@link SandboxPass} retains their descriptor
     * instead of adding a receiver.
     */
    static String networkFacadeReceiver(String owner, String name,
            String desc) {
        switch (owner) {
            case "java/net/DatagramSocket":
                return (name.equals("send") || name.equals("receive"))
                        && desc.equals("(Ljava/net/DatagramPacket;)V")
                        ? owner : null;
            case "java/net/InetAddress":
                if (name.equals("getByName")
                        && desc.equals("(Ljava/lang/String;)Ljava/net/InetAddress;")
                        || name.equals("getAllByName")
                        && desc.equals("(Ljava/lang/String;)[Ljava/net/InetAddress;")
                        || name.equals("getLocalHost")
                        && desc.equals("()Ljava/net/InetAddress;")
                        || name.equals("getHostName")
                        && desc.equals("()Ljava/lang/String;")
                        || name.equals("getCanonicalHostName")
                        && desc.equals("()Ljava/lang/String;")
                        || name.equals("isReachable") && oneOf(desc,
                            "(I)Z", "(Ljava/net/NetworkInterface;II)Z")) {
                    return owner;
                }
                return null;
            case "java/net/InetSocketAddress":
                return name.equals("getHostName")
                        && desc.equals("()Ljava/lang/String;") ? owner : null;
            case "java/net/Socket":
            case "javax/net/ssl/SSLSocket":
                if (name.equals("connect") && oneOf(desc,
                        "(Ljava/net/SocketAddress;)V",
                        "(Ljava/net/SocketAddress;I)V")
                        || name.equals("bind")
                        && desc.equals("(Ljava/net/SocketAddress;)V")
                        || name.equals("getInputStream")
                        && desc.equals("()Ljava/io/InputStream;")
                        || name.equals("getOutputStream")
                        && desc.equals("()Ljava/io/OutputStream;")
                        || name.equals("sendUrgentData") && desc.equals("(I)V")
                        || (name.equals("shutdownInput")
                            || name.equals("shutdownOutput"))
                        && desc.equals("()V")) {
                    return "java/net/Socket";
                }
                if (owner.equals("javax/net/ssl/SSLSocket")
                        && (name.equals("startHandshake") && desc.equals("()V")
                            || name.equals("getSession")
                                && desc.equals("()Ljavax/net/ssl/SSLSession;"))) {
                    return owner;
                }
                return null;
            case "javax/net/SocketFactory":
            case "javax/net/ssl/SSLSocketFactory":
                if (name.equals("createSocket") && oneOf(desc,
                        "(Ljava/lang/String;I)Ljava/net/Socket;",
                        "(Ljava/lang/String;ILjava/net/InetAddress;I)"
                            + "Ljava/net/Socket;",
                        "(Ljava/net/InetAddress;I)Ljava/net/Socket;",
                        "(Ljava/net/InetAddress;ILjava/net/InetAddress;I)"
                            + "Ljava/net/Socket;")) {
                    return "javax/net/SocketFactory";
                }
                if (owner.equals("javax/net/ssl/SSLSocketFactory")
                        && name.equals("createSocket") && oneOf(desc,
                            "(Ljava/net/Socket;Ljava/lang/String;IZ)"
                                + "Ljava/net/Socket;",
                            "(Ljava/net/Socket;Ljava/io/InputStream;Z)"
                                + "Ljava/net/Socket;")) {
                    return owner;
                }
                return null;
            case "java/net/URL":
                if (name.equals("openConnection") && oneOf(desc,
                        "()Ljava/net/URLConnection;",
                        "(Ljava/net/Proxy;)Ljava/net/URLConnection;")
                        || name.equals("openStream")
                        && desc.equals("()Ljava/io/InputStream;")
                        || name.equals("getContent") && oneOf(desc,
                        "()Ljava/lang/Object;",
                        "([Ljava/lang/Class;)Ljava/lang/Object;")) {
                    return owner;
                }
                return null;
            case "java/net/URLConnection":
            case "java/net/HttpURLConnection":
            case "javax/net/ssl/HttpsURLConnection":
                if (urlConnectionRead(name, desc)) {
                    return "java/net/URLConnection";
                }
                if (!owner.equals("java/net/URLConnection")
                        && (name.equals("getResponseCode") && desc.equals("()I")
                            || name.equals("getResponseMessage")
                                && desc.equals("()Ljava/lang/String;")
                            || name.equals("getErrorStream")
                                && desc.equals("()Ljava/io/InputStream;"))) {
                    return "java/net/HttpURLConnection";
                }
                return null;
            default:
                return null;
        }
    }

    private static boolean urlConnectionRead(String name, String desc) {
        return name.equals("connect") && desc.equals("()V")
                || name.equals("getInputStream")
                    && desc.equals("()Ljava/io/InputStream;")
                || name.equals("getOutputStream")
                    && desc.equals("()Ljava/io/OutputStream;")
                || name.equals("getContent") && oneOf(desc,
                    "()Ljava/lang/Object;",
                    "([Ljava/lang/Class;)Ljava/lang/Object;")
                || name.equals("getContentLength") && desc.equals("()I")
                || name.equals("getContentLengthLong") && desc.equals("()J")
                || (name.equals("getContentType")
                        || name.equals("getContentEncoding"))
                    && desc.equals("()Ljava/lang/String;")
                || (name.equals("getExpiration") || name.equals("getDate")
                        || name.equals("getLastModified")) && desc.equals("()J")
                || name.equals("getHeaderField") && oneOf(desc,
                    "(Ljava/lang/String;)Ljava/lang/String;",
                    "(I)Ljava/lang/String;")
                || name.equals("getHeaderFields")
                    && desc.equals("()Ljava/util/Map;")
                || name.equals("getHeaderFieldKey")
                    && desc.equals("(I)Ljava/lang/String;")
                || name.equals("getHeaderFieldInt")
                    && desc.equals("(Ljava/lang/String;I)I")
                || (name.equals("getHeaderFieldLong")
                        || name.equals("getHeaderFieldDate"))
                    && desc.equals("(Ljava/lang/String;J)J");
    }

    private static String networkMemberDenial(String owner, String name,
            String desc) {
        if ((owner.equals("java/net/Socket")
                    || owner.equals("java/net/InetSocketAddress")
                    || owner.equals("java/net/DatagramSocket")
                    || owner.equals("javax/net/ssl/SSLSocket"))
                && name.equals("<init>")) {
            return NETWORK_REASON + ": unrewritten " + owner.replace('/', '.')
                    + " constructor";
        }
        if (networkFacadeReceiver(owner, name, desc) != null) {
            return NETWORK_REASON + ": unrewritten " + owner.replace('/', '.')
                    + "." + name;
        }
        if (owner.equals("java/net/Socket") && name.equals("setSocketImplFactory")
                || owner.equals("java/net/URL")
                    && name.equals("setURLStreamHandlerFactory")
                || owner.equals("java/net/URLConnection")
                    && name.equals("setContentHandlerFactory")) {
            return "host network configuration is not available: "
                    + owner.replace('/', '.') + "." + name;
        }
        return null;
    }

    private static boolean oneOf(String actual, String... expected) {
        for (String candidate : expected) {
            if (actual.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    private static String fieldDenial(String owner, String name, String desc,
            Predicate<String> isGuest) {
        if (owner.equals("java/lang/System")) {
            if (name.equals("out") || name.equals("err")) {
                return null;
            }
            return "System." + name + " is not available";
        }
        if (owner.equals("java/io/File")) {
            if (name.equals("separator") || name.equals("separatorChar")
                    || name.equals("pathSeparator")
                    || name.equals("pathSeparatorChar")) {
                return null;
            }
            return "File." + name + " is not available";
        }
        return typeDenial(desc, isGuest);
    }

    private static String fileMethodDenial(String name, String desc) {
        if (name.equals("<init>")) {
            if (desc.equals("(Ljava/lang/String;)V")
                    || desc.equals("(Ljava/lang/String;Ljava/lang/String;)V")
                    || desc.equals("(Ljava/io/File;Ljava/lang/String;)V")) {
                return null; // rewritten to tartine/guest/GuestFile.<init>
            }
            return "File constructor is not available: " + desc;
        }
        if (name.equals("createTempFile") || name.equals("listRoots")) {
            return "File." + name + " is not available";
        }
        if (name.equals("toPath") || name.equals("toURI")
                || name.equals("toURL") || name.equals("deleteOnExit")) {
            return "File." + name + " is not available";
        }
        return null; // instance calls are rewritten to GuestFiles
    }

    private static boolean fileConstructor(String desc) {
        return desc.startsWith("(Ljava/io/File;")
                || desc.startsWith("(Ljava/lang/String;");
    }

    private static String returnTypeDenial(String desc,
            Predicate<String> isGuest) {
        if (desc == null || !desc.startsWith("(")) {
            return null;
        }
        Type returnType = Type.getReturnType(desc);
        return typeDenial(returnType.getDescriptor(), isGuest);
    }

    /** Denial for a method handle constant, or {@code null} when allowed. */
    static String handleDenial(String owner, String name, String desc) {
        return handleDenial(owner, name, desc, guestName -> false);
    }

    /** Handle denial that treats {@code isGuest} owners as available. */
    static String handleDenial(String owner, String name, String desc,
            Predicate<String> isGuest) {
        if (isGuest.test(owner)) {
            return null;
        }
        if (owner.equals("java/io/File")
                || owner.equals("java/lang/System")
                || owner.equals("java/lang/Class")
                || owner.equals("java/lang/Thread")
                || owner.startsWith("java/lang/reflect/")) {
            return "method handle to " + owner.replace('/', '.')
                    + "." + name + " is not available";
        }
        return memberDenial(owner, name, desc, true, isGuest);
    }

    /** Denial for an invokedynamic bootstrap target. */
    static String bootstrapDenial(String owner, String name, String desc,
            Predicate<String> isGuest) {
        if (isGuest.test(owner)) {
            return null;
        }
        if (owner.equals("java/lang/invoke/LambdaMetafactory")
                || owner.equals("java/lang/invoke/StringConcatFactory")
                || owner.equals("java/lang/runtime/ObjectMethods")) {
            return null;
        }
        if (owner.startsWith("java/lang/invoke/")) {
            return "invokedynamic bootstrap is not available: "
                    + owner.replace('/', '.') + "." + name;
        }
        return memberDenial(owner, name, desc, true, isGuest);
    }

    /** Denial for any class mentioned by a method type descriptor. */
    static String methodTypeDenial(String desc, Predicate<String> isGuest) {
        if (desc == null || !desc.startsWith("(")) {
            return typeDenial(desc, isGuest);
        }
        for (Type argument : Type.getArgumentTypes(desc)) {
            String denial = typeDenial(argument.getDescriptor(), isGuest);
            if (denial != null) {
                return denial;
            }
        }
        return typeDenial(Type.getReturnType(desc).getDescriptor(), isGuest);
    }
}
