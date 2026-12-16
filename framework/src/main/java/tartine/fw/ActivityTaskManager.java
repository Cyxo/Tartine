package tartine.fw;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Guest activity table and navigation seam.
 *
 * <p>The desktop twin of the device's ActivityTaskManager: the host installs
 * the app's manifest-declared activities before guest code runs, and
 * {@code Context.startActivity} resolves the intent against that table. A
 * resolved launch is handed to the host {@link Host}, which owns the guest
 * process, class loading, lifecycle and the shared GL window. With no host
 * configured (framework tests, headless probes) launches remain the historical
 * logged no-op.
 *
 * <p>Only activities in the installed app can run. Explicit components in
 * another package and implicit intents with no matching declaration are
 * ignored with a log instead of crossing the single-app window boundary.
 */
public final class ActivityTaskManager {
    private static final Logger log =
            Logger.getLogger(ActivityTaskManager.class.getName());

    private static final Object LOCK = new Object();

    /**
     * AOSP {@code Resources.selectDefaultTheme}/{@code selectSystemTheme}
     * (frameworks/base core/java/android/content/res/Resources.java): an app
     * with no manifest theme gets the platform theme its targetSdk asked for.
     * Below Honeycomb that is the legacy {@code Theme}; 11-13 is
     * {@code Theme.Holo}, 14-23 {@code Theme.DeviceDefault}, and 24+ is
     * {@code Theme.DeviceDefault.Light.DarkActionBar}.
     */
    private static final int THEME = 0x01030005;
    private static final int THEME_HOLO = 0x0103006b;
    private static final int THEME_DEVICE_DEFAULT = 0x01030128;
    private static final int THEME_DEVICE_DEFAULT_LIGHT_DARK_ACTION_BAR =
            0x0103013f;

    private static final int HONEYCOMB = 11;
    private static final int ICE_CREAM_SANDWICH = 14;
    private static final int NOUGAT = 24;

    private static boolean configured;
    private static String packageName = "";
    private static int applicationTheme;
    private static int targetSdk;
    private static List<ActivityEntry> activities = Collections.emptyList();
    private static Map<String, ActivityEntry> byName = Collections.emptyMap();
    private static Host host;

    private ActivityTaskManager() {
    }

    /**
     * One manifest activity (or alias). {@code targetClass} is the class the
     * host loads; for an alias it is the declaration's {@code targetActivity}.
     * A zero theme inherits from the target declaration or the application.
     */
    public record ActivityEntry(String className, String targetClass,
            int theme, int orientation, List<Filter> filters,
            CharSequence label, int icon) {
        public ActivityEntry {
            if (className == null || className.isEmpty()) {
                throw new IllegalArgumentException("activity name is empty");
            }
            if (targetClass == null || targetClass.isEmpty()) {
                targetClass = className;
            }
            filters = filters == null ? List.of() : List.copyOf(filters);
        }

        /** Entry without a manifest label/icon or orientation override. */
        public ActivityEntry(String className, String targetClass, int theme,
                List<Filter> filters) {
            this(className, targetClass, theme,
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, filters,
                    null, 0);
        }

        /** Entry without an orientation override. */
        public ActivityEntry(String className, String targetClass, int theme,
                List<Filter> filters, CharSequence label, int icon) {
            this(className, targetClass, theme,
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, filters,
                    label, icon);
        }
    }

    /** One manifest {@code <intent-filter>}, limited to launch matching. */
    public record Filter(List<String> actions, List<String> categories,
            List<String> schemes) {
        public Filter {
            actions = actions == null ? List.of() : List.copyOf(actions);
            categories = categories == null ? List.of() : List.copyOf(categories);
            schemes = schemes == null ? List.of() : List.copyOf(schemes);
        }

        boolean matches(String action, Set<String> wantedCategories,
                String scheme) {
            if (!actions.contains(action)) {
                return false;
            }
            if (wantedCategories != null) {
                for (String category : wantedCategories) {
                    if (!categories.contains(category)) {
                        return false;
                    }
                }
            }
            if (scheme == null) {
                return schemes.isEmpty();
            }
            return schemes.contains(scheme);
        }
    }

    /**
     * A resolved activity class plus the theme and screen orientation the
     * host applies before create.
     */
    public record ResolvedActivity(String className, int theme,
            int orientation) {
        /** Resolved activity with no orientation override. */
        public ResolvedActivity(String className, int theme) {
            this(className, theme,
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        }
    }

    /** Host-side process/window owner for resolved launches. */
    public interface Host {
        void startActivity(Intent intent, ResolvedActivity activity);

        /**
         * Launch for a result. Hosts without result support (headless test
         * fakes) inherit a plain launch; the desktop host overrides it.
         */
        default void startActivityForResult(Intent intent,
                ResolvedActivity activity, Activity caller, int requestCode) {
            startActivity(intent, activity);
        }

        void finishActivity(Activity activity);

        /**
         * Relaunch for a configuration change. Headless hosts without
         * recreation support keep the historical no-op behavior.
         */
        default void recreateActivity(Activity activity) {
        }
    }

    /**
     * Installs the app's activity declarations, its application theme and the
     * manifest {@code targetSdkVersion} used to pick the default theme.
     * Later calls replace the table and keep the previously installed host.
     */
    public static void configure(String appPackage,
            List<ActivityEntry> entries, int theme, int targetSdkVersion) {
        List<ActivityEntry> safeEntries = entries == null
                ? List.of() : List.copyOf(entries);
        Map<String, ActivityEntry> index = new LinkedHashMap<>();
        for (ActivityEntry entry : safeEntries) {
            index.put(entry.className(), entry);
        }
        synchronized (LOCK) {
            configured = true;
            packageName = appPackage == null ? "" : appPackage;
            applicationTheme = theme;
            targetSdk = targetSdkVersion;
            activities = safeEntries;
            byName = Collections.unmodifiableMap(index);
        }
    }

    /** Installs the host launcher; null leaves launches as logged no-ops. */
    public static void setHost(Host activityHost) {
        synchronized (LOCK) {
            host = activityHost;
        }
    }

    /** Test seam: forget the app, table and host. */
    public static void reset() {
        synchronized (LOCK) {
            configured = false;
            packageName = "";
            applicationTheme = 0;
            targetSdk = 0;
            activities = Collections.emptyList();
            byName = Collections.emptyMap();
            host = null;
        }
    }

    /** Whether an app has been configured for this run. */
    public static boolean isConfigured() {
        synchronized (LOCK) {
            return configured;
        }
    }

    /** The configured package, or the empty string before launch. */
    public static String packageName() {
        synchronized (LOCK) {
            return packageName;
        }
    }

    /** The theme declared for {@code className}, or the application theme. */
    public static int themeFor(String className) {
        synchronized (LOCK) {
            ActivityEntry entry = byName.get(className);
            return entry == null ? defaultTheme() : themeForLocked(entry);
        }
    }

    /** The manifest label for {@code className}, or null when none. */
    public static CharSequence labelFor(String className) {
        synchronized (LOCK) {
            ActivityEntry entry = entryLocked(className);
            return entry == null ? null : entry.label();
        }
    }

    /** The manifest icon resource id for {@code className}, or 0. */
    public static int iconFor(String className) {
        synchronized (LOCK) {
            ActivityEntry entry = entryLocked(className);
            return entry == null ? 0 : entry.icon();
        }
    }

    /**
     * The manifest screen orientation for {@code className}, following an
     * alias to its target declaration. Falls back to
     * {@link ActivityInfo#SCREEN_ORIENTATION_UNSPECIFIED}.
     */
    public static int orientationFor(String className) {
        synchronized (LOCK) {
            ActivityEntry entry = byName.get(className);
            return entry == null
                    ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    : orientationForLocked(entry);
        }
    }

    private static ActivityEntry entryLocked(String className) {
        ActivityEntry entry = byName.get(className);
        if (entry != null && entry.label() == null && entry.icon() == 0
                && !entry.targetClass().equals(entry.className())) {
            ActivityEntry target = byName.get(entry.targetClass());
            if (target != null) {
                return target;
            }
        }
        return entry;
    }

    /**
     * Resolves an intent against the installed activity table without
     * launching. Returns null when the target is outside the app or no
     * declaration matches.
     */
    public static ResolvedActivity resolve(Intent intent) {
        synchronized (LOCK) {
            return resolveLocked(intent);
        }
    }

    /**
     * Implements {@code Context.startActivity}: resolve and ask the host to
     * launch. Returns whether a same-app target was handed off.
     */
    public static boolean start(Context caller, Intent intent) {
        ResolvedActivity target;
        Intent launch;
        Host currentHost;
        synchronized (LOCK) {
            if (!configured) {
                logIgnored(intent, "no activity table");
                return false;
            }
            target = resolveLocked(intent);
            if (target == null) {
                logIgnored(intent, "no matching activity");
                return false;
            }
            currentHost = host;
            launch = new Intent(intent);
            launch.setComponent(new ComponentName(packageName,
                    target.className()));
        }
        if (currentHost == null) {
            logIgnored(intent, "no activity host");
            return false;
        }
        currentHost.startActivity(launch, target);
        return true;
    }

    /**
     * Implements {@code Activity.startActivityForResult}: same resolution as
     * {@link #start}, but the host records the caller and request code and
     * delivers the launched activity's result when it finishes.
     */
    public static boolean startForResult(Activity caller, Intent intent,
            int requestCode) {
        ResolvedActivity target;
        Intent launch;
        Host currentHost;
        synchronized (LOCK) {
            if (!configured) {
                logIgnored(intent, "no activity table");
                return false;
            }
            target = resolveLocked(intent);
            if (target == null) {
                logIgnored(intent, "no matching activity");
                return false;
            }
            currentHost = host;
            launch = new Intent(intent);
            launch.setComponent(new ComponentName(packageName,
                    target.className()));
        }
        if (currentHost == null) {
            logIgnored(intent, "no activity host");
            return false;
        }
        currentHost.startActivityForResult(launch, target, caller, requestCode);
        return true;
    }

    /** Implements {@code Activity.finish}: let the host pop the activity. */
    public static void finish(Activity activity) {
        Host currentHost;
        synchronized (LOCK) {
            currentHost = host;
        }
        if (currentHost != null) {
            currentHost.finishActivity(activity);
        }
    }

    /** Implements {@code Activity.recreate}: let the host relaunch in place. */
    public static void recreate(Activity activity) {
        Host currentHost;
        synchronized (LOCK) {
            currentHost = host;
        }
        if (currentHost != null) {
            currentHost.recreateActivity(activity);
        }
    }

    private static ResolvedActivity resolveLocked(Intent intent) {
        if (intent == null) {
            return null;
        }
        ComponentName component = intent.getComponent();
        if (component != null) {
            if (!packageName.equals(component.getPackageName())) {
                return null;
            }
            ActivityEntry entry = byName.get(component.getClassName());
            return entry == null
                    ? null : new ResolvedActivity(entry.targetClass(),
                            themeForLocked(entry),
                            orientationForLocked(entry));
        }
        String requestedPackage = intent.getPackage();
        if (requestedPackage != null && !requestedPackage.isEmpty()
                && !requestedPackage.equals(packageName)) {
            return null;
        }
        String action = intent.getAction();
        if (action == null) {
            return null;
        }
        Set<String> categories = intent.getCategories();
        Uri data = intent.getData();
        String scheme = data == null ? null : data.getScheme();
        for (ActivityEntry entry : activities) {
            for (Filter filter : entry.filters()) {
                if (filter.matches(action, categories, scheme)) {
                    return new ResolvedActivity(entry.targetClass(),
                            themeForLocked(entry),
                            orientationForLocked(entry));
                }
            }
        }
        return null;
    }

    private static int orientationForLocked(ActivityEntry entry) {
        if (entry.orientation() != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
            return entry.orientation();
        }
        ActivityEntry target = byName.get(entry.targetClass());
        if (target != null
                && target.orientation()
                        != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
            return target.orientation();
        }
        return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    }

    private static int themeForLocked(ActivityEntry entry) {
        if (entry.theme() != 0) {
            return entry.theme();
        }
        ActivityEntry target = byName.get(entry.targetClass());
        if (target != null && target.theme() != 0) {
            return target.theme();
        }
        return defaultTheme();
    }

    private static int defaultTheme() {
        if (applicationTheme != 0) {
            return applicationTheme;
        }
        if (targetSdk < HONEYCOMB) {
            return THEME;
        }
        if (targetSdk < ICE_CREAM_SANDWICH) {
            return THEME_HOLO;
        }
        if (targetSdk < NOUGAT) {
            return THEME_DEVICE_DEFAULT;
        }
        return THEME_DEVICE_DEFAULT_LIGHT_DARK_ACTION_BAR;
    }

    private static void logIgnored(Intent intent, String reason) {
        log.info("startActivity ignored (" + reason + "): "
                + (intent == null ? "null intent" : describe(intent)));
    }

    private static String describe(Intent intent) {
        StringBuilder text = new StringBuilder();
        if (intent.getAction() != null) {
            text.append(intent.getAction());
        }
        if (intent.getComponent() != null) {
            text.append(' ').append(intent.getComponent().flattenToShortString());
        }
        return text.length() == 0 ? "(empty intent)" : text.toString();
    }

    /** Declarations in document order (implicit resolution uses this order). */
    public static List<ActivityEntry> declaredActivities() {
        synchronized (LOCK) {
            return new ArrayList<>(activities);
        }
    }
}
