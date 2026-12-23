package tartine.tx;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexSet;
import tartine.guest.SandboxDenied;

/**
 * Classloader over translated DEX classes: guest types resolve from an
 * installed translation cache when one is supplied, otherwise by translating
 * the DEX class into JVM bytecode on first use.
 *
 * <p>The optional installed JAR is keyed and validated by
 * {@code tartine.fw.InstallationManager} before this loader is built; the
 * loader only checks that the class entry exists. A missing entry falls back
 * to lazy DEX translation, so sandbox-refused and translator-skipped classes
 * keep their previous failure behavior instead of making the whole install
 * unusable.
 *
 * <p>The JVM resolves every type mentioned by a translated class through
 * this loader, including types the guest may never use itself (for example
 * {@code java.lang.ClassLoader} in a framework method signature). Linkage
 * therefore resolves host types through the parent without the policy
 * filter; guest-reachable lookups go through {@link #loadGuestClass}, which
 * applies {@link SandboxPolicy} first. Guest code cannot reach this loader
 * directly: {@code Class.getClassLoader} is rewritten to
 * {@link tartine.guest.GuestReflect} and {@code tartine.*} is denied to the
 * guest.
 *
 * <p>Guest classes always win over host classes, so a dex-defined type can
 * never be shadowed by the host; the inverse is refused: reserved names
 * ({@code java.*}, {@code javax.*}, {@code android.*}, {@code tartine.*} and
 * friends) can never be defined by the guest dex set either.
 */
public final class TranslatedLoader extends ClassLoader implements AutoCloseable {
    private static final Logger log =
            Logger.getLogger(TranslatedLoader.class.getName());

    /** Non-class entry listing every guest type descriptor in the JAR. */
    public static final String CLASS_INDEX = "META-INF/tartine-classes.txt";

    private final Set<String> guestTypes;
    private final ZipFile installedJar;
    private final Callable<DexSet> dexLoader;
    private final Object dexLock = new Object();
    private volatile DexState state;

    private static final class DexState {
        final DexSet dex;
        final List<DexClass> allClasses;
        final Map<String, DexClass> byType;
        final Set<String> guestInterfaces;
        final Map<String, List<DexClass.DexField>> fieldSynths;
        final ReferenceResolver resolver;

        DexState(DexSet dex, ClassLoader parent) {
            List<DexClass> all = new ArrayList<>();
            Map<String, DexClass> types = new HashMap<>();
            Set<String> ifaces = new HashSet<>();
            for (Dex d : dex.dexes()) {
                all.addAll(d.classes());
                for (DexClass c : d.classes()) {
                    // First definition wins, matching DexSet.findClass order.
                    types.putIfAbsent(c.type, c);
                    if ((c.accessFlags & TxTranslator.ACC_INTERFACE) != 0) {
                        ifaces.add(c.type);
                    }
                }
            }
            this.dex = dex;
            this.allClasses = List.copyOf(all);
            this.byType = Map.copyOf(types);
            this.guestInterfaces = Set.copyOf(ifaces);
            this.fieldSynths = TxTranslator.fieldSynths(all);
            this.resolver = new ReferenceResolver(byType::get,
                    fieldSynths, guestInterfaces, parent);
        }
    }

    /** Builds the guest loader over a dex set; {@code parent} is the host loader. */
    public TranslatedLoader(ClassLoader parent, DexSet dex) {
        this(parent, dex, (ZipFile) null);
    }

    /**
     * Builds the guest loader over a validated installed JAR; a missing class
     * entry falls back to lazy DEX translation.
     */
    public TranslatedLoader(ClassLoader parent, DexSet dex, Path installedJar)
            throws IOException {
        this(parent, dex, installedJar == null ? null
                : new ZipFile(installedJar.toFile()));
    }

    private TranslatedLoader(ClassLoader parent, DexSet dex, ZipFile installedJar) {
        super(parent);
        this.installedJar = installedJar;
        this.dexLoader = null;
        DexState initial = new DexState(dex, parent);
        this.state = initial;
        this.guestTypes = initial.byType.keySet();
    }

    private TranslatedLoader(ClassLoader parent, ZipFile installedJar,
            Callable<DexSet> dexLoader) throws IOException {
        super(parent);
        this.installedJar = installedJar;
        this.dexLoader = dexLoader;
        this.state = null;
        this.guestTypes = readClassIndex(installedJar);
    }

    /**
     * Builds a loader from an installed JAR without reading any DEX file. The
     * supplied loader creates the DEX model only when a class is indexed in
     * the JAR but absent from its class entries.
     */
    public static TranslatedLoader fromInstalledJar(ClassLoader parent,
            Path installedJar, Callable<DexSet> dexLoader) throws IOException {
        if (installedJar == null) {
            throw new IllegalArgumentException("installedJar");
        }
        ZipFile jar = new ZipFile(installedJar.toFile());
        try {
            return new TranslatedLoader(parent, jar, dexLoader);
        } catch (IOException | RuntimeException e) {
            jar.close();
            throw e;
        }
    }

    private static Set<String> readClassIndex(ZipFile jar) throws IOException {
        ZipEntry entry = jar.getEntry(CLASS_INDEX);
        if (entry == null) {
            throw new IOException("installed JAR has no class index");
        }
        Set<String> types = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(jar.getInputStream(entry),
                        StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String type = line.trim();
                if (!type.isEmpty()) {
                    types.add(type);
                }
            }
        }
        return Set.copyOf(types);
    }

    private DexState dexState() {
        DexState current = state;
        if (current != null) {
            return current;
        }
        synchronized (dexLock) {
            current = state;
            if (current != null) {
                return current;
            }
            if (dexLoader == null) {
                throw new IllegalStateException("no DEX source configured");
            }
            try {
                current = new DexState(dexLoader.call(), getParent());
            } catch (Exception e) {
                throw new IllegalStateException("cannot load DEX fallback", e);
            }
            state = current;
            return current;
        }
    }

    /**
     * Whether the dex set defines {@code internalName}; also the predicate
     * the translation pass uses to tell guest classes from host classes.
     */
    public boolean isGuest(String internalName) {
        return guestTypes.contains("L" + internalName + ";");
    }

    /**
     * Guest-first class resolution. Arrays are built from their component;
     * dex classes go through translation unless they squat on a reserved
     * name; host classes go through the sandbox allowlist.
     */
    @Override
    protected Class<?> loadClass(String name, boolean resolve)
            throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null) {
                if (name.startsWith("[")) {
                    loaded = loadArray(name);
                } else {
                    String desc = "L" + name.replace('.', '/') + ";";
                    if (guestTypes.contains(desc)
                            && SandboxPolicy.isReservedGuestName(name)) {
                        // A dex class squatting on a platform name never
                        // shadows the boot classpath: ART resolves the
                        // framework/JDK class, so answer that when the host
                        // provides it (apps bundle android.window.* stubs).
                        // Only deny when no such host class exists.
                        try {
                            loaded = loadHost(name);
                        } catch (ClassNotFoundException e) {
                            throw new ClassNotFoundException(
                                    "Tartine: sandbox denied: guest-defined "
                                    + name + " is not available", e);
                        }
                    } else if (guestTypes.contains(desc)) {
                        loaded = findClass(name);
                    } else {
                        loaded = loadHost(name);
                    }
                }
            }
            if (resolve && !loaded.isArray()) {
                resolveClass(loaded);
            }
            return loaded;
        }
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        if (SandboxPolicy.isReservedGuestName(name)) {
            throw new ClassNotFoundException("Tartine: sandbox denied:"
                    + " guest-defined " + name + " is not available");
        }
        String desc = "L" + name.replace('.', '/') + ";";
        if (!guestTypes.contains(desc)) {
            throw new ClassNotFoundException("Tartine: no class " + name);
        }
        Class<?> loaded = findLoadedClass(name);
        if (loaded != null) {
            return loaded;
        }
        // defineClass is reentrant here: defining a guest resolves its
        // superclass (also a guest) through this very method, nested on the
        // same thread. So translation happens lock-free and pure (it only
        // reads the dex model), and the definition itself is serialized:
        // ConcurrentHashMap.computeIfAbsent would abort that recursion with
        // "Recursive update".
        //
        // A method the translator's kind-lattice probe accepts may still
        // fail the JVM verifier (a shape the probe cannot model, e.g. an
        // uninitialized new-instance local merged with null at a handler).
        // Catch that here, degrade just the offending method to its named
        // gap, and re-translate; the class still defines.
        Set<String> forceGap = new LinkedHashSet<>();
        for (int attempt = 0; ; attempt++) {
            final byte[] bytes;
            try {
                byte[] installed = attempt == 0 ? installedBytes(name) : null;
                if (installed != null) {
                    bytes = installed;
                } else {
                    DexState current = dexState();
                    DexClass cls = current.byType.get(desc);
                    if (cls == null) {
                        throw new ClassNotFoundException(
                                "Tartine: no class " + name);
                    }
                    String denial = SandboxPolicy.guestMetadataDenial(
                            cls, this::isGuest);
                    if (denial != null) {
                        throw new ClassNotFoundException(
                                "Tartine: sandbox denied: " + denial);
                    }
                    bytes = TxTranslator.translate(cls, current.fieldSynths,
                            current.guestInterfaces, current.byType::get,
                            getParent(), current.resolver, forceGap);
                }
            } catch (SandboxDenied e) {
                throw new ClassNotFoundException(
                        "Tartine: sandbox denied: " + e.getMessage(), e);
            } catch (RuntimeException e) {
                throw new IllegalStateException(
                        "translate " + desc + " failed", e);
            }
            synchronized (this) {
                loaded = findLoadedClass(name); // another thread may have won
                if (loaded != null) {
                    break;
                }
                try {
                    loaded = defineClass(name, bytes, 0, bytes.length);
                    // defineClass only defines; HotSpot verifies at link
                    // time, so force linking now to surface a VerifyError
                    // here, while we can still re-translate.
                    resolveClass(loaded);
                    break;
                } catch (VerifyError | ClassFormatError e) {
                    String signature = verifySignature(e);
                    if (signature == null || attempt >= 16
                            || !forceGap.add(signature)) {
                        throw e;
                    }
                    log.log(Level.WARNING, "degrading " + desc + "->"
                            + signature + " after "
                            + e.getClass().getSimpleName());
                }
            }
        }
        return loaded;
    }

    /**
     * Reads a class byte array from the installed JAR, or null when this
     * loader has no cache or the class was skipped during installation.
     * Unreadable entries fall back to lazy translation instead of failing
     * the whole run.
     */
    private byte[] installedBytes(String name) {
        if (installedJar == null) {
            return null;
        }
        try {
            ZipEntry entry = installedJar.getEntry(
                    name.replace('.', '/') + ".class");
            if (entry == null) {
                return null;
            }
            try (InputStream in = installedJar.getInputStream(entry)) {
                return in.readAllBytes();
            }
        } catch (IOException | IllegalStateException e) {
            // The GUI can close its loader while guest worker pools are still
            // draining. Fall back to the in-memory dex instead of failing the
            // class load with ZipFile's "zip file closed" IllegalStateException.
            log.log(Level.FINE, "installed class unreadable: " + name, e);
            return null;
        }
    }

    /** Closes the installed JAR, when one was opened. */
    @Override
    public void close() {
        if (installedJar == null) {
            return;
        }
        try {
            installedJar.close();
        } catch (IOException e) {
            log.log(Level.FINE, "installed JAR close failed", e);
        }
    }

    /**
     * Extracts the {@code name(desc)ret} signature of the method a JVM
     * verification error names, or null when the message does not carry one.
     * Example location line: {@code f33.f(Ljava/lang/String;)V @12: aload}.
     */
    private static String verifySignature(Throwable error) {
        String message = error.getMessage();
        if (message == null) {
            return null;
        }
        int at = message.indexOf("Location:");
        if (at < 0) {
            return null;
        }
        String rest = message.substring(at + "Location:".length()).trim();
        int space = rest.indexOf(' ');
        if (space >= 0) {
            rest = rest.substring(0, space);
        }
        int paren = rest.indexOf('(');
        if (paren < 0) {
            return null;
        }
        int dot = rest.lastIndexOf('.', paren);
        String signature = dot >= 0 ? rest.substring(dot + 1) : rest;
        return signature.isEmpty() ? null : signature;
    }

    /** Builds an array class from its descriptor-style JVM name. */
    private Class<?> loadArray(String name) throws ClassNotFoundException {
        String component = name.substring(1);
        Class<?> componentClass;
        if (component.startsWith("[")) {
            componentClass = loadClass(component);
        } else if (component.startsWith("L") && component.endsWith(";")) {
            componentClass = loadClass(
                    component.substring(1, component.length() - 1)
                            .replace('/', '.'));
        } else {
            componentClass = switch (component.charAt(0)) {
                case 'Z' -> boolean.class;
                case 'B' -> byte.class;
                case 'C' -> char.class;
                case 'S' -> short.class;
                case 'I' -> int.class;
                case 'J' -> long.class;
                case 'F' -> float.class;
                case 'D' -> double.class;
                default -> throw new ClassNotFoundException(
                        "Tartine: bad array name " + name);
            };
        }
        return java.lang.reflect.Array.newInstance(componentClass, 0).getClass();
    }

    /**
     * Guest-reachable lookup. Applies the sandbox allowlist before
     * delegating to {@link #loadClass}; the guest loader facade and the
     * {@code Class.forName} bridge are the only callers.
     */
    public Class<?> loadGuestClass(String name) throws ClassNotFoundException {
        String internal = name.replace('.', '/');
        String denial = name.startsWith("[")
                ? SandboxPolicy.typeDenial(internal, this::isGuest)
                : SandboxPolicy.classDenial(internal, this::isGuest);
        if (denial != null) {
            throw new ClassNotFoundException(
                    "Tartine: sandbox denied: " + denial);
        }
        return loadClass(name);
    }

    /** Host loading for JVM linkage; guest lookups use {@link #loadGuestClass}. */
    private Class<?> loadHost(String name) throws ClassNotFoundException {
        ClassLoader parent = getParent();
        try {
            return parent == null
                    ? Class.forName(name, false, null)
                    : parent.loadClass(name);
        } catch (ClassNotFoundException e) {
            throw new ClassNotFoundException("Tartine: no class " + name, e);
        }
    }

    /**
     * Resource lookup is part of the denied host surface: the loader
     * answers "nothing" rather than exposing host classpath resources.
     * Guest code cannot reach these without a loader reference, which the
     * sandbox denies at the call site.
     */
    @Override
    public URL getResource(String name) {
        return null;
    }

    @Override
    public Enumeration<URL> getResources(String name) {
        return Collections.emptyEnumeration();
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        return null;
    }

    @Override
    public String toString() {
        DexState current = state;
        int count = current != null ? current.dex.classCount()
                : guestTypes.size();
        return "TranslatedLoader(" + count + " classes)";
    }

    /** Guest dex-owned interface descriptors (probe harness seam). */
    public Set<String> guestInterfaces() {
        return Collections.unmodifiableSet(dexState().guestInterfaces);
    }

    /** Undeclared referenced fields (probe harness seam). */
    public Map<String, List<DexClass.DexField>> fieldSynths() {
        return Collections.unmodifiableMap(dexState().fieldSynths);
    }

    /** Dex model lookup by descriptor (probe harness seam). */
    public Function<String, DexClass> dexLookup() {
        DexState current = dexState();
        return current.byType::get;
    }

    /** Shared translation-time resolver (probe harness seam). */
    public ReferenceResolver resolver() {
        return dexState().resolver;
    }

    /**
     * Unresolved references across the whole dex set, sorted and
     * deduplicated. Translation itself stays per-method and lazy; this is
     * the up-front census behind the {@code refs} command.
     */
    public List<ReferenceResolver.Problem> referenceProblems() {
        DexState current = dexState();
        return current.resolver.problems(current.allClasses);
    }

    /** Translates eagerly, creating an IOException on the first gap. */
    public byte[] translateClass(String name) throws IOException {
        DexState current = dexState();
        DexClass cls = current.byType.get("L"
                + name.replace('.', '/') + ";");
        if (cls == null) {
            throw new IOException("no class " + name + " index");
        }
        if (SandboxPolicy.isReservedGuestName(name)) {
            throw new IOException("sandbox denied: guest-defined " + name);
        }
        String denial = SandboxPolicy.guestMetadataDenial(cls, this::isGuest);
        if (denial != null) {
            throw new IOException("sandbox denied: " + denial);
        }
        try {
            return TxTranslator.translate(cls, current.fieldSynths,
                    current.guestInterfaces, current.byType::get,
                    getParent(), current.resolver);
        } catch (TxTranslator.TxGap e) {
            throw new IOException("translate " + cls.type + ": " + e.getMessage(), e);
        } catch (SandboxDenied e) {
            throw new IOException("translate " + cls.type + ": sandbox denied: "
                    + e.getMessage(), e);
        }
    }
}
