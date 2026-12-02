package tartine.config;

import android.graphics.Paint;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Supplier;
import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import tartine.fw.SystemColors;
import tartine.fw.SystemResourceNames;
import tartine.fw.ThemeMode;
import tartine.runtime.Vfs;

/**
 * Loads the optional host configuration file {@code config.properties}
 * from the per-user Tartine root (the same folder the virtual filesystem
 * uses; README Configuration documents every key). Host-only state: the
 * file is never guest-mapped, and the mount-table rules (AGENTS VFS
 * tiers) keep it that way when sdcard tiers land.
 *
 * <p>Keys — unknown keys and bad values are reported on stderr and
 * skipped (fail-open per key, never silently):
 * <ul>
 *   <li>{@code color.<key>} = 32-bit ARGB — Android notation
 *       ({@code #RRGGBB}, answered opaque, or {@code #AARRGGBB}), or
 *       literal {@code 0xAARRGGBB}, or decimal — overrides
 *       one android-system color resource for this run, keyed by the
 *       canonical {@code android.R$color} constant name (e.g.
 *       {@code color.system_accent1_10}) or a decimal/0x numeric id.</li>
 *   <li>{@code display.refresh_hz} = the render loop's refresh rate in
 *       frames per second (default 60; fractions allowed; 1 to 1000).
 *       Sets the guest frame period the VSync pass paces itself by.</li>
 *   <li>{@code display.debug_frames} = {@code true}/{@code false} (default
 *       false): log per-frame callback counts, raster hashes and
 *       painted-pixel totals from the render loop. Off because the hash and
 *       count scan the whole raster each frame.</li>
 *   <li>{@code install.progress} = {@code true}/{@code false} (default
 *       true): show install progress (a console bar for {@code run}, a
 *       dialog for {@code gui}). The CLI {@code --no-progress} wins when
 *       present; non-interactive console runs disable the bar too.</li>
 *   <li>{@code install.threads} = positive integer (default 4): requested
 *       installation translation workers. The installer also caps the
 *       effective count at the available processors and the app's class
 *       count.</li>
 *   <li>{@code log.level} = runtime logger level ({@code TRACE}, {@code
 *       DEBUG}, {@code INFO}, {@code WARN}, {@code ERROR}; default
 *       {@code INFO}). The CLI {@code --log-level}/{@code -l} wins when
 *       present.</li>
 *   <li>{@code font.families} = comma-separated preferred desktop font
 *       families (config wins over a {@code TARTINE_FONT_FAMILIES} env
 *       value; the built-in list is last).</li>
 *   <li>{@code sdcard.mount} = an existing host directory that replaces
 *       the default private virtual sdcard (<code>&lt;root&gt;/sdcard</code>);
 *       refused unless absolute, existing, not a junction/symlink, not
 *       a filesystem root, and not enclosing the Tartine root.
 *       Read-only by default; {@code sdcard.mount.readonly=false}
 *       clears that. {@code TARTINE_SDCARD} env acts as the same
 *       override when the config key is absent (config wins).</li>
 *   <li>{@code theme.mode} = {@code auto} (default), {@code light} or
 *       {@code dark} — sets the guest {@code Configuration} night bit.
 *       {@code auto} follows the desktop's light/dark setting when one can
 *       be read (Windows registry, macOS defaults, GNOME/KDE on Linux),
 *       falling back to light.</li>
 * </ul>
 *
 * <p>A missing or unreadable file loads defaults; values apply once at
 * process start and live for the whole run (fresh JVM per run, so stale
 * overrides never persist).
 */
public final class HostConfig {
    private static final Logger log = Logger.getLogger(HostConfig.class.getName());
    /**
     * Strong references to the loggers configured in {@link #configureLogging}.
     * JUL's {@code LogManager} only holds loggers weakly, so a configured
     * namespace logger must stay reachable here or its level is silently lost
     * after a GC (SpotBugs LG_LOST_LOGGER_DUE_TO_WEAK_REFERENCE).
     */
    private static final List<Logger> PINNED_LOGGERS = new ArrayList<>();
    static final String FILE_NAME = "config.properties";

    /** Default refresh rate when {@code display.refresh_hz} is absent. */
    static final double DEFAULT_REFRESH_HZ = 60.0;

    private static final double MIN_REFRESH_HZ = 1.0;
    private static final double MAX_REFRESH_HZ = 1000.0;

    /** Render-loop tick period; {@link #apply} rewrites it from config. */
    private static long framePeriodNanos = periodNanos(DEFAULT_REFRESH_HZ);

    /** Render-loop diagnostics; {@link #apply} rewrites it from config. */
    private static boolean debugFrames;
    /** Install progress UI; {@link #apply} rewrites it from config. */
    private static boolean installProgress = true;
    /** Installation worker count; {@link #apply} rewrites it from config. */
    private static int installThreads = 4;
    /** Logger level name ({@code log.level}), derived ({@link #configureLogging}). */
    private static String logLevel = "INFO";

    static {
        // Install the concise console format before any config warning is
        // logged; the CLI may already have seeded tartine.log.level.
        configureLogging(System.getProperty("tartine.log.level"));
    }

    private HostConfig() {
    }

    /**
     * The render loop's frame period in nanoseconds, resolved from
     * {@code display.refresh_hz} (default 60 Hz). Read once by the loop.
     */
    public static long framePeriodNanos() {
        return framePeriodNanos;
    }

    /**
     * Whether the render loop logs per-frame hash and painted-pixel
     * statistics ({@code display.debug_frames}, default false).
     */
    public static boolean debugFrames() {
        return debugFrames;
    }

    /**
     * Whether the run/gui commands show installation progress
     * ({@code install.progress}, default true). The CLI
     * {@code --no-progress} wins when present.
     */
    public static boolean installProgress() {
        return installProgress;
    }

    /**
     * Requested installation translation workers ({@code install.threads},
     * default 4). The installer caps this at the available processors.
     */
    public static int installThreads() {
        return installThreads;
    }

    /** Test seam: restores the default 60 Hz period. */
    static void resetFrameRate() {
        framePeriodNanos = periodNanos(DEFAULT_REFRESH_HZ);
    }

    /** Test seam: restores the default diagnostics setting (off). */
    static void resetDebugFrames() {
        debugFrames = false;
    }

    /** Test seam: restores the default install progress setting (on). */
    static void resetInstallProgress() {
        installProgress = true;
    }

    /** Test seam: restores the default installation worker count (four). */
    static void resetInstallThreads() {
        installThreads = 4;
    }

    /** Test seam: restores the default log level name. */
    static void resetLogLevel() {
        logLevel = "INFO";
    }

    /** Resolved log level name from config (CLI overrides at startup). */
    public static String logLevel() {
        return logLevel;
    }

    /**
     * Applies {@code cliLevel} (non-null wins) or the config-level name to
     * the {@link java.util.logging} root logger and installs the concise
     * logcat-style {@link ConsoleHandler} on stderr. ConsoleHandler flushes
     * after every record, so diagnostics stay ordered with command results
     * on stdout. Call after {@link #load}.
     */
    public static void configureLogging(String cliLevel) {
        String levelName = (cliLevel != null && !cliLevel.isBlank())
                ? cliLevel.trim() : logLevel;
        String normalized = normalizeLogLevel(levelName);
        if (normalized == null) {
            normalized = "INFO";
        }
        logLevel = normalized;
        System.setProperty("tartine.log.level", normalized);
        Level level = toJulLevel(normalized);
        Logger root = Logger.getLogger("");
        root.setLevel(level);
        PINNED_LOGGERS.clear();
        PINNED_LOGGERS.add(root);
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(level);
        console.setFormatter(new LogFormat());
        root.addHandler(console);
        // The JDK logs through JUL too (ProcessBuilder emits debug traces);
        // keep its namespaces at INFO so DEBUG/TRACE only amplifies Tartine
        // and guest logs. Android reserves java.*/javax.*/jdk.*/sun.* for
        // the platform, so no guest class can land there.
        for (String namespace : new String[] {"java", "javax", "jdk", "sun",
                "com.sun"}) {
            Logger logger = Logger.getLogger(namespace);
            logger.setLevel(Level.INFO);
            PINNED_LOGGERS.add(logger);
        }
    }

    /** Maps a normalized config name to a {@code java.util.logging} level. */
    static Level toJulLevel(String normalized) {
        return switch (normalized) {
            case "TRACE" -> Level.FINEST;
            case "DEBUG" -> Level.FINE;
            case "WARN" -> Level.WARNING;
            case "ERROR" -> Level.SEVERE;
            case "OFF" -> Level.OFF;
            default -> Level.INFO;
        };
    }

    private static String normalizeLogLevel(String name) {
        if (name == null || name.isBlank()) {
            return "INFO";
        }
        String upper = name.trim().toUpperCase(java.util.Locale.ROOT);
        for (String valid : new String[]{"TRACE", "DEBUG", "INFO",
                "WARN", "ERROR", "OFF"}) {
            if (valid.equals(upper)) {
                return upper;
            }
        }
        return null;
    }

    /** Loads {@code <root>/config.properties} (defaults when absent). */
    public static void load() {
        loadFrom(Vfs.root().resolve(FILE_NAME));
    }

    static void loadFrom(Path file) {
        loadFrom(file, SystemTheme::detect);
    }

    /** {@code detect}: host dark-mode probe seam (tests inject a value). */
    static void loadFrom(Path file, Supplier<Boolean> detect) {
        if (!Files.isRegularFile(file)) {
            applyTheme(new Properties(), detect);
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(file,
                StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            log.warning("Tartine: config " + file + " unreadable: " + e);
            applyTheme(props, detect);
            return;
        }
        apply(props, detect);
        if (!props.containsKey("font.families")) {
            // Env fallback: TARTINE_FONT_FAMILIES = same family list.
            String env = System.getenv("TARTINE_FONT_FAMILIES");
            List<String> families = parseFamilies(env);
            if (!families.isEmpty()) {
                Paint.tartineSetPreferredFamilies(
                        families.toArray(new String[0]));
            }
        }
    }

    /** Applies parsed config keys (stderr + skip on any bad value). */
    static void apply(Properties props) {
        apply(props, SystemTheme::detect);
    }

    /** {@code detect}: host dark-mode probe seam (tests inject a value). */
    static void apply(Properties props, Supplier<Boolean> detect) {
        for (String name : props.stringPropertyNames()) {
            String value = props.getProperty(name);
            if (name.startsWith("color.")) {
                applyColor(name, value);
            } else if (name.equals("display.refresh_hz")) {
                // Handled once below (order-independent).
            } else if (name.equals("display.debug_frames")) {
                Boolean enabled = parseBool(name, value);
                if (enabled != null) {
                    debugFrames = enabled;
                }
            } else if (name.equals("install.progress")) {
                Boolean enabled = parseBool(name, value);
                if (enabled != null) {
                    installProgress = enabled;
                }
            } else if (name.equals("install.threads")) {
                applyInstallThreads(value);
            } else if (name.equals("font.families")) {
                List<String> families = parseFamilies(value);
                if (families.isEmpty()) {
                    log.warning("Tartine: config ignored: " + name + "="
                            + value + " (need a comma-separated family list)");
                    continue;
                }
                Paint.tartineSetPreferredFamilies(
                        families.toArray(new String[0]));
            } else if (name.equals("theme.mode")) {
                // Handled once below (order-independent).
            } else if (name.equals("sdcard.mount") || name.equals("sdcard.mount.readonly")) {
                // Handled once below (order-independent read: readonly may
                // appear before the mount it qualifies).
            } else if (name.equals("log.level")) {
                String normalized = normalizeLogLevel(value.trim());
                if (normalized == null) {
                    log.warning("Tartine: config ignored: " + name + "="
                            + value + " (need TRACE, DEBUG, INFO, WARN, ERROR or OFF)");
                } else {
                    logLevel = normalized;
                }
            } else {
                log.warning("Tartine: config ignored: unknown key '" + name + "'");
            }
        }
        applyTheme(props, detect);
        applyRefreshRate(props);
        applySdcard(props);
    }

    /**
     * Render-loop refresh rate: {@code display.refresh_hz} frames per second
     * (default 60). Fractional rates are accepted (59.94, 119.88); values
     * outside 1-1000 are warned and skipped, keeping the default.
     */
    private static void applyRefreshRate(Properties props) {
        String raw = props.getProperty("display.refresh_hz");
        if (raw == null) {
            return;
        }
        double hz = Double.NaN;
        try {
            hz = Double.parseDouble(raw.trim());
        } catch (NumberFormatException ignored) {
            // Reported by the range check below.
        }
        if (!(hz >= MIN_REFRESH_HZ && hz <= MAX_REFRESH_HZ)) {
            log.warning("Tartine: config ignored: display.refresh_hz=" + raw
                    + " (need frames per second between "
                    + (int) MIN_REFRESH_HZ + " and " + (int) MAX_REFRESH_HZ
                    + ")");
            return;
        }
        framePeriodNanos = periodNanos(hz);
    }

    /** Nanoseconds per frame, rounded, never zero. */
    private static long periodNanos(double hz) {
        return Math.max(1L, Math.round(1_000_000_000.0 / hz));
    }

    /**
     * Host light/dark preference: explicit {@code light}/{@code dark} wins;
     * {@code auto} (default, also used after an invalid value) asks the
     * platform probe and falls back to light when no setting is readable.
     */
    private static void applyTheme(Properties props, Supplier<Boolean> detect) {
        String raw = props.getProperty("theme.mode");
        String mode = raw == null ? "auto" : raw.trim().toLowerCase(Locale.ROOT);
        if (!mode.equals("auto") && !mode.equals("light") && !mode.equals("dark")) {
            log.warning("Tartine: config ignored: theme.mode=" + raw
                    + " (need auto, light or dark)");
            mode = "auto";
        }
        boolean dark;
        if (mode.equals("dark")) {
            dark = true;
        } else if (mode.equals("light")) {
            dark = false;
        } else {
            Boolean host = null;
            if (detect != null) {
                try {
                    host = detect.get();
                } catch (RuntimeException ignored) {
                    // Best effort: an unavailable probe means light.
                }
            }
            dark = Boolean.TRUE.equals(host);
        }
        ThemeMode.setDark(dark);
    }

    /**
     * Shared-storage card mounts (AGENTS VFS tiers, decided 2026-10-19):
     * {@code sdcard.mount} = an existing host directory replacing the
     * default virtual card; it is read-only by default, cleared by
     * {@code sdcard.mount.readonly=false}. Without a config mount,
     * {@code TARTINE_SDCARD} provides the same override (config wins).
     * Both dirs validate through {@link Vfs#acceptOverride}
     * (absolute, existing, no root/junction/indirection, never enclosing
     * the Tartine root).
     */
    private static void applySdcard(Properties props) {
        Boolean readOnly = parseBool("sdcard.mount.readonly",
                props.getProperty("sdcard.mount.readonly"));
        String mountRaw = props.getProperty("sdcard.mount");
        boolean fromConfig = mountRaw != null;
        if (!fromConfig) {
            mountRaw = System.getenv("TARTINE_SDCARD");
            if (mountRaw == null || mountRaw.isBlank()) {
                if (readOnly != null) {
                    log.warning("Tartine: config ignored: "
                            + "sdcard.mount.readonly=" + boolLiteral(readOnly)
                            + " (no sdcard.mount or TARTINE_SDCARD to qualify)");
                }
                return;
            }
        }
        Path mount = Vfs.acceptOverride(mountRaw);
        if (mount == null) {
            return; // acceptOverride explained the refusal
        }
        if (readOnly == null) {
            log.info("Tartine: sdcard mount '" + mount
                    + "' is read-only by default; set"
                    + " sdcard.mount.readonly=false for write access");
            readOnly = Boolean.TRUE;
        }
        Vfs.configure(new Vfs.Sdcard(mount, readOnly));
    }

    /** Installation worker count: a positive integer, else warn and skip. */
    private static void applyInstallThreads(String raw) {
        int threads = -1;
        try {
            threads = Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            // Reported by the range check below.
        }
        if (threads < 1) {
            log.warning("Tartine: config ignored: install.threads=" + raw
                    + " (need a positive integer)");
            return;
        }
        installThreads = threads;
    }

    /** The boolean literal the caller handed us, for warning text. */
    private static String boolLiteral(Boolean value) {
        return Boolean.TRUE.equals(value) ? "true" : "false";
    }

    /** {@code true}/{@code false} case-insensitive, else null with a warning. */
    private static Boolean parseBool(String name, String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) {
            return Boolean.parseBoolean(text);
        }
        log.warning("Tartine: config ignored: " + name + "="
                + text + " (need true or false)");
        return null;
    }

    private static void applyColor(String name, String value) {
        Integer id = namedColorId(name.substring("color.".length()));
        Integer argb = parseColor(value);
        if (id == null || argb == null) {
            log.warning("Tartine: config ignored: " + name + "=" + value
                    + " (need a canonical android.R$color name like"
                    + " system_accent1_10, a decimal-or-0x color id, and a"
                    + " #RRGGBB (opaque) / #AARRGGBB / 0xAARRGGBB / decimal"
                    + " ARGB value)");
            return;
        }
        SystemColors.setOverride(id, argb);
    }

    /**
     * A color key is either a canonical {@code android.R$color} constant
     * name (the spelling every ROM overlay uses; canonical because it is
     * the jar constant, not an alias we invent) or a numeric id. Names
     * resolve through the generated
     * {@code tartine.fw.SystemResourceNames} table (extracted from the
     * LOCAL SDK jar); {@code android.R$color} itself lives only in the
     * dev-time jar, never at runtime (see the audit's SDK-free-runtime
     * finding).
     */
    private static Integer namedColorId(String raw) {
        String text = raw.trim();
        Integer id = SystemResourceNames.idForName(text);
        if (id != null) {
            return id;
        }
        return parseId(text);
    }

    /** Decimal or {@code 0x}-hex id; positive, int-range. */
    private static Integer parseId(String raw) {
        return parseInt(raw, 0x7FFF_FFFFL);
    }

    /** {@code 0x}-hex or decimal 32-bit ARGB, literal; Android's
     * {@code #RRGGBB} notation answers opaque via {@link #parseColor}. */
    private static Integer parseColor(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.startsWith("#")) {
            String hex = text.substring(1);
            try {
                long value = Long.parseLong(hex, 16);
                if (hex.length() == 6) { // Android notation: #RRGGBB opaque
                    value |= 0xFF000000L;
                }
                if (value < 0 || value > 0xFFFF_FFFFL) {
                    return null;
                }
                return (int) value;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return parseInt(text, 0xFFFF_FFFFL);
    }

    private static Integer parseInt(String raw, long max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        int skip = 0;
        if (text.startsWith("0x") || text.startsWith("0X")) {
            skip = 2; // otherwise decimal; colors with # parse first
        }
        try {
            long value = Long.parseLong(text.substring(skip), skip > 0 ? 16 : 10);
            if (value < 0 || value > max) {
                return null;
            }
            return (int) value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Comma-separated, trimmed, non-blank family names. */
    private static List<String> parseFamilies(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String part : raw.split(",")) {
            String family = part.trim();
            if (!family.isEmpty()) {
                out.add(family);
            }
        }
        return out;
    }
}
