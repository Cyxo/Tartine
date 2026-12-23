package tartine;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ProviderInfo;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Looper;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewRootImpl;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.util.TraceClassVisitor;
import tartine.apk.Abi;
import tartine.apk.ApkReader;
import tartine.apk.ApkSignature;
import tartine.apk.AppIcon;
import tartine.apk.AppMetadata;
import tartine.apk.AppName;
import tartine.apk.BinaryXml;
import tartine.apk.FrameworkResourceHost;
import tartine.apk.ResourceHostAdapter;
import tartine.apk.ResourceTable;
import tartine.config.HostConfig;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexDump;
import tartine.dex.DexSet;
import tartine.fw.ActivityTaskManager;
import tartine.fw.AppContext;
import tartine.fw.AppFiles;
import tartine.fw.AppResources;
import tartine.fw.Clipboard;
import tartine.fw.ContentProviders;
import tartine.fw.DisplayConfig;
import tartine.fw.InstallationManager;
import tartine.fw.LocalServices;
import tartine.fw.PackageConfig;
import tartine.fw.PermissionManager;
import tartine.fw.PermissionPrompt;
import tartine.fw.ResValue;
import tartine.gfx.GfxBackend;
import tartine.gfx.skija.SkijaBackend;
import tartine.graphics.FallbackWindowIcon;
import tartine.graphics.FrameDump;
import tartine.graphics.GuestSurface;
import tartine.graphics.HostDisplay;
import tartine.graphics.HostDisplays;
import tartine.graphics.RenderLoop;
import tartine.graphics.WindowIcon;
import tartine.guest.GuestResources;
import tartine.guest.GuestThreads;
import tartine.runtime.Vfs;
import tartine.tx.InstallProgress;
import tartine.tx.Installer;
import tartine.tx.ReferenceResolver;
import tartine.tx.StrictAudit;
import tartine.tx.TranslatedLoader;
import tartine.tx.TranslatorVersion;
import tartine.tx.TxTranslator;

/**
 * Entry point.
 *
 * <ul>
 * <li>{@code apk <file.apk>} — headless APK summary: manifest, code, libraries.
 * <li>{@code run <file.apk>} — headless probe through the translation loader
 * ({@code tartine.tx}: real JVM bytecode, framework module classes, host JDK),
 * executing the launcher activity's {@code onCreate} until the first gap.
 * <li>{@code gui <file.apk> [timeoutSecs]} — the same translated launch, then
 * shows the activity window on desktop. Guest code runs on its main-looper
 * thread and posts the finished raster through {@code HostDisplay} to the
 * host UI thread that owns GLFW. {@code txrun}/{@code txgui} are kept as
 * aliases.
 * <li>{@code dump <file.dex>} — prints our instruction dump of a dex file.
 * {@code txdump} is kept as an alias for the translated-class dump.
 * <li>{@code refs <file.apk>} — unresolved-reference census over every dex
 * class, before any translation.
 * <li>{@code strict <file.apk> [classFilter]} — strict translation audit:
 * translates every class (or descriptor substring matches) and fails on any
 * translator gap while aggregating expected sandbox denials.
 * </ul>
 */
public final class Main {
    private static final Logger log = Logger.getLogger(Main.class.getName());

    /** Optional {@code --activity <name>} override, resolved in txLaunch. */
    private static String activityOverrideName;

    /** Optional {@code --data <uri>} deep-link data for the launch intent. */
    private static String launchDataUri;

    /** Optional {@code --frames-dir <dir>} PNG dump of presented frames. */
    private static Path framesDirectory;

    /** Install progress UI; {@code --no-progress} or config can turn it off. */
    private static volatile boolean progressEnabled = true;

    private Main() {
    }

    /** Runs the CLI subcommand named by the first argument. */
    public static void main(String[] args) {
        final String cliLogLevel = parseLogLevelArg(args);
        final String activityOverride = parseActivityArg(args);
        final String dataUri = parseDataArg(args);
        final String framesDir = parseFramesDirArg(args);
        final boolean noProgress = parseNoProgressArg(args);
        java.util.List<String> kept = new java.util.ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--log-level") || arg.equals("-l")) {
                i++; // skip the value already captured
            } else if (arg.startsWith("--log-level=")) {
                // value attached; already captured
            } else if (arg.equals("--activity") || arg.equals("-a")) {
                i++; // skip the value already captured
            } else if (arg.startsWith("--activity=")) {
                // value attached; already captured
            } else if (arg.equals("--data") || arg.equals("-d")) {
                i++; // skip the value already captured
            } else if (arg.startsWith("--data=")) {
                // value attached; already captured
            } else if (arg.equals("--frames-dir")) {
                i++; // skip the value already captured
            } else if (arg.startsWith("--frames-dir=")) {
                // value attached; already captured
            } else if (arg.equals("--no-progress")) {
                // host-only flag; already captured
            } else {
                kept.add(arg);
            }
        }
        String[] parsed = kept.toArray(new String[0]);
        args = parsed;
        activityOverrideName = activityOverride;
        launchDataUri = dataUri;
        framesDirectory = framesDir == null ? null : Path.of(framesDir);
        if (args.length == 0) {
            usage();
            return;
        }
        if (cliLogLevel != null) {
            System.setProperty("tartine.log.level", cliLogLevel);
        }
        HostConfig.load();
        HostConfig.configureLogging(cliLogLevel);
        // Background guest failures must stay visible: a guest crash handler
        // that itself hits a framework gap otherwise hides the original
        // exception behind "thrown from the UncaughtExceptionHandler".
        chainUncaughtReporter();
        progressEnabled = !noProgress && HostConfig.installProgress();
        // Renderer backend: installed once at boot, before any framework
        // graphics call (text measurement included). The framework resolves
        // it through GfxBackend.get() and never imports Skija.
        GfxBackend.install(
                new SkijaBackend());
        // Seed the default virtual sdcard (no-op when TARTINE_SDCARD or
        // sdcard.mount already configured an explicit mount).
        Vfs.ensureDefaultCard();
        InstallationManager.configure(Vfs.root().resolve("installations"));
        try {
            switch (args[0]) {
                case "apk":
                    require(args, 2);
                    printApkSummary(new File(args[1]));
                    break;
                case "run":
                    require(args, 2);
                    txRun(new File(args[1]));
                    break;
                case "gui":
                    require(args, 2);
                    gui(new File(args[1]),
                            args.length > 2 ? Long.parseLong(args[2]) : 0);
                    break;
                // Backward-compatible aliases for the old translation task names.
                case "txrun":
                    require(args, 2);
                    txRun(new File(args[1]));
                    break;
                case "txgui":
                    require(args, 2);
                    gui(new File(args[1]),
                            args.length > 2 ? Long.parseLong(args[2]) : 0);
                    break;
                case "txdump":
                    require(args, 3);
                    txDump(new File(args[1]), args[2],
                            args.length > 3 ? args[3] : null);
                    break;
                case "dump":
                    dumpDex(new File(args[1]),
                            args.length > 2 ? args[2] : null);
                    break;
                case "refs":
                    require(args, 2);
                    printReferenceProblems(new File(args[1]));
                    break;
                case "strict":
                    require(args, 2);
                    strictCheck(new File(args[1]),
                            args.length > 2 ? args[2] : null);
                    break;
                default:
                    if (args[0].endsWith(".apk")) {
                        printApkSummary(new File(args[0]));
                    } else {
                        dumpDex(new File(args[0]),
                                args.length > 1 ? args[1] : null);
                    }
                    break;
            }
            // Guest libraries can leave non-daemon executors that ignore
            // interruption. txGuiRun has already torn down the activities and
            // stopped package workers, so do not let a straggler keep the
            // desktop CLI alive after its last window has closed.
            if (args[0].equals("gui") || args[0].equals("txgui")) {
                System.exit(0);
            }
        } catch (Throwable e) {
            // A guest Throwable may override getMessage/toString (or even
            // getCause); format and walk it defensively so the real failure
            // is never replaced by an UncaughtExceptionHandler error.
            log.severe("tartine: " + describeFailure(e));
            printFailureFrames(e);
            System.exit(1);
        }
    }

    /**
     * Installs the host's uncaught-exception reporter in front of whatever
     * default handler is current. The reporter logs the original throwable
     * (class, message, frames) and only then delegates, catching any failure
     * the delegated guest handler hits. Re-chaining after the guest
     * application has installed its own crash reporter keeps that reporter
     * while making its failures visible too.
     */
    private static void chainUncaughtReporter() {
        Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            log.severe("guest thread " + thread.getName() + " failed: "
                    + describeFailure(error));
            printFailureFrames(error);
            if (previous != null) {
                try {
                    previous.uncaughtException(thread, error);
                } catch (RuntimeException | Error failure) {
                    log.severe("guest uncaught handler failed: "
                            + describeFailure(failure));
                }
            }
        });
    }

    /** Class + message of a throwable, tolerating guest overrides. */
    private static String describeFailure(Throwable error) {
        String name = error.getClass().getName();
        String message;
        try {
            message = error.getMessage();
        } catch (RuntimeException ignored) {
            message = null;
        }
        if (message == null) {
            return name;
        }
        return name + " (" + message.replace('\n', ' ') + ")";
    }

    /** Stack frames of a throwable and its causes, tolerating overrides. */
    // The cause walk compares identity on purpose: a self-caused throwable
    // (Throwable.initCause refuses it, guest code may not) must end the walk.
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static void printFailureFrames(Throwable error) {
        Throwable current = error;
        int causes = 8;
        while (current != null && causes-- > 0) {
            log.severe("caused by " + describeFailure(current));
            try {
                StackTraceElement[] frames = current.getStackTrace();
                int depth = 24;
                for (StackTraceElement frame : frames) {
                    log.severe("    at " + frame);
                    if (--depth <= 0) {
                        break;
                    }
                }
            } catch (RuntimeException ignored) {
                // A guest override cannot provide frames; keep the class.
            }
            try {
                Throwable cause = current.getCause();
                current = cause == current ? null : cause;
            } catch (RuntimeException ignored) {
                current = null;
            }
        }
    }

    /** Pulls {@code --log-level/-l} from argv before command dispatch. */
    private static String parseLogLevelArg(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--log-level") || arg.equals("-l")) {
                if (i + 1 < args.length) {
                    return args[i + 1];
                }
            } else if (arg.startsWith("--log-level=")) {
                return arg.substring("--log-level=".length());
            }
        }
        return null;
    }

    /** Pulls {@code --activity/-a} from argv before command dispatch. */
    private static String parseActivityArg(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--activity") || arg.equals("-a")) {
                if (i + 1 < args.length) {
                    return args[i + 1];
                }
            } else if (arg.startsWith("--activity=")) {
                return arg.substring("--activity=".length());
            }
        }
        return null;
    }

    /**
     * Pulls {@code --data/-d <uri>} from argv before command dispatch. The
     * launch intent becomes an explicit ACTION_VIEW carrying the URI, the
     * desktop twin of a browser deep link for the chosen activity.
     */
    private static String parseDataArg(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--data") || arg.equals("-d")) {
                if (i + 1 < args.length) {
                    return args[i + 1];
                }
            } else if (arg.startsWith("--data=")) {
                return arg.substring("--data=".length());
            }
        }
        return null;
    }

    /** Pulls {@code --frames-dir <dir>} from argv before command dispatch. */
    private static String parseFramesDirArg(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--frames-dir")) {
                if (i + 1 < args.length) {
                    return args[i + 1];
                }
            } else if (arg.startsWith("--frames-dir=")) {
                return arg.substring("--frames-dir=".length());
            }
        }
        return null;
    }

    /** Whether {@code --no-progress} was requested. */
    private static boolean parseNoProgressArg(String[] args) {
        for (String arg : args) {
            if (arg.equals("--no-progress")) {
                return true;
            }
        }
        return false;
    }

    private static void usage() {
        printResult("Usage: tartine.Main (apk|run|gui|strict|dump|refs) <file>"
                + " [--activity <name>] [--data <uri>] [--no-progress]"
                + " [--frames-dir <dir>]");
    }

    /**
     * Command results go to stdout as plain text; diagnostics stay on the
     * JUL logger (stderr), so a piped result is never filtered by log.level.
     */
    private static void printResult(String text) {
        System.out.print(text);
        if (!text.endsWith("\n")) {
            System.out.println();
        }
    }

    private static void require(String[] args, int count) {
        if (args.length < count) {
            throw new IllegalArgumentException("missing file argument");
        }
    }

    private static void dumpDex(File file, String fqnPrefix) throws Exception {
        ApkReader reader = ApkReader.open(file.toPath());
        DexSet dexes = reader.dexSet();
        for (Dex dex : dexes.dexes()) {
            for (DexClass cls : dex.classes()) {
                if (fqnPrefix == null || cls.type.contains(fqnPrefix)) {
                    printResult(DexDump.dump(cls));
                }
            }
        }
    }

    private static void printApkSummary(File apk) throws Exception {
        try (ApkReader reader = ApkReader.open(apk.toPath())) {
            BinaryXml.Element manifest = reader.manifest();
            printResult("package: " + manifest.attr("package"));
            printResult("version: " + manifest.attr("versionCode")
                    + " / " + manifest.attr("versionName"));
            List<String> activities = new ArrayList<>();
            int permissions = 0;
            for (BinaryXml.Element child : manifest.children) {
                if (child.name.equals("uses-permission")) {
                    permissions++;
                } else if (child.name.equals("application")) {
                    for (BinaryXml.Element component : child.children) {
                        if (component.name.equals("activity")
                                || component.name.equals("activity-alias")) {
                            activities.add(component.attr("name"));
                        }
                    }
                }
            }
            printResult("activities (" + activities.size() + "): " + activities);
            printResult("permissions: " + permissions);
            DexSet dexes = reader.dexSet();
            printResult("dex files: " + reader.dexEntries().size()
                    + ", classes: " + dexes.classCount()
                    + ", methods: " + dexes.methodCount());
            Set<String> abis = new TreeSet<>(reader.nativeAbis());
            printResult("native abis: " + (abis.isEmpty() ? "none" : abis)
                    + " (host picks " + Abi.pickBest(abis) + ")");
            printResult("resources: " + reader.hasResources());
        }
    }

    /**
     * Reference census ({@code refs}): resolves every method/field/type
     * reference and every class hierarchy edge against guest dex first,
     * then host reflection, printing what resolves nowhere.
     */
    private static void printReferenceProblems(File apk) throws Exception {
        try (ApkReader reader = ApkReader.open(apk.toPath())) {
            TranslatedLoader loader = new TranslatedLoader(
                    Main.class.getClassLoader(), reader.dexSet());
            List<ReferenceResolver.Problem> problems = loader.referenceProblems();
            for (ReferenceResolver.Problem problem : problems) {
                printResult(String.valueOf(problem));
            }
            printResult("refs: " + problems.size() + " unresolved reference(s)");
        }
    }

    /**
     * Strict translation audit ({@code strict}): translates the whole APK
     * with gap degradation disabled, prints translator gaps individually and
     * sandbox denials as an aggregate, and fails the command when a
     * translator gap remains.
     */
    private static void strictCheck(File apk, String classFilter)
            throws Exception {
        try (ApkReader reader = ApkReader.open(apk.toPath())) {
            DexSet dexes = reader.dexSet();
            TranslatedLoader loader = new TranslatedLoader(
                    Main.class.getClassLoader(), dexes);
            StrictAudit.Result result = StrictAudit.run(
                    dexes, loader, classFilter);
            printResult("strict: " + result.audited() + " of "
                    + result.classes() + " class(es) audited, "
                    + result.translated() + " translated, "
                    + result.classDenials()
                    + " class-level sandbox denial(s)");
            printResult("strict: " + result.translatorGaps().size()
                    + " translator gap(s)"
                    + (result.translatorGaps().isEmpty() ? "" : ":"));
            for (TxTranslator.TxGap.Degradation gap
                    : result.translatorGaps()) {
                printResult("  " + gap.signature() + ": " + gap.reason());
            }
            int methodDenials = result.sandboxDenials().values().stream()
                    .mapToInt(Integer::intValue).sum();
            printResult("strict: " + methodDenials
                    + " method-level sandbox denial(s)");
            result.sandboxDenials().forEach((reason, count) ->
                    printResult("  " + count + "x " + reason));
            if (!result.clean()) {
                throw new IllegalStateException(
                        "strict: translator gaps found (see above)");
            }
        }
    }

    /**
     * Translates one dex class (temp probe mode) and prints the result
     * through ASM's TraceClassVisitor, naming methods to filter on.
     */
    private static void txDump(File apk, String dottedOrSlash,
            String methodFilter) throws Exception {
        try (ApkReader reader = ApkReader.open(apk.toPath())) {
            DexSet dexes = reader.dexSet();
            TranslatedLoader loader = new TranslatedLoader(
                    Main.class.getClassLoader(), dexes);
            String desc = dottedOrSlash.contains("/")
                    ? dottedOrSlash
                    : dottedOrSlash.replace('.', '/');
            byte[] bytes;
            if (methodFilter != null) {
                DexClass cls =
                        loader.dexLookup().apply("L" + desc + ";");
                bytes = TxTranslator.emitProbeSingle(cls,
                        loader.fieldSynths(), loader.guestInterfaces(),
                        loader.dexLookup(), loader.getParent(), methodFilter);
            } else {
                bytes = loader.translateClass(desc);
            }
            StringWriter dump = new StringWriter();
            try (PrintWriter writer = new PrintWriter(dump)) {
                TraceClassVisitor printer = new TraceClassVisitor(writer);
                new ClassReader(bytes).accept(printer, 0);
            }
            printResult(dump.toString());
        }
    }

    /** Launcher activity loaded through the translated loader, plus the
     *  still-open APK reader the loader's lazy per-class translation needs. */
    private record TxApp(ApkReader reader, TranslatedLoader loader,
            Activity activity) implements AutoCloseable {

        @Override
        public void close() throws IOException {
            LocalServices.reset();
            AppContext.reset();
            ContentProviders.reset();
            GuestResources.reset();
            if (loader != null) {
                loader.close();
            }
            reader.close();
        }
    }

    /**
     * Translated-run probe ({@code run}): launcher {@code <init>}, then the
     * framework-driven create phase (pre/post lifecycle callbacks and
     * {@code onCreate}) as real JVM bytecode. The framework module supplies
     * android.* skeletons (UOE bodies = the gap census); the dex classes come
     * from {@link tartine.tx.TranslatedLoader}.
     */
    private static void txRun(File apk) throws Exception {
        InstallProgress progress = new ConsoleInstallProgress(System.err,
                progressEnabled && System.console() != null);
        TxApp app = txLaunch(apk, progress);
        try {
            if (app.activity() == null) {
                return;
            }
            app.activity().performCreate(null);
            log.info("onCreate returned");
        } catch (RuntimeException | Error e) {
            log.info("onCreate threw: " + sanitize(e));
            printRootFrames(e);
        } finally {
            app.close();
        }
    }

    /**
     * Translated launch: installation check, loader bring-up, main Looper,
     * launcher {@code <init>}. The host driver runs the activity lifecycle
     * afterwards ({@code Activity.performCreate} and friends, AOSP
     * ActivityThread parity). Keeps the APK reader open (the loader translates
     * classes lazily when the installed cache lacks one); callers close the
     * returned {@code TxApp} when done. Failures print and come back with a
     * null activity, except APK signature failures, which propagate and
     * abort the launch.
     */
    private static TxApp txLaunch(File apk, InstallProgress progress)
            throws Exception {
        GuestResources.configure(apk.toPath());
        ApkReader reader = ApkReader.open(apk.toPath());
        BinaryXml.Element manifest = reader.manifest();
        String packageName = manifest.attr("package");
        int targetSdk = reader.targetSdk();
        configurePermissions(reader, packageName, targetSdk);
        if (AppResources.frameworkHost() == null) {
            AppResources.installFrameworkHost(FrameworkResourceHost.load());
        }
        installAppResources(reader);
        installPackageConfig(manifest, packageName, targetSdk);
        // Manifest <meta-data> feeds ApplicationInfo.metaData. AOSP has the
        // whole ApplicationInfo populated before any content provider starts
        // (GMS's com.google.android.gms.version probe and Sentry's
        // io.sentry.auto-init both read it from their provider), so install it
        // before configureProviders creates the providers.
        PackageConfig.installMetadata(AppMetadata.load(reader));
        configureActivities(manifest, packageName, targetSdk);
        configureProviders(reader, manifest, packageName);
        String activity = findLauncher(manifest);
        if (activityOverrideName != null) {
            activity = activityOverrideName;
        }
        if (activity == null) {
            log.info("no launcher activity in manifest");
            return new TxApp(reader, null, null);
        }
        activity = qualify(packageName, activity);
        log.info("launcher: " + activity);
        String apkHash = InstallationManager.sha256(apk.toPath());
        String translator = TranslatorVersion.version();
        InstallationManager.Installed installed =
                InstallationManager.find(packageName);
        TranslatedLoader loader = null;
        if (installed != null
                && installed.current(apkHash, translator)
                && Files.isRegularFile(installed.jar())) {
            try {
                loader = TranslatedLoader.fromInstalledJar(
                        Main.class.getClassLoader(), installed.jar(),
                        reader::dexSet);
                log.info("dex classes: "
                        + (installed.installedClasses()
                                + installed.skippedClasses())
                        + " (cached)");
                log.info("installation: current " + packageName
                        + " (" + shortHash(apkHash) + ", translator "
                        + translator + ")");
            } catch (IOException e) {
                log.log(Level.WARNING,
                        "installation: class index unavailable for "
                                + installed.jar() + "; using lazy DEX path",
                        e);
            }
        }
        if (loader == null) {
            DexSet dexes = reader.dexSet();
            log.info("dex classes: " + dexes.classCount());
            Path installedJar = ensureInstallation(apk, packageName,
                    apkHash, dexes, progress);
            loader = openLoader(dexes, installedJar);
        }
        Thread.currentThread().setContextClassLoader(loader);
        // Bundle.getClassLoader() and typed parcel reads hand the guest its
        // own sandboxed loader, never the host framework's.
        tartine.fw.GuestLoaders.configure(
                tartine.guest.GuestSandbox.classLoaderOf(loader));
        Class<?> task;
        try {
            task = loader.loadClass(activity);
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            log.info("load " + activity + ": " + sanitize(e));
            printRootFrames(e);
            return new TxApp(reader, loader, null);
        }
        log.info("loaded: " + task.getName());
        // Device parity with ActivityThread.main(): the guest's main
        // thread carries the main Looper before any Activity code runs.
        Looper.prepareMainLooper();
        // AOSP ActivityThread.handleBindApplication: the manifest
        // Application attaches its base context and runs onCreate before
        // any activity exists (app singletons are seeded there).
        txCreateApplication(loader, manifest);
        Activity receiver;
        try {
            receiver = (Activity) task.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError
                | ClassCastException e) {
            log.info("<init>: " + sanitize(e));
            printRootFrames(e);
            return new TxApp(reader, loader, null);
        }
        applyManifestTheme(receiver, activity);
        return new TxApp(reader, loader, receiver);
    }

    /**
     * Creates the manifest {@code <application android:name>} class (plain
     * {@code android.app.Application} when undeclared), attaches a base
     * context and runs {@code onCreate}, mirroring
     * {@code ActivityThread.handleBindApplication}. Failures are reported
     * and the launch continues, so a partially working application object
     * does not hide the activity's own gaps.
     */
    private static void txCreateApplication(TranslatedLoader loader,
            BinaryXml.Element manifest) {
        String packageName = manifest.attr("package");
        String name = "android.app.Application";
        BinaryXml.Element application = manifest.child("application");
        if (application != null) {
            String declared = application.attr("name");
            if (declared != null && !declared.isEmpty()) {
                name = declared;
            }
        }
        name = qualify(packageName, name);
        try {
            Application app = (Application) loader.loadClass(name)
                    .getDeclaredConstructor().newInstance();
            // ContextWrapper.attachBaseContext is protected; the host plays
            // the ActivityThread role, so it opens the framework method.
            Method attach = ContextWrapper.class.getDeclaredMethod(
                    "attachBaseContext", Context.class);
            attach.setAccessible(true);
            attach.invoke(app, new Context());
            // AOSP installs content providers between attachBaseContext and
            // Application.onCreate (ActivityThread.handleBindApplication).
            AppContext.install(app);
            installProviders(loader, app);
            app.onCreate();
            log.info("application: " + name + " created");
        } catch (Exception | Error e) {
            log.info("application " + name + ": " + sanitize(e));
            printRootFrames(e);
        }
        // The app's own crash reporter is installed by now; chain the host
        // reporter in front of it so background failures stay readable.
        chainUncaughtReporter();
    }

    /**
     * AOSP ActivityThread.installContentProviders: instantiate each declared
     * main-process provider, attach the application context and its manifest
     * record, then run {@code onCreate}. A provider that fails is logged and
     * skipped so one vendor SDK cannot hide the rest of the app (the same
     * containment the application onCreate gets); real Android would kill the
     * process instead.
     */
    private static void installProviders(TranslatedLoader loader,
            Application app) {
        for (ContentProviders.Entry entry : ContentProviders.entries()) {
            try {
                ContentProvider provider = (ContentProvider) loader
                        .loadClass(entry.name).getDeclaredConstructor()
                        .newInstance();
                ProviderInfo info = ContentProviders.info(entry);
                provider.attachInfo(app, info);
                provider.onCreate();
                log.info("provider: " + entry.name + " created");
            } catch (Exception | LinkageError e) {
                log.info("provider " + entry.name + ": " + sanitize(e));
                printRootFrames(e);
            }
        }
    }

    /**
     * Ensures the whole-app translation cache is current and returns its JAR,
     * or {@code null} when no cache can be used. The key is the APK's
     * SHA-256 plus the translator semver; a changed key, an unseen package or
     * a missing JAR triggers a fresh install. Every install verifies the APK
     * signature and records the signer digest; an invalid signature or a
     * signer change is a {@link ApkSignature.VerificationException} and
     * refuses the launch. Other install failures are a warning, not a launch
     * failure: the caller falls back to the historical lazy per-class
     * translation.
     */
    private static Path ensureInstallation(File apk, String packageName,
            String hash, DexSet dexes, InstallProgress progress)
            throws ApkSignature.VerificationException {
        try {
            String translator = TranslatorVersion.version();
            InstallationManager.Installed installed =
                    InstallationManager.find(packageName);
            if (installed != null
                    && installed.current(hash, translator)
                    && Files.isRegularFile(installed.jar())) {
                log.info("installation: current " + packageName
                        + " (" + shortHash(hash) + ", translator "
                        + translator + ")");
                return installed.jar();
            }
            ApkSignature.Verified signature;
            try {
                signature = ApkSignature.verify(apk.toPath());
            } catch (IOException | RuntimeException e) {
                // Verification is fail-closed: never run an APK whose
                // signature could not be checked through the lazy path.
                throw new ApkSignature.VerificationException(
                        "cannot verify APK signature: " + e.getMessage(), e);
            }
            log.info("installation: signature " + signature.schemes()
                    + " signer " + shortHash(signature.signerSha256()));
            if (installed != null && installed.signerSha256() != null
                    && !installed.signerMatches(signature.signerSha256())) {
                throw new ApkSignature.VerificationException(
                        "APK signer mismatch for " + packageName
                        + ": installed "
                        + shortHash(installed.signerSha256())
                        + ", APK " + shortHash(signature.signerSha256()));
            }
            log.info("installation: " + (installed == null
                    ? "first install " : "reinstall ") + packageName
                    + " (" + shortHash(hash) + ", translator "
                    + translator + ")");
            Path jar = InstallationManager.jar(packageName);
            Installer.Result result = Installer.install(packageName, dexes,
                    jar, Main.class.getClassLoader(),
                    HostConfig.installThreads(), progress);
            InstallationManager.save(packageName, hash, translator,
                    signature.signerSha256(), result.written(),
                    result.skipped());
            log.info("installation: wrote " + result.written() + " of "
                    + result.classes() + " classes (" + result.skipped()
                    + " skipped) to " + result.jar());
            return result.jar();
        } catch (IOException | RuntimeException e) {
            log.log(Level.WARNING,
                    "installation failed; using lazy translation", e);
            return null;
        }
    }

    /** Opens the guest loader, falling back to lazy translation on a bad JAR. */
    private static TranslatedLoader openLoader(DexSet dexes,
            Path installedJar) {
        ClassLoader parent = Main.class.getClassLoader();
        if (installedJar != null) {
            try {
                return new TranslatedLoader(parent, dexes, installedJar);
            } catch (IOException e) {
                log.log(Level.WARNING, "installation: cannot open "
                        + installedJar + "; using lazy translation", e);
            }
        }
        return new TranslatedLoader(parent, dexes);
    }

    /** First twelve hex characters, enough to compare installs by eye. */
    private static String shortHash(String hash) {
        return hash.length() <= 12 ? hash : hash.substring(0, 12);
    }

    /**
     * Parses the APK's {@code resources.arsc} and installs it as the
     * framework's app-resource host, so {@code Resources}, themes and the
     * layout inflater resolve the installed app's values. Absent or
     * unreadable tables clear the seam (framework-only behaviour).
     */
    private static void installAppResources(ApkReader reader) {
        try {
            if (!reader.hasResources()) {
                AppResources.install(null);
                return;
            }
            ResourceTable table =
                    ResourceTable.parse(reader.readEntry("resources.arsc"));
            ResourceTable.DeviceConfig device = new ResourceTable.DeviceConfig(
                    DisplayConfig.densityDpi(), reader.targetSdk(),
                    tartine.fw.ThemeMode.isDark());
            AppResources.install(new ResourceHostAdapter(table, reader, device));
            log.info("resources: " + table.packageName()
                    + " (density " + device.densityDpi() + ")");
        } catch (IOException e) {
            log.info("resources.arsc: " + sanitize(e));
            AppResources.install(null);
        }
    }

    /**
     * Publishes the manifest's {@code <activity>}/{@code <activity-alias>}
     * declarations, their intent filters and their themes to the framework's
     * {@link ActivityTaskManager}, which resolves every later {@code
     * startActivity} against the same table. Runs before the launcher is
     * instantiated so its theme comes from that table too.
     */
    private static void configureActivities(BinaryXml.Element manifest,
            String packageName, int targetSdk) {
        BinaryXml.Element application = manifest.child("application");
        List<ActivityTaskManager.ActivityEntry> entries = new ArrayList<>();
        int applicationTheme = 0;
        CharSequence applicationLabel = null;
        int applicationIcon = 0;
        if (application != null) {
            applicationTheme = themeFrom(application);
            applicationLabel = resolveLabel(application.typed("label"));
            applicationIcon = resourceId(application.typed("icon"));
            Map<String, BinaryXml.Element> declarations = new HashMap<>();
            for (BinaryXml.Element child : application.children) {
                if ("activity".equals(child.name)
                        || "activity-alias".equals(child.name)) {
                    String declared = qualify(packageName, child.attr("name"));
                    if (declared != null) {
                        declarations.put(declared, child);
                    }
                }
            }
            for (BinaryXml.Element child : application.children) {
                if (!"activity".equals(child.name)
                        && !"activity-alias".equals(child.name)) {
                    continue;
                }
                String name = qualify(packageName, child.attr("name"));
                if (name == null) {
                    continue;
                }
                String target = "activity-alias".equals(child.name)
                        ? qualify(packageName, child.attr("targetActivity"))
                        : name;
                // An alias without a label/icon inherits its target declaration,
                // which in turn falls back to the application values.
                BinaryXml.Element source = child;
                if ("activity-alias".equals(child.name)
                        && child.typed("label") == null
                        && child.typed("icon") == null
                        && target != null && declarations.containsKey(target)) {
                    source = declarations.get(target);
                }
                CharSequence label = resolveLabel(source.typed("label"));
                int icon = resourceId(source.typed("icon"));
                BinaryXml.Element orientationSource = child;
                if ("activity-alias".equals(child.name)
                        && child.typed("screenOrientation") == null
                        && target != null && declarations.containsKey(target)) {
                    orientationSource = declarations.get(target);
                }
                entries.add(new ActivityTaskManager.ActivityEntry(name, target,
                        themeFrom(child),
                        screenOrientation(orientationSource),
                        intentFilters(child),
                        label != null ? label : applicationLabel,
                        icon != 0 ? icon : applicationIcon));
            }
        }
        ActivityTaskManager.configure(packageName, entries, applicationTheme,
                targetSdk);
        log.info("activities: " + entries.size() + " declared");
    }

    /**
     * The manifest {@code android:screenOrientation} enum, or
     * {@link ActivityInfo#SCREEN_ORIENTATION_UNSPECIFIED} when undeclared.
     */
    private static int screenOrientation(BinaryXml.Element element) {
        BinaryXml.Attribute orientation = element.typed("screenOrientation");
        return orientation == null
                ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                : orientation.data;
    }

    /** Resolves a manifest label reference/literal against app resources. */
    private static CharSequence resolveLabel(BinaryXml.Attribute attr) {
        if (attr == null) {
            return null;
        }
        if (attr.dataType == BinaryXml.TYPE_REFERENCE
                && AppResources.host() != null) {
            ResValue value = AppResources.host().value(attr.data);
            if (value != null && value.type == BinaryXml.TYPE_STRING) {
                return value.string;
            }
        }
        return attr.value;
    }

    /** Extracts a drawable resource id from a manifest reference. */
    private static int resourceId(BinaryXml.Attribute attr) {
        return attr != null && attr.dataType == BinaryXml.TYPE_REFERENCE
                ? attr.data : 0;
    }

    /**
     * Publishes the manifest's main-process {@code <provider>} declarations to
     * the framework's {@link ContentProviders} table. AOSP ActivityThread
     * instantiates these providers after {@code Application.attachBaseContext}
     * and before {@code Application.onCreate}, which is how AndroidX Startup
     * (Koin, EmojiCompat, ProcessLifecycle, WorkManager's startup path...)
     * receives its initialization hook. Declarations pinned to a private
     * {@code android:process} belong to another process and are skipped.
     */
    private static void configureProviders(ApkReader reader,
            BinaryXml.Element manifest, String packageName) throws IOException {
        BinaryXml.Element application = manifest.child("application");
        List<ContentProviders.Entry> entries = new ArrayList<>();
        if (application != null) {
            for (BinaryXml.Element child : application.children) {
                if (!"provider".equals(child.name)) {
                    continue;
                }
                String name = qualify(packageName, child.attr("name"));
                if (name == null) {
                    continue;
                }
                String process = child.attr("process");
                if (process != null && !process.isEmpty()
                        && !process.equals(packageName)) {
                    continue;
                }
                if (!manifestBoolean(child, "enabled", true)) {
                    continue;
                }
                entries.add(new ContentProviders.Entry(name,
                        child.attr("authorities"),
                        manifestBoolean(child, "exported", false),
                        manifestInt(child, "initOrder", 0),
                        AppMetadata.load(reader, child),
                        manifestBoolean(child, "grantUriPermissions", false),
                        child.attr("readPermission"),
                        child.attr("writePermission")));
            }
        }
        ContentProviders.install(entries);
        log.info("providers: " + entries.size() + " declared");
    }

    /** A manifest boolean; resource references keep their default. */
    private static boolean manifestBoolean(BinaryXml.Element element,
            String name, boolean fallback) {
        BinaryXml.Attribute attribute = element.typed(name);
        if (attribute == null) {
            return fallback;
        }
        if (attribute.dataType == BinaryXml.TYPE_INT_BOOLEAN) {
            return attribute.data != 0;
        }
        if (attribute.dataType == BinaryXml.TYPE_STRING) {
            return Boolean.parseBoolean(attribute.value);
        }
        return fallback;
    }

    /** A manifest integer attribute; malformed or referenced values fall back. */
    private static int manifestInt(BinaryXml.Element element, String name,
            int fallback) {
        BinaryXml.Attribute attribute = element.typed(name);
        if (attribute == null) {
            return fallback;
        }
        if (attribute.dataType == BinaryXml.TYPE_INT_DEC
                || attribute.dataType == BinaryXml.TYPE_INT_HEX) {
            return attribute.data;
        }
        try {
            return Integer.parseInt(attribute.value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** One declaration's {@code <intent-filter>} children, in document order. */
    private static List<ActivityTaskManager.Filter> intentFilters(
            BinaryXml.Element activity) {
        List<ActivityTaskManager.Filter> filters = new ArrayList<>();
        for (BinaryXml.Element filter : activity.children) {
            if (!"intent-filter".equals(filter.name)) {
                continue;
            }
            List<String> actions = new ArrayList<>();
            List<String> categories = new ArrayList<>();
            List<String> schemes = new ArrayList<>();
            for (BinaryXml.Element part : filter.children) {
                switch (part.name) {
                    case "action" -> addIfNamed(actions, part.attr("name"));
                    case "category" -> addIfNamed(categories, part.attr("name"));
                    case "data" -> {
                        String scheme = part.attr("scheme");
                        if (scheme != null) {
                            schemes.add(scheme);
                        }
                    }
                    default -> { }
                }
            }
            filters.add(new ActivityTaskManager.Filter(actions, categories,
                    schemes));
        }
        return filters;
    }

    /** Adds a manifest name when present; malformed entries are skipped. */
    private static void addIfNamed(List<String> names, String name) {
        if (name != null && !name.isEmpty()) {
            names.add(name);
        }
    }

    /**
     * Applies the manifest's theme reference (activity first, then
     * application) to the receiver before {@code onCreate}, matching how
     * ActivityThread seeds an activity's base theme from the manifest.
     */
    private static void applyManifestTheme(Activity receiver,
            String activityName) {
        int theme = ActivityTaskManager.themeFor(activityName);
        if (theme != 0) {
            receiver.setTheme(theme);
            log.info("theme: 0x" + Integer.toHexString(theme));
        }
        CharSequence label = ActivityTaskManager.labelFor(activityName);
        if (label != null) {
            receiver.setTitle(label);
        }
        int icon = ActivityTaskManager.iconFor(activityName);
        if (icon != 0) {
            receiver.setIcon(icon);
        }
    }

    private static int themeFrom(BinaryXml.Element element) {
        BinaryXml.Attribute theme = element.typed("theme");
        return theme == null ? 0 : theme.data;
    }

    /**
     * Host half of the permission/consent layer: publish the manifest's
     * requested permissions and target SDK, and point the grant store at
     * {@code <Tartine root>/permissions/<package>.properties}. Consent is a
     * fidelity feature, not an enforcement boundary (ADR-0012).
     */
    private static void configurePermissions(ApkReader reader,
            String packageName, int targetSdk) throws IOException {
        Path store = Vfs.root().resolve("permissions")
                .resolve(sanitizePackage(packageName) + ".properties");
        PermissionManager.configure(packageName,
                reader.declaredPermissions(), targetSdk, store);
    }

    /**
     * Publishes the manifest application metadata the framework's
     * {@code Context.getApplicationInfo} answers. Layout code reads
     * {@code targetSdkVersion} (AppCompat's action-bar defaults) and the
     * supports-RTL flag (ConstraintLayout's layout direction) during measure;
     * the remaining booleans map one-to-one onto ApplicationInfo flags.
     */
    private static void installPackageConfig(BinaryXml.Element manifest,
            String packageName, int targetSdk) {
        BinaryXml.Element application = manifest.child("application");
        int flags = 0;
        if (application != null) {
            flags |= manifestFlag(application, "supportsRtl",
                    ApplicationInfo.FLAG_SUPPORTS_RTL);
            flags |= manifestFlag(application, "debuggable",
                    ApplicationInfo.FLAG_DEBUGGABLE);
            flags |= manifestFlag(application, "hardwareAccelerated",
                    ApplicationInfo.FLAG_HARDWARE_ACCELERATED);
            // AOSP PackageManager default: hardware acceleration is on for
            // applications targeting ICS or later unless the manifest opts
            // out explicitly. The window background selector depends on it.
            if (application.typed("hardwareAccelerated") == null
                    && targetSdk >= 14) {
                flags |= ApplicationInfo.FLAG_HARDWARE_ACCELERATED;
            }
            flags |= manifestFlag(application, "largeHeap",
                    ApplicationInfo.FLAG_LARGE_HEAP);
            flags |= manifestFlag(application, "allowBackup",
                    ApplicationInfo.FLAG_ALLOW_BACKUP);
        }
        Set<String> services = new TreeSet<>();
        if (application != null) {
            for (BinaryXml.Element component : application.children) {
                if (component.name.equals("service")) {
                    String name = qualify(packageName, component.attr("name"));
                    if (name != null) {
                        services.add(name);
                    }
                }
            }
        }
        PackageConfig.install(packageName, targetSdk, flags);
        PackageConfig.installServices(services);
        PackageConfig.installVersion(manifestVersionCode(manifest),
                manifest.attr("versionName"));
        PackageConfig.installPaths("/data/app/" + packageName + "/base.apk",
                "/data/data/" + packageName);
        // The guest /data/data/<pkg> mount (Vfs), published to the
        // framework so SharedPreferences persists shared_prefs/*.xml there.
        AppFiles.configure(Vfs.root().resolve("data")
                .resolve(sanitizePackage(packageName)));
        AppFiles.configureSharedStorage(guestPath ->
                PermissionManager.storageAllowed(guestPath, false)
                        ? Vfs.policy().secureTarget(guestPath, false) : null);
    }

    /** The manifest android:versionCode as a long (0 when undeclared). */
    private static long manifestVersionCode(BinaryXml.Element manifest) {
        BinaryXml.Attribute version = manifest.typed("versionCode");
        return version == null ? 0 : version.data;
    }

    /** One manifest boolean attribute as an ApplicationInfo flag bit. */
    private static int manifestFlag(BinaryXml.Element element, String attr,
            int bit) {
        return "true".equals(element.attr(attr)) ? bit : 0;
    }

    /** Filesystem-safe file stem for a package name; never empty. */
    private static String sanitizePackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return "app";
        }
        StringBuilder safe = new StringBuilder(packageName.length());
        for (int i = 0; i < packageName.length(); i++) {
            char c = packageName.charAt(i);
            boolean keep = c >= 'a' && c <= 'z'
                    || c >= 'A' && c <= 'Z'
                    || c >= '0' && c <= '9'
                    || c == '.' || c == '_' || c == '-';
            safe.append(keep ? c : '_');
        }
        return safe.toString();
    }

    /**
     * Desktop consent dialog for GUI runs, carrying the app's window icons
     * onto the prompt so it shows the app icon and flashes for attention.
     * Headless runs leave the prompt unset, so {@link PermissionManager}
     * answers denied without recording a decision and a later GUI run can
     * still ask.
     */
    private static PermissionPrompt desktopPrompt(List<Image> images) {
        return (packageName, permission, label) -> {
            if (GraphicsEnvironment.isHeadless()) {
                return PermissionPrompt.Decision.UNAVAILABLE;
            }
            AtomicReference<PermissionPrompt.Decision> answer =
                    new AtomicReference<>(PermissionPrompt.Decision.UNAVAILABLE);
            try {
                SwingUtilities.invokeAndWait(() -> answer.set(
                        ConsentDialog.ask(packageName, label, images)));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return PermissionPrompt.Decision.UNAVAILABLE;
            } catch (InvocationTargetException e) {
                log.log(Level.WARNING, "permission dialog failed", e);
                return PermissionPrompt.Decision.UNAVAILABLE;
            }
            return answer.get();
        };
    }

    /** Root-cause stack frames for a launch failure (debug only). */
    // The != is a self-cause identity guard, not value equality.
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static void printRootFrames(Throwable source) {
        Throwable root = source;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        int frameDepth = 16;
        for (StackTraceElement frame : root.getStackTrace()) {
            log.info("    at " + frame);
            if (--frameDepth <= 0) {
                break;
            }
        }
    }

    /**
     * Desktop entry point for {@code gui}/{@code txgui}: start the host
     * display seam (GLFW on the host UI thread), then run the translated
     * guest pipeline on the guest main-looper thread. The window title and
     * icons are resolved before the guest loads so the display thread is
     * ready first.
     */
    private static void gui(File apk, long timeoutSecs) throws Exception {
        List<WindowIcon> icons = loadWindowIcons(apk);
        List<Image> images = ConsentDialog.toAwtImages(icons);
        PermissionManager.setPrompt(desktopPrompt(images));
        try {
            HostDisplays.run(launcherTitle(apk), timeoutSecs, icons,
                    display -> txGuiRun(apk, display, images));
        } finally {
            PermissionManager.setPrompt(null);
        }
    }

    /**
     * Translated GUI probe ({@code gui}): run the launcher through {@code
     * TranslatedLoader}, drive the ordinary framework lifecycle to RESUMED,
     * then attach the decor to a {@link ViewRootImpl} and render its
     * traversals into the host surface. Gaps print; a failed draw is logged
     * and stops the render loop instead of retrying a wedged traversal (the
     * partial raster is not presented).
     */
    private static void txGuiRun(File apk, HostDisplay display,
            List<Image> images) throws Exception {
        // The window exists before guest code runs: its framebuffer is the
        // guest pixel viewport, and its content scale is the guest density,
        // so Resources (created lazily by the launched activity) sees the
        // real display instead of the fixed 480x960 mdpi default.
        HostDisplay.WindowMetrics metrics = display.awaitMetrics();
        // The desktop clipboard is the host one; headless runs keep the
        // framework's in-memory clip because nothing configures this seam.
        Clipboard.configure(new Clipboard.Host() {
            @Override
            public String getText() {
                return display.clipboardText();
            }

            @Override
            public void setText(String text) {
                display.setClipboardText(text);
            }
        });
        DisplayConfig.set(metrics.width(), metrics.height(),
                metrics.contentScale());
        DisplayConfig.setRefreshHz((float) (1_000_000_000.0
                / HostConfig.framePeriodNanos()));
        log.info("gui: viewport " + metrics.width() + "x"
                + metrics.height() + " px @ " + metrics.contentScale()
                + "x scale (" + DisplayConfig.screenWidthDp() + "x"
                + DisplayConfig.screenHeightDp() + " dp, "
                + DisplayConfig.densityDpi() + " dpi)");
        InstallProgress progress = progressEnabled
                ? new InstallProgressDialog(images) : InstallProgress.NONE;
        TxApp app = txLaunch(apk, progress);
        GuestSurface target = new GuestSurface(metrics.width(),
                metrics.height());
        Activity activity = app.activity();
        ViewRootImpl root = null;
        GuestActivities activities = null;
        try {
            if (activity == null) {
                log.info("gui: launch failed; no window");
                return;
            }
            Looper looper = Looper.myLooper();
            if (looper == null) {
                log.info("gui: no guest looper; no event pump");
                return;
            }
            // One window, one ViewRootImpl, one raster target for the whole
            // task: GuestActivities swaps the decor on this root for every
            // same-app startActivity, so the GL surface and the input routing
            // survive activity switches.
            root = new ViewRootImpl(activity);
            AtomicBoolean windowClosed = new AtomicBoolean();
            activities = new GuestActivities(app.loader(), root, () -> {
                windowClosed.set(true);
                looper.quit();
            }, display::requestOrientation);
            ActivityTaskManager.setHost(activities);
            // ActivityThread.handleLaunchActivity parity: create, start,
            // resume, then add the decor to the window manager. The
            // framework drives both Application-level and activity-local
            // lifecycle callbacks, which is how androidx.lifecycle reaches
            // ON_RESUME before the first composition.
            try {
                activities.launchInitial(activity, launcherIntent(activity));
            } catch (RuntimeException | Error e) {
                log.info("gui: lifecycle failed: " + sanitize(e));
                printRootFrames(e);
                return;
            }
            log.info("gui: lifecycle resumed");
            // The display publishes events on its own thread; this listener
            // only posts them to the guest queue, which the render loop
            // drains on the guest main-looper thread.
            HostInput input = new HostInput(root);
            ViewRootImpl attached = root;
            GuestActivities session = activities;
            display.setEventListener(event -> postHostEvent(looper,
                    windowClosed, session, target, attached, input, event));
            renderLoop(looper, display, root, target, windowClosed);
            log.info("gui: render loop stopped");
        } finally {
            ActivityTaskManager.setHost(null);
            if (activities != null) {
                activities.closeAll();
            } else if (root != null) {
                root.die(false);
            }
            // The render loop closes the target; close again for early
            // returns and setup failures (GuestSurface.close is idempotent).
            target.close();
            int workers = GuestThreads.shutdown(app.loader());
            if (workers > 0) {
                log.warning("gui: " + workers + " package worker(s) ignored "
                        + "shutdown; the CLI will still exit");
            }
            app.close();
        }
    }

    /** The launcher intent the activity sees through {@code getIntent()}. */
    private static Intent launcherIntent(Activity activity) {
        Intent intent;
        if (launchDataUri == null) {
            intent = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER);
        } else {
            // Browser deep link parity: ACTION_VIEW with the data URI, still
            // explicit to the chosen activity so no filter scan is needed.
            intent = new Intent(Intent.ACTION_VIEW)
                    .setData(Uri.parse(launchDataUri));
        }
        return intent.setClassName(ActivityTaskManager.packageName(),
                activity.getClass().getName());
    }

    /**
     * Guest-thread resize transaction: replace the raster target, refresh the
     * activity's live resources, notify the activity and decor when the
     * configuration actually changed, and always schedule a new traversal.
     * Package-private for headless resize regressions.
     */
    static boolean resizeGuest(Activity activity, GuestSurface target,
            ViewRootImpl root, int width, int height) {
        Configuration previous = new Configuration(
                activity.getResources().getConfiguration());
        DisplayConfig.setSize(width, height);
        boolean changed = target.resize(width, height);
        Configuration current = activity.getResources().getConfiguration();
        if (!previous.equals(current)) {
            activity.onConfigurationChanged(current);
            View decor = root.getView();
            if (decor != null) {
                decor.dispatchConfigurationChanged(current);
            }
        }
        root.requestLayout();
        return changed;
    }

    /**
     * Posts one host event to the guest main-looper queue. Runs on the
     * display thread, so it must only enqueue. The queued action runs on the
     * guest thread: resize replaces the raster target and requests a new
     * traversal, close quits the guest loop, and the rest goes through the
     * {@link ViewRootImpl} input entry points.
     */
    private static void postHostEvent(Looper looper, AtomicBoolean windowClosed,
            GuestActivities activities, GuestSurface target, ViewRootImpl root,
            HostInput input, HostDisplay.Event event) {
        looper.getQueue().post(() -> {
            if (event instanceof HostDisplay.Closed) {
                log.info("gui: window close event");
                windowClosed.set(true);
                looper.quit();
                return;
            }
            if (event instanceof HostDisplay.Resized resized) {
                // Resize follows the activity currently on screen, so a
                // rotation after an activity switch still reaches the right
                // resources and decor.
                Activity activity = activities.current();
                if (activity == null) {
                    return;
                }
                boolean changed = resizeGuest(activity, target, root,
                        resized.width(), resized.height());
                log.info("gui: window resized to "
                        + resized.width() + "x" + resized.height()
                        + (changed ? "" : " (unchanged)"));
                return;
            }
            // Cursor moves/focus edges are very chatty; keep them (and
            // keyboard/mouse details) at debug so default INFO stays calm.
            log.fine("gui: host event " + event);
            input.handle(event);
        });
    }

    /**
     * The desktop VSync pass at the configured refresh rate
     * ({@code display.refresh_hz}, 60 Hz by default), driven by
     * {@link RenderLoop}: the loop owns draw-when-due pacing, stop rules and
     * readback reuse; this method only supplies the guest-side source (queue
     * drain, Choreographer pump, traversal check, measure/layout/draw).
     */
    private static void renderLoop(Looper looper, HostDisplay display,
            ViewRootImpl root, GuestSurface target,
            AtomicBoolean windowClosed) {
        RenderLoop.FrameSource frames = new RenderLoop.FrameSource() {
            @Override
            public void drain() {
                drainGuestQueue(looper);
            }

            @Override
            public int pumpCallbacks(long frameTimeNanos) {
                return Choreographer.pumpFrameCallbacks(frameTimeNanos);
            }

            @Override
            public boolean needsRedraw() {
                return root.tartineNeedsTraversal();
            }

            @Override
            public void draw() {
                Canvas canvas = target.canvas();
                canvas.drawColor(0xFF000000);
                root.performTraversals(canvas, target.width(),
                        target.height());
            }

            @Override
            public boolean isClosed() {
                return windowClosed.get();
            }
        };
        // Optional frame capture: the sink observes the same readback the
        // window presents, so the dump matches the screen exactly.
        RenderLoop.FrameSink sink = framesDirectory == null
                ? null : FrameDump.open(framesDirectory);
        looper.setDriverPumped(true);
        try {
            new RenderLoop(display, target, frames,
                    HostConfig.framePeriodNanos(), HostConfig.debugFrames(),
                    System.err, sink).run();
        } finally {
            looper.setDriverPumped(false);
        }
    }

    /** Runs queued guest actions (input, close) between frames. */
    private static void drainGuestQueue(Looper looper) {
        Runnable action;
        while ((action = looper.getQueue().poll()) != null) {
            action.run();
        }
    }

    /**
     * Translates a reflective/launch failure to one printable line: the
     * exception chain with host frames trimmed away.
     */
    // The == is a self-cause identity guard, not value equality.
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static String sanitize(Throwable error) {
        StringBuilder text = new StringBuilder();
        for (Throwable t = error; t != null && text.length() < 2000;
                t = t.getCause()) {
            if (text.length() > 0) {
                text.append(" <- ");
            }
            text.append(t.getClass().getSimpleName());
            String message = t.getMessage();
            if (message != null) {
                text.append(" (").append(message.replace("\n", " ")).append(')');
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return text.toString();
    }

    /**
     * Resolves the app's launcher icon for the desktop window (a second
     * read of the APK). A missing or unconvertible app icon falls back to
     * Tartine's bundled icon; if that is unavailable too, an empty list
     * keeps the OS default.
     */
    private static List<WindowIcon> loadWindowIcons(File apkFile) {
        List<WindowIcon> icons = List.of();
        try (ApkReader reader = ApkReader.open(apkFile.toPath())) {
            icons = AppIcon.load(reader, line -> log.fine(line));
        } catch (IOException error) {
            log.info("icon: cannot reopen apk ("
                    + error.getMessage() + ")");
        }
        if (!icons.isEmpty()) {
            return icons;
        }
        try {
            List<WindowIcon> fallback = FallbackWindowIcon.load();
            log.fine("icon: using Tartine fallback");
            return fallback;
        } catch (IOException error) {
            log.info("icon: Tartine fallback unavailable ("
                    + error.getMessage() + ")");
            return List.of();
        }
    }

    /**
     * Window title before the guest class is loaded: the manifest's
     * application label (resource references resolved), falling back to the
     * package name and then the APK filename.
     */
    private static String launcherTitle(File apk) {
        try (ApkReader reader = ApkReader.open(apk.toPath())) {
            String label = AppName.load(reader);
            if (label != null) {
                return label;
            }
            String packageName = reader.manifest().attr("package");
            return packageName == null || packageName.isBlank()
                    ? apk.getName() : packageName;
        } catch (IOException error) {
            log.info("gui: launcher title unavailable ("
                    + error.getMessage() + ")");
            return apk.getName();
        }
    }

    private static String findLauncher(BinaryXml.Element manifest) {
        BinaryXml.Element app = manifest.child("application");
        if (app == null) {
            return null;
        }
        for (BinaryXml.Element child : app.children) {
            if (!child.name.equals("activity") && !child.name.equals("activity-alias")) {
                continue;
            }
            for (BinaryXml.Element filter : child.children) {
                if (!filter.name.equals("intent-filter")) {
                    continue;
                }
                boolean main = false;
                boolean launcher = false;
                for (BinaryXml.Element part : filter.children) {
                    if (part.name.equals("action")
                            && "android.intent.action.MAIN".equals(part.attr("name"))) {
                        main = true;
                    }
                    if (part.name.equals("category")
                            && "android.intent.category.LAUNCHER".equals(part.attr("name"))) {
                        launcher = true;
                    }
                }
                if (main && launcher) {
                    return child.attr("name");
                }
            }
        }
        return null;
    }

    private static String qualify(String packageName, String name) {
        if (name == null) {
            return null;
        }
        if (name.startsWith(".")) {
            return packageName + name;
        }
        if (!name.contains(".")) {
            return packageName + "." + name;
        }
        return name;
    }
}
