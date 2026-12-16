package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.ActivityTaskManager.ActivityEntry;
import tartine.fw.ActivityTaskManager.Filter;
import tartine.fw.ActivityTaskManager.ResolvedActivity;

/** Manifest-table intent resolution and the host launch/finish hand-off. */
class ActivityTaskManagerTest {
    private static final String PKG = "com.example.app";
    private static final String MAIN = PKG + ".MainActivity";
    private static final String DEBUG = PKG + ".DebugActivity";
    private static final String ALIAS = PKG + ".LauncherAlias";
    private static final int APP_THEME = 0x7f010001;
    private static final int DEBUG_THEME = 0x7f010002;

    private RecordingHost host;

    @BeforeEach
    void installTable() {
        ActivityTaskManager.reset();
        // Context.getPackageName() feeds Intent(Context, Class): the explicit
        // component's package must be the installed app's.
        PermissionManager.configure(PKG, List.of(), 36, null);
        host = new RecordingHost();
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(MAIN, MAIN, 0, List.of(new Filter(
                        List.of(Intent.ACTION_MAIN),
                        List.of(Intent.CATEGORY_LAUNCHER), List.of()))),
                new ActivityEntry(DEBUG, DEBUG, DEBUG_THEME, List.of(
                        new Filter(List.of("com.example.SHOW_DEBUG"),
                                List.of(Intent.CATEGORY_DEFAULT), List.of()),
                        new Filter(List.of(Intent.ACTION_VIEW),
                                List.of(Intent.CATEGORY_DEFAULT,
                                        Intent.CATEGORY_BROWSABLE),
                                List.of("example")))),
                new ActivityEntry(ALIAS, MAIN, 0, List.of()),
                new ActivityEntry(DebugActivity.class.getName(),
                        DebugActivity.class.getName(), DEBUG_THEME, List.of())),
                APP_THEME, 36);
        ActivityTaskManager.setHost(host);
    }

    @AfterEach
    void resetManager() {
        ActivityTaskManager.reset();
        PermissionManager.reset();
    }

    @Test
    void explicitSameAppLaunchResolvesAndNotifiesTheHost() {
        Context caller = new Context();
        Intent intent = new Intent(caller, DebugActivity.class)
                .putExtra("count", 3);

        assertTrue(ActivityTaskManager.start(caller, intent));

        assertEquals(1, host.started.size());
        Intent launch = host.started.get(0);
        ResolvedActivity target = host.targets.get(0);
        assertEquals(DebugActivity.class.getName(), target.className());
        assertEquals(DEBUG_THEME, target.theme());
        assertEquals(new ComponentName(PKG, DebugActivity.class.getName()),
                launch.getComponent());
        assertEquals(3, launch.getIntExtra("count", 0));
        assertNotSame(intent, launch, "the host gets its own copy");
        assertEquals(new ComponentName(PKG, DebugActivity.class.getName()),
                intent.getComponent(),
                "the caller's own component is left untouched");
    }

    @Test
    void implicitLaunchStampsTheCopyNotTheCallersIntent() {
        Intent intent = new Intent("com.example.SHOW_DEBUG")
                .addCategory(Intent.CATEGORY_DEFAULT);

        assertTrue(ActivityTaskManager.start(new Context(), intent));

        assertNull(intent.getComponent(), "the caller's intent stays implicit");
        assertEquals(new ComponentName(PKG, DEBUG),
                host.started.get(0).getComponent());
    }

    @Test
    void missingManifestThemeFallsBackToThePlatformTheme() {
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(MAIN, MAIN, 0, List.of())), 0, 0);

        assertEquals(0x01030005, ActivityTaskManager.themeFor(MAIN),
                "a pre-Honeycomb app with no theme uses the legacy Theme");
        assertEquals(0x01030005, ActivityTaskManager.themeFor(DEBUG));
    }

    @Test
    void missingManifestThemeFollowsTheTargetSdk() {
        // AOSP Resources.selectSystemTheme: Holo for 11-13, DeviceDefault for
        // 14-23, DeviceDefault.Light.DarkActionBar for 24+.
        assertEquals(0x0103006b, defaultThemeForTarget(11));
        assertEquals(0x0103006b, defaultThemeForTarget(13));
        assertEquals(0x01030128, defaultThemeForTarget(14));
        assertEquals(0x01030128, defaultThemeForTarget(23));
        assertEquals(0x0103013f, defaultThemeForTarget(24));
        assertEquals(0x01030005, defaultThemeForTarget(10));
    }

    private static int defaultThemeForTarget(int targetSdk) {
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(MAIN, MAIN, 0, List.of())), 0, targetSdk);
        return ActivityTaskManager.themeFor(MAIN);
    }

    @Test
    void orientationFollowsTheDeclarationAndItsAliasTarget() {
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(MAIN, MAIN, 0,
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                        List.of(new Filter(List.of(Intent.ACTION_MAIN),
                                List.of(Intent.CATEGORY_LAUNCHER), List.of())),
                        null, 0),
                new ActivityEntry(ALIAS, MAIN, 0, List.of())),
                APP_THEME, 36);

        assertEquals(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                ActivityTaskManager.orientationFor(MAIN));
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                ActivityTaskManager.orientationFor(ALIAS),
                "an alias inherits its target's orientation");
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
                ActivityTaskManager.orientationFor(DEBUG));

        ResolvedActivity resolved = ActivityTaskManager.resolve(
                new Intent().setClassName(PKG, MAIN));
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                resolved.orientation());
    }

    @Test
    void explicitExternalComponentDoesNotLaunch() {
        Intent intent = new Intent()
                .setClassName("com.other.app", "com.other.app.MainActivity");

        assertFalse(ActivityTaskManager.start(new Context(), intent));
        assertTrue(host.started.isEmpty());
        assertNull(ActivityTaskManager.resolve(intent));
    }

    @Test
    void undeclaredSameAppComponentDoesNotLaunch() {
        Intent intent = new Intent().setClassName(PKG, PKG + ".Missing");

        assertFalse(ActivityTaskManager.start(new Context(), intent));
        assertTrue(host.started.isEmpty());
    }

    @Test
    void implicitLaunchMatchesActionAndDefaultCategory() {
        Intent intent = new Intent("com.example.SHOW_DEBUG")
                .addCategory(Intent.CATEGORY_DEFAULT);

        ResolvedActivity resolved = ActivityTaskManager.resolve(intent);

        assertEquals(DEBUG, resolved.className());
        assertEquals(DEBUG_THEME, resolved.theme());
    }

    @Test
    void implicitLaunchRequiresEveryRequestedCategory() {
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .addCategory(Intent.CATEGORY_BROWSABLE);

        assertNull(ActivityTaskManager.resolve(intent),
                "VIEW also requires DEFAULT, which the caller did not add");
    }

    @Test
    void implicitLaunchMatchesTheDeclaredDataScheme() {
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .addCategory(Intent.CATEGORY_DEFAULT)
                .addCategory(Intent.CATEGORY_BROWSABLE);

        assertEquals(DEBUG, ActivityTaskManager.resolve(
                intent.setData(android.net.Uri.parse("example://logs")))
                .className());
        assertNull(ActivityTaskManager.resolve(
                intent.setData(android.net.Uri.parse("https://logs"))));
    }

    @Test
    void launcherFilterResolvesMainActivity() {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);

        assertEquals(MAIN, ActivityTaskManager.resolve(intent).className());
    }

    @Test
    void packageRestrictionRejectsAnotherApp() {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage("com.other.app");

        assertNull(ActivityTaskManager.resolve(intent));
    }

    @Test
    void labelAndIconFallBackFromAliasToTarget() {
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(MAIN, MAIN, 0, List.of(), "Main label",
                        0x7f020001),
                new ActivityEntry(ALIAS, MAIN, 0, List.of())), APP_THEME, 36);

        assertEquals("Main label", ActivityTaskManager.labelFor(MAIN));
        assertEquals(0x7f020001, ActivityTaskManager.iconFor(MAIN));
        assertEquals("Main label", ActivityTaskManager.labelFor(ALIAS),
                "an alias without its own label inherits its target's");
        assertEquals(0x7f020001, ActivityTaskManager.iconFor(ALIAS),
                "an alias without its own icon inherits its target's");
        assertNull(ActivityTaskManager.labelFor(PKG + ".Missing"));
        assertEquals(0, ActivityTaskManager.iconFor(PKG + ".Missing"));
    }

    @Test
    void themesFallBackToTheTargetThenTheApplication() {
        assertEquals(DEBUG_THEME, ActivityTaskManager.themeFor(DEBUG));
        assertEquals(APP_THEME, ActivityTaskManager.themeFor(MAIN));
        assertEquals(APP_THEME, ActivityTaskManager.themeFor(ALIAS),
                "an alias inherits its target's theme, then the application's");
        assertEquals(APP_THEME, ActivityTaskManager.themeFor(PKG + ".Missing"));
    }

    @Test
    void noHostKeepsTheLaunchNoOp() {
        ActivityTaskManager.setHost(null);

        assertFalse(ActivityTaskManager.start(new Context(),
                new Intent().setClassName(PKG, DEBUG)));
    }

    @Test
    void unconfiguredManagerKeepsTheLaunchNoOp() {
        ActivityTaskManager.reset();

        assertFalse(ActivityTaskManager.start(new Context(),
                new Intent(Intent.ACTION_MAIN)));
    }

    @Test
    void finishIsForwardedToTheHost() {
        Activity activity = new Activity();

        activity.finish();

        assertSame(activity, host.finished.get(0));
        assertTrue(activity.isFinishing());
    }

    @Test
    void resolveActivityAnswersTheExplicitOrResolvedComponent() {
        Intent explicit = new Intent().setClassName(PKG, DEBUG);
        assertEquals(new ComponentName(PKG, DEBUG),
                explicit.resolveActivity(null));

        Intent implicit = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);
        assertEquals(new ComponentName(PKG, MAIN),
                implicit.resolveActivity(null));
    }

    /** Records the launches and finishes the framework hands to the host. */
    private static final class RecordingHost implements ActivityTaskManager.Host {
        private final List<Intent> started = new ArrayList<>();
        private final List<ResolvedActivity> targets = new ArrayList<>();
        private final List<Activity> finished = new ArrayList<>();

        @Override
        public void startActivity(Intent intent, ResolvedActivity activity) {
            started.add(intent);
            targets.add(activity);
        }

        @Override
        public void finishActivity(Activity activity) {
            finished.add(activity);
        }
    }

    /** Stand-in for a guest activity class named by an explicit intent. */
    public static final class DebugActivity extends Activity {
    }
}
