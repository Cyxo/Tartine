package android.content;

import android.app.Application;
import android.app.SharedPreferencesImpl;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.os.Vibrator;
import android.util.AttributeSet;
import android.view.Display;
import android.view.accessibility.AccessibilityManager;
import android.view.autofill.AutofillManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.IntConsumer;
import tartine.fw.ActivityTaskManager;
import tartine.fw.AppFiles;
import tartine.fw.LocalServices;
import tartine.fw.PackageConfig;
import tartine.fw.PermissionManager;

    public class Context {

    /** Desktop mapping: one stateless façade shared by every context. */
    private static final PackageManager PACKAGE_MANAGER = new PackageManager();

    /** In-process broadcast registrations (AOSP keeps them in the AMS). */
    private final List<ReceiverRegistration> mRegisteredReceivers =
            new CopyOnWriteArrayList<>();

    /** Sticky broadcasts keyed by action (AOSP keeps them in the AMS). */
    private final Map<String, Intent> mStickyBroadcasts =
            new ConcurrentHashMap<>();

    public static final String ACCESSIBILITY_SERVICE = "accessibility";
    public static final String ACCOUNT_SERVICE = "account";
    public static final String ACTIVITY_SERVICE = "activity";
    public static final String ADVANCED_PROTECTION_SERVICE = "advanced_protection";
    public static final String ALARM_SERVICE = "alarm";
    public static final String APPWIDGET_SERVICE = "appwidget";
    public static final String APP_FUNCTION_SERVICE = "app_function";
    public static final String APP_OPS_SERVICE = "appops";
    public static final String APP_SEARCH_SERVICE = "app_search";
    public static final String AUDIO_SERVICE = "audio";
    public static final String BATTERY_SERVICE = "batterymanager";
    public static final int BIND_ABOVE_CLIENT = 8;
    public static final int BIND_ADJUST_WITH_ACTIVITY = 128;
    public static final int BIND_ALLOW_ACTIVITY_STARTS = 512;
    public static final int BIND_ALLOW_OOM_MANAGEMENT = 16;
    public static final int BIND_AUTO_CREATE = 1;
    public static final int BIND_DEBUG_UNBIND = 2;
    public static final int BIND_EXTERNAL_SERVICE = -2147483648;
    public static final long BIND_EXTERNAL_SERVICE_LONG = 4611686018427387904L;
    public static final int BIND_IMPORTANT = 64;
    public static final int BIND_INCLUDE_CAPABILITIES = 4096;
    public static final int BIND_NOT_FOREGROUND = 4;
    public static final int BIND_NOT_PERCEPTIBLE = 256;
    public static final int BIND_PACKAGE_ISOLATED_PROCESS = 16384;
    public static final int BIND_SHARED_ISOLATED_PROCESS = 8192;
    public static final int BIND_WAIVE_PRIORITY = 32;
    public static final String BIOMETRIC_SERVICE = "biometric";
    public static final String BLOB_STORE_SERVICE = "blob_store";
    public static final String BLUETOOTH_SERVICE = "bluetooth";
    public static final String BUGREPORT_SERVICE = "bugreport";
    public static final String CAMERA_SERVICE = "camera";
    public static final String CAPTIONING_SERVICE = "captioning";
    public static final String CARRIER_CONFIG_SERVICE = "carrier_config";
    public static final String CLIPBOARD_SERVICE = "clipboard";
    public static final String COMPANION_DEVICE_SERVICE = "companiondevice";
    public static final String CONNECTIVITY_DIAGNOSTICS_SERVICE = "connectivity_diagnostics";
    public static final String CONNECTIVITY_SERVICE = "connectivity";
    public static final String CONSUMER_IR_SERVICE = "consumer_ir";
    public static final String CONTACT_KEYS_SERVICE = "contact_keys";
    public static final int CONTEXT_IGNORE_SECURITY = 2;
    public static final int CONTEXT_INCLUDE_CODE = 1;
    public static final int CONTEXT_RESTRICTED = 4;
    public static final String CREDENTIAL_SERVICE = "credential";
    public static final String CROSS_PROFILE_APPS_SERVICE = "crossprofileapps";
    public static final int DEVICE_ID_DEFAULT = 0;
    public static final int DEVICE_ID_INVALID = -1;
    public static final String DEVICE_LOCK_SERVICE = "device_lock";
    public static final String DEVICE_POLICY_SERVICE = "device_policy";
    public static final String DISPLAY_HASH_SERVICE = "display_hash";
    public static final String DISPLAY_SERVICE = "display";
    public static final String DOMAIN_VERIFICATION_SERVICE = "domain_verification";
    public static final String DOWNLOAD_SERVICE = "download";
    public static final String DROPBOX_SERVICE = "dropbox";
    public static final String EUICC_SERVICE = "euicc";
    public static final String FILE_INTEGRITY_SERVICE = "file_integrity";
    public static final String FINGERPRINT_SERVICE = "fingerprint";
    public static final String GAME_SERVICE = "game";
    public static final String GRAMMATICAL_INFLECTION_SERVICE = "grammatical_inflection";
    public static final String HARDWARE_PROPERTIES_SERVICE = "hardware_properties";
    public static final String HEALTHCONNECT_SERVICE = "healthconnect";
    public static final String INPUT_METHOD_SERVICE = "input_method";
    public static final String INPUT_SERVICE = "input";
    public static final String IPSEC_SERVICE = "ipsec";
    public static final String JOB_SCHEDULER_SERVICE = "jobscheduler";
    public static final String KEYGUARD_SERVICE = "keyguard";
    public static final String KEYSTORE_SERVICE = "keystore";
    public static final String LAUNCHER_APPS_SERVICE = "launcherapps";
    public static final String LAYOUT_INFLATER_SERVICE = "layout_inflater";
    public static final String LOCALE_SERVICE = "locale";
    public static final String LOCATION_SERVICE = "location";
    public static final String MEDIA_COMMUNICATION_SERVICE = "media_communication";
    public static final String MEDIA_METRICS_SERVICE = "media_metrics";
    public static final String MEDIA_PROJECTION_SERVICE = "media_projection";
    public static final String MEDIA_QUALITY_SERVICE = "media_quality";
    public static final String MEDIA_ROUTER_SERVICE = "media_router";
    public static final String MEDIA_SESSION_SERVICE = "media_session";
    public static final String MIDI_SERVICE = "midi";
    public static final int MODE_APPEND = 32768;
    public static final int MODE_ENABLE_WRITE_AHEAD_LOGGING = 8;
    public static final int MODE_MULTI_PROCESS = 4;
    public static final int MODE_NO_LOCALIZED_COLLATORS = 16;
    public static final int MODE_PRIVATE = 0;
    public static final int MODE_WORLD_READABLE = 1;
    public static final int MODE_WORLD_WRITEABLE = 2;
    public static final String NETWORK_STATS_SERVICE = "netstats";
    public static final String NFC_SERVICE = "nfc";
    public static final String NOTIFICATION_SERVICE = "notification";
    public static final String NSD_SERVICE = "servicediscovery";
    public static final String OVERLAY_SERVICE = "overlay";
    public static final String PEOPLE_SERVICE = "people";
    public static final String PERFORMANCE_HINT_SERVICE = "performance_hint";
    public static final String PERSISTENT_DATA_BLOCK_SERVICE = "persistent_data_block";
    public static final String POWER_SERVICE = "power";
    public static final String PRINT_SERVICE = "print";
    public static final String PROFILING_SERVICE = "profiling";
    public static final int RECEIVER_EXPORTED = 2;
    public static final int RECEIVER_NOT_EXPORTED = 4;
    public static final int RECEIVER_VISIBLE_TO_INSTANT_APPS = 1;
    public static final String RESTRICTIONS_SERVICE = "restrictions";
    public static final String ROLE_SERVICE = "role";
    public static final String SATELLITE_SERVICE = "satellite";
    public static final String SEARCH_SERVICE = "search";
    public static final String SECURITY_STATE_SERVICE = "security_state";
    public static final String SENSOR_SERVICE = "sensor";
    public static final String SHORTCUT_SERVICE = "shortcut";
    public static final String STATUS_BAR_SERVICE = "statusbar";
    public static final String STORAGE_SERVICE = "storage";
    public static final String STORAGE_STATS_SERVICE = "storagestats";
    public static final String SYSTEM_HEALTH_SERVICE = "systemhealth";
    public static final String TELECOM_SERVICE = "telecom";
    public static final String TELEPHONY_IMS_SERVICE = "telephony_ims";
    public static final String TELEPHONY_SERVICE = "phone";
    public static final String TELEPHONY_SUBSCRIPTION_SERVICE = "telephony_subscription_service";
    public static final String TETHERING_SERVICE = "tethering";
    public static final String TEXT_CLASSIFICATION_SERVICE = "textclassification";
    public static final String TEXT_SERVICES_MANAGER_SERVICE = "textservices";
    public static final String TV_AD_SERVICE = "tv_ad";
    public static final String TV_INPUT_SERVICE = "tv_input";
    public static final String TV_INTERACTIVE_APP_SERVICE = "tv_interactive_app";
    public static final String UI_MODE_SERVICE = "uimode";
    public static final String USAGE_STATS_SERVICE = "usagestats";
    public static final String USB_SERVICE = "usb";
    public static final String USER_SERVICE = "user";
    public static final String VIBRATOR_MANAGER_SERVICE = "vibrator_manager";
    public static final String VIBRATOR_SERVICE = "vibrator";
    public static final String VIRTUAL_DEVICE_SERVICE = "virtualdevice";
    public static final String VPN_MANAGEMENT_SERVICE = "vpn_management";
    public static final String WALLPAPER_SERVICE = "wallpaper";
    public static final String WIFI_AWARE_SERVICE = "wifiaware";
    public static final String WIFI_P2P_SERVICE = "wifip2p";
    public static final String WIFI_RTT_RANGING_SERVICE = "wifirtt";
    public static final String WIFI_SERVICE = "wifi";
    public static final String WINDOW_SERVICE = "window";

    // Host-side placeholder allocation: guest activities bottom out here
    // through Activity's no-op <init>; real android Context state (resource
    // refs, base context) arrives with the Framework-in-Java migration.
    public Context() {
    }

    public boolean bindIsolatedService(Intent arg0, Context.BindServiceFlags arg1, String arg2, Executor arg3, ServiceConnection arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindIsolatedService(Landroid/content/Intent;Landroid/content/Context$BindServiceFlags;Ljava/lang/String;Ljava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindIsolatedService(Intent arg0, int arg1, String arg2, Executor arg3, ServiceConnection arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindIsolatedService(Landroid/content/Intent;ILjava/lang/String;Ljava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindService(Intent arg0, Context.BindServiceFlags arg1, Executor arg2, ServiceConnection arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindService(Landroid/content/Intent;Landroid/content/Context$BindServiceFlags;Ljava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindService(Intent arg0, ServiceConnection arg1, Context.BindServiceFlags arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindService(Landroid/content/Intent;Landroid/content/ServiceConnection;Landroid/content/Context$BindServiceFlags;)Z");
    }

    /** AOSP ContextImpl.bindService: callbacks on the context main executor. */
    public boolean bindService(Intent arg0, ServiceConnection arg1, int arg2) {
        return LocalServices.bind(this, arg0, arg1, arg2, getMainExecutor());
    }

    /** AOSP ContextImpl.bindServiceCommon with an explicit callback executor. */
    public boolean bindService(Intent arg0, int arg1, Executor arg2, ServiceConnection arg3) {
        return LocalServices.bind(this, arg0, arg3, arg1, arg2);
    }

    public boolean bindServiceAsUser(Intent arg0, ServiceConnection arg1, Context.BindServiceFlags arg2, UserHandle arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindServiceAsUser(Landroid/content/Intent;Landroid/content/ServiceConnection;Landroid/content/Context$BindServiceFlags;Landroid/os/UserHandle;)Z");
    }

    public boolean bindServiceAsUser(Intent arg0, ServiceConnection arg1, int arg2, UserHandle arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->bindServiceAsUser(Landroid/content/Intent;Landroid/content/ServiceConnection;ILandroid/os/UserHandle;)Z");
    }

    public int checkCallingOrSelfPermission(String arg0) {
        return checkSelfPermission(arg0);
    }

    public int checkCallingOrSelfUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkCallingOrSelfUriPermission(Landroid/net/Uri;I)I");
    }

    public int[] checkCallingOrSelfUriPermissions(List<Uri> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkCallingOrSelfUriPermissions(Ljava/util/List;I)[I");
    }

    public int checkCallingPermission(String arg0) {
        return checkSelfPermission(arg0);
    }

    public int checkCallingUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkCallingUriPermission(Landroid/net/Uri;I)I");
    }

    public int[] checkCallingUriPermissions(List<Uri> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkCallingUriPermissions(Ljava/util/List;I)[I");
    }

    public int checkContentUriPermissionFull(Uri arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkContentUriPermissionFull(Landroid/net/Uri;III)I");
    }

    public int checkPermission(String arg0, int arg1, int arg2) {
        return checkSelfPermission(arg0);
    }

    public int checkSelfPermission(String arg0) {
        return PermissionManager.check(arg0);
    }

    public int checkUriPermission(Uri arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkUriPermission(Landroid/net/Uri;III)I");
    }

    public int checkUriPermission(Uri arg0, String arg1, String arg2, int arg3, int arg4, int arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkUriPermission(Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;III)I");
    }

    public int[] checkUriPermissions(List<Uri> arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->checkUriPermissions(Ljava/util/List;III)[I");
    }

    public void clearWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->clearWallpaper()V");
    }

    public Context createAttributionContext(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createAttributionContext(Ljava/lang/String;)Landroid/content/Context;");
    }

    /**
     * AOSP ContextImpl.createConfigurationContext: a context whose resources
     * carry the override configuration. The shell has one Resources per
     * context, so the override is applied to a fresh context's own
     * configuration (density and display metrics are inherited).
     */
    public Context createConfigurationContext(Configuration arg0) {
        if (arg0 == null) {
            throw new NullPointerException("overrideConfiguration");
        }
        // AOSP ContextImpl.createConfigurationContext merges the override into
        // a copy of the current configuration. Replacing it wholesale loses
        // the device fields (and lets an all-bits AppCompat override poison
        // the context with a bogus night mode).
        Configuration merged = new Configuration(getResources().getConfiguration());
        Configuration override = new Configuration(arg0);
        if (override.uiMode == -1) {
            override.uiMode = Configuration.UI_MODE_TYPE_UNDEFINED;
        }
        merged.updateFrom(override);
        Context context = new Context();
        context.getResources().updateConfiguration(merged,
                getResources().getDisplayMetrics());
        return context;
    }

    public Context createContext(ContextParams arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createContext(Landroid/content/ContextParams;)Landroid/content/Context;");
    }

    public Context createContextForSplit(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createContextForSplit(Ljava/lang/String;)Landroid/content/Context;");
    }

    public Context createDeviceContext(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createDeviceContext(I)Landroid/content/Context;");
    }

    public Context createDeviceProtectedStorageContext() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createDeviceProtectedStorageContext()Landroid/content/Context;");
    }

    public Context createDisplayContext(Display arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createDisplayContext(Landroid/view/Display;)Landroid/content/Context;");
    }

    public Context createPackageContext(String arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createPackageContext(Ljava/lang/String;I)Landroid/content/Context;");
    }

    public Context createWindowContext(Display arg0, int arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createWindowContext(Landroid/view/Display;ILandroid/os/Bundle;)Landroid/content/Context;");
    }

    public Context createWindowContext(int arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->createWindowContext(ILandroid/os/Bundle;)Landroid/content/Context;");
    }

    public String[] databaseList() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->databaseList()[Ljava/lang/String;");
    }

    public boolean deleteDatabase(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->deleteDatabase(Ljava/lang/String;)Z");
    }

    public boolean deleteFile(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->deleteFile(Ljava/lang/String;)Z");
    }

    public boolean deleteSharedPreferences(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->deleteSharedPreferences(Ljava/lang/String;)Z");
    }

    public void enforceCallingOrSelfPermission(String arg0, String arg1) {
        enforce(arg0, arg1);
    }

    public void enforceCallingOrSelfUriPermission(Uri arg0, int arg1, String arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->enforceCallingOrSelfUriPermission(Landroid/net/Uri;ILjava/lang/String;)V");
    }

    public void enforceCallingPermission(String arg0, String arg1) {
        enforce(arg0, arg1);
    }

    public void enforceCallingUriPermission(Uri arg0, int arg1, String arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->enforceCallingUriPermission(Landroid/net/Uri;ILjava/lang/String;)V");
    }

    public void enforcePermission(String arg0, int arg1, int arg2, String arg3) {
        enforce(arg0, arg3);
    }

    private void enforce(String permission, String message) {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException(message != null ? message
                    : "Permission Denial: " + permission);
        }
    }

    public void enforceUriPermission(Uri arg0, int arg1, int arg2, int arg3, String arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->enforceUriPermission(Landroid/net/Uri;IIILjava/lang/String;)V");
    }

    public void enforceUriPermission(Uri arg0, String arg1, String arg2, int arg3, int arg4, int arg5, String arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->enforceUriPermission(Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;IIILjava/lang/String;)V");
    }

    public String[] fileList() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->fileList()[Ljava/lang/String;");
    }

    public Context getApplicationContext() {
        // AOSP ContextImpl.getApplicationContext answers the process's
        // Application (LoadedApk.getApplication), not the ContextImpl itself.
        // The host installs it through tartine.fw.AppContext at launch; an
        // unattached shell context stays its own application root.
        Application app = tartine.fw.AppContext.application();
        return app != null ? app : this;
    }

    private ApplicationInfo mApplicationInfo;

    /**
     * AOSP ContextImpl.getApplicationInfo answers the installed app's
     * PackageParser data; the shell materialises it from the manifest values
     * the host installs through {@link PackageConfig}. Layout code reads
     * {@code targetSdkVersion} and the supports-RTL flag during measure, so
     * an unattached context must still answer a coherent object rather than
     * a gap.
     */
    public ApplicationInfo getApplicationInfo() {
        ApplicationInfo info = mApplicationInfo;
        if (info == null) {
            info = new ApplicationInfo();
            String configured = PackageConfig.packageName();
            info.packageName = configured.isEmpty()
                    ? getPackageName() : configured;
            info.name = info.packageName;
            info.targetSdkVersion = PackageConfig.targetSdkVersion();
            info.flags = PackageConfig.applicationFlags();
            info.sourceDir = PackageConfig.sourceDir();
            info.publicSourceDir = info.sourceDir;
            info.dataDir = PackageConfig.dataDir();
            mApplicationInfo = info;
        }
        return info;
    }

    public AssetManager getAssets() {
        return getResources().getAssets();
    }

    /** AOSP ContextImpl.getAttributionTag: none is set for the shell. */
    public String getAttributionTag() {
        return null;
    }

    /** AOSP ContextImpl.getAttributionSource: this package's identity. */
    public AttributionSource getAttributionSource() {
        return new AttributionSource.Builder(getPackageName())
                .setAttributionTag(getAttributionTag())
                .build();
    }

    /**
     * AOSP ContextImpl directory answers, as guest paths the sandbox maps
     * ({@code /data/data/<pkg>/...}). Returning guest paths rather than host
     * paths keeps every consumer inside the Vfs: a File built from one of
     * these resolves through the guest file bridge, never the raw host disk.
     */
    private File appPath(String... segments) {
        StringBuilder path = new StringBuilder("/data/data/");
        path.append(getPackageName());
        for (String segment : segments) {
            path.append('/').append(segment);
        }
        return new File(path.toString());
    }

    /** AOSP ContextImpl.getCacheDir: {@code /data/data/<pkg>/cache}. */
    public File getCacheDir() {
        return appPath("cache");
    }

    public ClassLoader getClassLoader() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getClassLoader()Ljava/lang/ClassLoader;");
    }

    public File getCodeCacheDir() {
        return appPath("code_cache");
    }

    public final int getColor(int arg0) {
        // AOSP Context.getColor: Resources.getColor(id, theme), so a themed
        // color reference resolves against this context's theme.
        return getResources().getColor(arg0, getTheme());
    }

    public final ColorStateList getColorStateList(int arg0) {
        return getResources().getColorStateList(arg0, getTheme());
    }

    public ContentResolver getContentResolver() {
        return new ContentResolver(this);
    }

    public File getDataDir() {
        return appPath();
    }

    public File getDatabasePath(String arg0) {
        return appPath("databases", arg0);
    }

    public int getDeviceId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getDeviceId()I");
    }

    /** AOSP ContextImpl.getDir: the {@code app_<name>} directory. */
    public File getDir(String arg0, int arg1) {
        return appPath("app_" + arg0);
    }

    public Display getDisplay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getDisplay()Landroid/view/Display;");
    }

    /**
     * AOSP {@code Context.getDrawable}: resolve through the context's
     * resources with its theme, so theme attributes inside the drawable
     * resolve against the same theme the view was inflated with.
     */
    public final Drawable getDrawable(int arg0) {
        return getResources().getDrawable(arg0, getTheme());
    }

    /** AOSP external cache: the shared card's per-package cache dir. */
    public File getExternalCacheDir() {
        return new File("/sdcard/Android/data/" + getPackageName() + "/cache");
    }

    public File[] getExternalCacheDirs() {
        return new File[] {getExternalCacheDir()};
    }

    /** AOSP external files: the shared card's per-package files dir. */
    public File getExternalFilesDir(String arg0) {
        String type = arg0 == null ? "" : "/" + arg0;
        return new File("/sdcard/Android/data/" + getPackageName() + "/files" + type);
    }

    public File[] getExternalFilesDirs(String arg0) {
        return new File[] {getExternalFilesDir(arg0)};
    }

    public File[] getExternalMediaDirs() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getExternalMediaDirs()[Ljava/io/File;");
    }

    public File getFileStreamPath(String arg0) {
        return appPath("files", arg0);
    }

    public File getFilesDir() {
        return appPath("files");
    }

    /**
     * AOSP ContextImpl.getMainExecutor: an executor on the process main
     * looper. Work posted from the main thread runs inline, matching the
     * framework's {@code HandlerExecutor}, so callback chains keep Android's
     * synchronous ordering.
     */
    public Executor getMainExecutor() {
        Looper main = getMainLooper();
        Handler handler = new Handler(main);
        return command -> {
            if (Looper.myLooper() == main) {
                command.run();
            } else {
                handler.post(command);
            }
        };
    }

    public Looper getMainLooper() {
        // AOSP ContextImpl.getMainLooper: the process main looper, which the
        // host prepares before guest launch.
        return Looper.getMainLooper();
    }

    public File getNoBackupFilesDir() {
        return appPath("no_backup");
    }

    public File getObbDir() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getObbDir()Ljava/io/File;");
    }

    public File[] getObbDirs() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getObbDirs()[Ljava/io/File;");
    }

    public String getOpPackageName() {
        return getPackageName();
    }

    public String getPackageCodePath() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getPackageCodePath()Ljava/lang/String;");
    }

    public PackageManager getPackageManager() {
        return PACKAGE_MANAGER;
    }

    public String getPackageName() {
        String name = PermissionManager.packageName();
        return name.isEmpty() ? "android" : name;
    }

    public String getPackageResourcePath() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getPackageResourcePath()Ljava/lang/String;");
    }

    public ContextParams getParams() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getParams()Landroid/content/ContextParams;");
    }

    /**
     * The device answers the per-process Resources held by ContextImpl
     * (seeded through ResourcesManager#getResources); the shell lazily owns
     * one Resources per context, carrying the configuration surface only —
     * assets/dimensions land with the resource pipeline.
     */
    private Resources mResources;

    public Resources getResources() {
        if (mResources == null) {
            mResources = new Resources();
        }
        return mResources;
    }

    /**
     * AOSP ContextImpl.getSharedPreferences: the per-file instance cached
     * for the package. {@code shared_prefs/<name>.xml} persists under the
     * app-data mount the host publishes through {@code AppFiles}.
     */
    public SharedPreferences getSharedPreferences(String arg0, int arg1) {
        return SharedPreferencesImpl.get(arg0);
    }

    public final String getString(int arg0) {
        return getResources().getString(arg0);
    }

    public final String getString(int arg0, Object[] arg1) {
        if (arg1 != null) {
            return String.format(getResources().getString(arg0), arg1);
        }
        return getResources().getString(arg0);
    }

    public final <T> T getSystemService(Class<T> arg0) {
        // AOSP frameworks-base core/java/android/content/Context.java
        // getSystemService(Class): map the class to its service name, then
        // route through the string-based lookup so subclass overrides win.
        String serviceName = getSystemServiceName(arg0);
        @SuppressWarnings("unchecked")
        T service = serviceName != null
                ? (T) getSystemService(serviceName)
                : null;
        return service;
    }

    /**
     * The shell answers a fixed service table: job scheduling, connectivity,
     * activity, user, notification, accessibility, autofill, clipboard and
     * layout inflation are live objects, everything else misses to null and
     * the consumer's next wall names the gap. A real per-process service
     * registry is future work once the shell needs more services.
     */
    public Object getSystemService(String name) {
        if (JOB_SCHEDULER_SERVICE.equals(name)) {
            return new android.app.job.JobScheduler();
        }
        if (CONNECTIVITY_SERVICE.equals(name)) {
            return new android.net.ConnectivityManager();
        }
        if (ACTIVITY_SERVICE.equals(name)) {
            return new android.app.ActivityManager();
        }
        if (NOTIFICATION_SERVICE.equals(name)) {
            return new android.app.NotificationManager();
        }
        if (USER_SERVICE.equals(name)) {
            return new android.os.UserManager(this);
        }
        if ("accessibility".equals(name)) {
            return new
                    AccessibilityManager();
        }
        if ("autofill".equals(name)) {
            return new AutofillManager();
        }
        if ("clipboard".equals(name)) {
            return new ClipboardManager(this);
        }
        if (LOCATION_SERVICE.equals(name)) {
            return new android.location.LocationManager();
        }
        if (AUDIO_SERVICE.equals(name)) {
            return new android.media.AudioManager();
        }
        if (POWER_SERVICE.equals(name)) {
            return new android.os.PowerManager();
        }
        if (VIBRATOR_SERVICE.equals(name)) {
            if (mVibrator == null) {
                mVibrator = new Vibrator();
            }
            return mVibrator;
        }
        if (INPUT_METHOD_SERVICE.equals(name)) {
            if (mInputMethodManager == null) {
                mInputMethodManager = new android.view.inputmethod.InputMethodManager();
            }
            return mInputMethodManager;
        }
        if (LAYOUT_INFLATER_SERVICE.equals(name)) {
            if (mLayoutInflater == null) {
                mLayoutInflater = new android.view.LayoutInflater(this);
            }
            return mLayoutInflater;
        }
        return null;
    }

    /**
     * AOSP {@code Context.getLayoutInflater()} delegates to
     * {@link #getSystemService(String)}; the virtual call is what lets a
     * {@code ContextThemeWrapper} (an Activity) hand out its themed clone,
     * carrying the AppCompat factory the fragment host expects. Answering
     * from a base-class cache here would bypass every override and hand
     * fragments a factory-less inflater.
     */
    public android.view.LayoutInflater getLayoutInflater() {
        return (android.view.LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
    }

    private android.view.LayoutInflater mLayoutInflater;
    private android.view.inputmethod.InputMethodManager mInputMethodManager;
    private Vibrator mVibrator;

    /**
     * AOSP frameworks-base core/java/android/content/Context.java#
     * getSystemServiceName delegates to SystemServiceRegistry's name
     * table; the shell carries only the subset the fixture requests, so
     * unknown classes answer null (AOSP returns null for unregistered
     * classes too).
     */
    public String getSystemServiceName(Class<?> serviceClass) {
        if (serviceClass == null) {
            return null;
        }
        if (serviceClass.getName().equals("android.view.LayoutInflater")) {
            return LAYOUT_INFLATER_SERVICE;
        }
        if (serviceClass.getName().equals(
                "android.view.autofill.AutofillManager")) {
            return "autofill";
        }
        if (serviceClass.getName().equals(
                "android.view.accessibility.AccessibilityManager")) {
            return "accessibility";
        }
        if (serviceClass.getName().equals(
                "android.view.inputmethod.InputMethodManager")) {
            return INPUT_METHOD_SERVICE;
        }
        if (serviceClass.getName().equals(
                "android.app.job.JobScheduler")) {
            return JOB_SCHEDULER_SERVICE;
        }
        if (serviceClass.getName().equals("android.os.UserManager")) {
            return USER_SERVICE;
        }
        if (serviceClass.getName().equals(
                "android.app.NotificationManager")) {
            return NOTIFICATION_SERVICE;
        }
        if (serviceClass.getName().equals(
                "android.content.ClipboardManager")
                || serviceClass.getName().equals(
                        "android.text.ClipboardManager")) {
            return CLIPBOARD_SERVICE;
        }
        if (serviceClass.getName().equals("android.app.ActivityManager")) {
            return ACTIVITY_SERVICE;
        }
        if (serviceClass.getName().equals("android.net.ConnectivityManager")) {
            return CONNECTIVITY_SERVICE;
        }
        if (serviceClass == Vibrator.class) {
            return VIBRATOR_SERVICE;
        }
        return null;
    }

    public final CharSequence getText(int arg0) {
        return getResources().getText(arg0);
    }

    public Resources.Theme getTheme() {
        if (mTheme == null) {
            mTheme = getResources().newTheme();
        }
        return mTheme;
    }

    private Resources.Theme mTheme;

    public Drawable getWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getWallpaper()Landroid/graphics/drawable/Drawable;");
    }

    public int getWallpaperDesiredMinimumHeight() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getWallpaperDesiredMinimumHeight()I");
    }

    public int getWallpaperDesiredMinimumWidth() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->getWallpaperDesiredMinimumWidth()I");
    }

    public void grantUriPermission(String arg0, Uri arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->grantUriPermission(Ljava/lang/String;Landroid/net/Uri;I)V");
    }

    /**
     * AOSP Context.isDeviceProtectedStorage: the shell has one credential-
     * protected data dir, so a context is never device-protected. WorkManager
     * probes this to choose a data path; answering false keeps it on the
     * normal app dir.
     */
    public boolean isDeviceProtectedStorage() {
        return false;
    }

    public boolean isRestricted() {
        // AOSP Context.isRestricted: a plain Context is unrestricted; only
        // a restricted ContextImpl profile reports true.
        return false;
    }

    public boolean isUiContext() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->isUiContext()Z");
    }

    public boolean moveDatabaseFrom(Context arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->moveDatabaseFrom(Landroid/content/Context;Ljava/lang/String;)Z");
    }

    public boolean moveSharedPreferencesFrom(Context arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->moveSharedPreferencesFrom(Landroid/content/Context;Ljava/lang/String;)Z");
    }

    public final TypedArray obtainStyledAttributes(AttributeSet arg0, int[] arg1) {
        return getTheme().obtainStyledAttributes(arg0, arg1, 0, 0);
    }

    public final TypedArray obtainStyledAttributes(AttributeSet arg0, int[] arg1, int arg2, int arg3) {
        return getTheme().obtainStyledAttributes(arg0, arg1, arg2, arg3);
    }

    public final TypedArray obtainStyledAttributes(int arg0, int[] arg1) {
        return getTheme().obtainStyledAttributes(arg0, arg1);
    }

    public final TypedArray obtainStyledAttributes(int[] arg0) {
        return getTheme().obtainStyledAttributes(arg0);
    }

    /**
     * AOSP ContextImpl.openFileInput: {@code files/<name>} inside the app
     * data mount. The framework opens the host-mapped file directly; guest
     * code calling through this API gets the same Vfs-backed file as the
     * guest File bridge would.
     */
    public FileInputStream openFileInput(String arg0)
            throws FileNotFoundException {
        return new FileInputStream(appFile(arg0).toFile());
    }

    /** AOSP ContextImpl.openFileOutput, honoring {@link #MODE_APPEND}. */
    public FileOutputStream openFileOutput(String arg0, int arg1)
            throws FileNotFoundException {
        java.nio.file.Path file = appFile(arg0);
        try {
            java.nio.file.Files.createDirectories(file.getParent());
        } catch (IOException e) {
            throw new FileNotFoundException(file.toString());
        }
        return new FileOutputStream(file.toFile(), (arg1 & MODE_APPEND) != 0);
    }

    /** AOSP ContextImpl.makeFilename: no path separators in a file name. */
    private java.nio.file.Path appFile(String name)
            throws FileNotFoundException {
        if (name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
            throw new IllegalArgumentException(
                    "File " + name + " contains a path separator");
        }
        java.nio.file.Path dir = AppFiles.dataDir();
        if (dir == null) {
            throw new FileNotFoundException(name);
        }
        return dir.resolve("files").resolve(name);
    }

    public SQLiteDatabase openOrCreateDatabase(String arg0, int arg1, SQLiteDatabase.CursorFactory arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->openOrCreateDatabase(Ljava/lang/String;ILandroid/database/sqlite/SQLiteDatabase$CursorFactory;)Landroid/database/sqlite/SQLiteDatabase;");
    }

    public SQLiteDatabase openOrCreateDatabase(String arg0, int arg1, SQLiteDatabase.CursorFactory arg2, DatabaseErrorHandler arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->openOrCreateDatabase(Ljava/lang/String;ILandroid/database/sqlite/SQLiteDatabase$CursorFactory;Landroid/database/DatabaseErrorHandler;)Landroid/database/sqlite/SQLiteDatabase;");
    }

    public Drawable peekWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->peekWallpaper()Landroid/graphics/drawable/Drawable;");
    }

    public void registerComponentCallbacks(ComponentCallbacks arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->registerComponentCallbacks(Landroid/content/ComponentCallbacks;)V");
    }

    public void registerDeviceIdChangeListener(Executor arg0, IntConsumer arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->registerDeviceIdChangeListener(Ljava/util/concurrent/Executor;Ljava/util/function/IntConsumer;)V");
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1) {
        return registerReceiver(arg0, arg1, null, null, 0);
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, int arg2) {
        return registerReceiver(arg0, arg1, null, null, arg2);
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, String arg2, Handler arg3) {
        return registerReceiver(arg0, arg1, arg2, arg3, 0);
    }

    /**
     * AOSP ContextImpl.registerReceiverInternal: stores the registration and
     * returns the first matching sticky broadcast, or null. System broadcasts
     * are not produced on the desktop, but in-process sendBroadcast calls
     * reach these registrations.
     */
    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, String arg2, Handler arg3, int arg4) {
        if (arg0 == null) {
            throw new IllegalArgumentException("Receiver must not be null");
        }
        if (arg1 == null) {
            throw new IllegalArgumentException("Filter must not be null");
        }
        mRegisteredReceivers.add(new ReceiverRegistration(
                arg0, arg1, arg2, arg3, arg4));
        for (Intent sticky : mStickyBroadcasts.values()) {
            if (matchesFilter(arg1, sticky)) {
                return new Intent(sticky);
            }
        }
        return null;
    }

    public void removeStickyBroadcast(Intent arg0) {
        if (arg0 != null && arg0.getAction() != null) {
            mStickyBroadcasts.remove(arg0.getAction());
        }
    }

    public void removeStickyBroadcastAsUser(Intent arg0, UserHandle arg1) {
        removeStickyBroadcast(arg0);
    }

    public void revokeSelfPermissionOnKill(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->revokeSelfPermissionOnKill(Ljava/lang/String;)V");
    }

    public void revokeSelfPermissionsOnKill(Collection<String> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->revokeSelfPermissionsOnKill(Ljava/util/Collection;)V");
    }

    public void revokeUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->revokeUriPermission(Landroid/net/Uri;I)V");
    }

    public void revokeUriPermission(String arg0, Uri arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->revokeUriPermission(Ljava/lang/String;Landroid/net/Uri;I)V");
    }

    public void sendBroadcast(Intent arg0) {
        sendBroadcast(arg0, null, null);
    }

    public void sendBroadcast(Intent arg0, String arg1) {
        sendBroadcast(arg0, arg1, null);
    }

    public void sendBroadcast(Intent arg0, String arg1, Bundle arg2) {
        deliverBroadcast(arg0, arg1, null);
    }

    public void sendBroadcastAsUser(Intent arg0, UserHandle arg1) {
        sendBroadcast(arg0);
    }

    public void sendBroadcastAsUser(Intent arg0, UserHandle arg1, String arg2) {
        sendBroadcast(arg0, arg2);
    }

    public void sendBroadcastWithMultiplePermissions(Intent arg0, String[] arg1) {
        deliverBroadcast(arg0, null, arg1);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1) {
        sendOrderedBroadcast(arg0, arg1, null, null, 0, null, null);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, BroadcastReceiver arg2, Handler arg3, int arg4, String arg5, Bundle arg6) {
        deliverOrderedBroadcast(arg0, arg1, null, arg2, arg3, arg4, arg5, arg6);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, Bundle arg2) {
        sendOrderedBroadcast(arg0, arg1, null, null, 0, null, arg2);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, Bundle arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        deliverOrderedBroadcast(arg0, arg1, null, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, String arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        deliverOrderedBroadcast(arg0, arg1, null, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendOrderedBroadcastAsUser(Intent arg0, UserHandle arg1, String arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        deliverOrderedBroadcast(arg0, arg2, null, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendStickyBroadcast(Intent arg0) {
        sendStickyBroadcast(arg0, null);
    }

    public void sendStickyBroadcast(Intent arg0, Bundle arg1) {
        if (arg0 == null || arg0.getAction() == null) {
            throw new IllegalArgumentException(
                    "Sticky broadcast requires an intent with an action");
        }
        mStickyBroadcasts.put(arg0.getAction(), new Intent(arg0));
        deliverBroadcast(arg0, null, null);
    }

    public void sendStickyBroadcastAsUser(Intent arg0, UserHandle arg1) {
        sendStickyBroadcast(arg0);
    }

    public void sendStickyOrderedBroadcast(Intent arg0, BroadcastReceiver arg1, Handler arg2, int arg3, String arg4, Bundle arg5) {
        if (arg0 == null || arg0.getAction() == null) {
            throw new IllegalArgumentException(
                    "Sticky broadcast requires an intent with an action");
        }
        mStickyBroadcasts.put(arg0.getAction(), new Intent(arg0));
        deliverOrderedBroadcast(arg0, null, null, arg1, arg2, arg3, arg4, arg5);
    }

    public void sendStickyOrderedBroadcastAsUser(Intent arg0, UserHandle arg1, BroadcastReceiver arg2, Handler arg3, int arg4, String arg5, Bundle arg6) {
        sendStickyOrderedBroadcast(arg0, arg2, arg3, arg4, arg5, arg6);
    }

    public void setTheme(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->setTheme(I)V");
    }

    public void setWallpaper(Bitmap arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->setWallpaper(Landroid/graphics/Bitmap;)V");
    }

    public void setWallpaper(InputStream arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->setWallpaper(Ljava/io/InputStream;)V");
    }

    public void startActivities(Intent[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startActivities([Landroid/content/Intent;)V");
    }

    public void startActivities(Intent[] arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startActivities([Landroid/content/Intent;Landroid/os/Bundle;)V");
    }

    /**
     * AOSP {@code Context#startActivity}: hands the intent to the
     * ActivityTaskManager to resolve and launch. The desktop shell runs one
     * app in a single window, so the manager only honours same-app targets
     * (see tartine.fw.ActivityTaskManager); unmatched or external intents
     * remain a logged no-op, as before.
     */
    public void startActivity(Intent arg0) {
        ActivityTaskManager.start(this, arg0);
    }

    /** AOSP {@code Context#startActivity(Intent, Bundle)}: options ignored. */
    public void startActivity(Intent arg0, Bundle arg1) {
        ActivityTaskManager.start(this, arg0);
    }

    public ComponentName startForegroundService(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startForegroundService(Landroid/content/Intent;)Landroid/content/ComponentName;");
    }

    public boolean startInstrumentation(ComponentName arg0, String arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startInstrumentation(Landroid/content/ComponentName;Ljava/lang/String;Landroid/os/Bundle;)Z");
    }

    public void startIntentSender(IntentSender arg0, Intent arg1, int arg2, int arg3, int arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startIntentSender(Landroid/content/IntentSender;Landroid/content/Intent;III)V");
    }

    public void startIntentSender(IntentSender arg0, Intent arg1, int arg2, int arg3, int arg4, Bundle arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->startIntentSender(Landroid/content/IntentSender;Landroid/content/Intent;IIILandroid/os/Bundle;)V");
    }

    /** Starts a declared same-process service and delivers onStartCommand. */
    public ComponentName startService(Intent arg0) {
        return LocalServices.start(arg0);
    }

    /** Stops started state, retaining the service while clients are bound. */
    public boolean stopService(Intent arg0) {
        return LocalServices.stop(arg0);
    }

    /** Removes this context's registration and updates service lifetime. */
    public void unbindService(ServiceConnection arg0) {
        LocalServices.unbind(this, arg0);
    }

    public void unregisterComponentCallbacks(ComponentCallbacks arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->unregisterComponentCallbacks(Landroid/content/ComponentCallbacks;)V");
    }

    public void unregisterDeviceIdChangeListener(IntConsumer arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->unregisterDeviceIdChangeListener(Ljava/util/function/IntConsumer;)V");
    }

    public void unregisterReceiver(BroadcastReceiver arg0) {
        boolean removed = false;
        for (ReceiverRegistration registration : mRegisteredReceivers) {
            if (registration.receiver == arg0) {
                removed |= mRegisteredReceivers.remove(registration);
            }
        }
        if (!removed) {
            throw new IllegalArgumentException(
                    "Receiver not registered: " + arg0);
        }
    }

    public void updateServiceGroup(ServiceConnection arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context;->updateServiceGroup(Landroid/content/ServiceConnection;II)V");
    }

    /** Whether an intent matches a registered filter (AOSP IntentFilter.match). */
    private boolean matchesFilter(IntentFilter filter, Intent intent) {
        return filter.match(intent.getAction(), intent.getType(),
                intent.getScheme(), intent.getData(), intent.getCategories(),
                null) >= 0;
    }

    /**
     * AOSP broadcast permission checks: the registration's permission gates
     * senders, and sendBroadcast's permission gates receivers. All receivers
     * live in this app, so one self-permission check covers both sides.
     */
    private boolean canReceive(ReceiverRegistration registration,
            String receiverPermission, String[] receiverPermissions) {
        if (registration.broadcastPermission != null
                && checkSelfPermission(registration.broadcastPermission)
                        != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (receiverPermission != null
                && checkSelfPermission(receiverPermission)
                        != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (receiverPermissions != null && receiverPermissions.length > 0) {
            for (String permission : receiverPermissions) {
                if (permission == null || checkSelfPermission(permission)
                        == PackageManager.PERMISSION_GRANTED) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    /** AOSP unordered broadcast dispatch to every matching registration. */
    private void deliverBroadcast(Intent intent, String receiverPermission,
            String[] receiverPermissions) {
        if (intent == null) {
            throw new IllegalArgumentException("Intent must not be null");
        }
        for (ReceiverRegistration registration : mRegisteredReceivers) {
            if (matchesFilter(registration.filter, intent)
                    && canReceive(registration, receiverPermission,
                            receiverPermissions)) {
                dispatchReceiver(registration, intent);
            }
        }
    }

    /** AOSP PostRunnable equivalent: honour the registration's scheduler. */
    private void dispatchReceiver(ReceiverRegistration registration,
            Intent intent) {
        Runnable delivery = () -> registration.receiver.onReceive(this, intent);
        if (registration.scheduler != null) {
            registration.scheduler.post(delivery);
        } else {
            delivery.run();
        }
    }

    /**
     * AOSP ordered broadcast: highest-priority registrations first, each sees
     * the shared pending result, abort stops the chain, and the result
     * receiver runs last with the accumulated result.
     */
    private void deliverOrderedBroadcast(Intent intent, String receiverPermission,
            String[] receiverPermissions, BroadcastReceiver resultReceiver,
            Handler scheduler, int initialCode, String initialData,
            Bundle initialExtras) {
        if (intent == null) {
            throw new IllegalArgumentException("Intent must not be null");
        }
        List<ReceiverRegistration> matches = new ArrayList<>();
        for (ReceiverRegistration registration : mRegisteredReceivers) {
            if (matchesFilter(registration.filter, intent)
                    && canReceive(registration, receiverPermission,
                            receiverPermissions)) {
                matches.add(registration);
            }
        }
        matches.sort(Comparator.comparingInt(
                (ReceiverRegistration registration)
                        -> registration.filter.getPriority()).reversed());
        BroadcastReceiver.PendingResult result =
                new BroadcastReceiver.PendingResult();
        result.mResultCode = initialCode;
        result.mResultData = initialData;
        result.mResultExtras = initialExtras;
        result.mOrderedHint = true;
        for (ReceiverRegistration registration : matches) {
            if (result.mAbortBroadcast) {
                break;
            }
            registration.receiver.setPendingResult(result);
            try {
                registration.receiver.onReceive(this, intent);
            } finally {
                registration.receiver.setPendingResult(null);
            }
        }
        if (resultReceiver != null && !result.mAbortBroadcast) {
            resultReceiver.setPendingResult(result);
            Runnable delivery = () -> {
                try {
                    resultReceiver.onReceive(this, intent);
                } finally {
                    resultReceiver.setPendingResult(null);
                }
            };
            if (scheduler != null) {
                scheduler.post(delivery);
            } else {
                delivery.run();
            }
        }
    }

    /** One context-registered receiver and the filter it registered with. */
    private static final class ReceiverRegistration {
        final BroadcastReceiver receiver;
        final IntentFilter filter;
        final String broadcastPermission;
        final Handler scheduler;
        final int flags;

        ReceiverRegistration(BroadcastReceiver receiver, IntentFilter filter,
                String broadcastPermission, Handler scheduler, int flags) {
            this.receiver = receiver;
            this.filter = filter;
            this.broadcastPermission = broadcastPermission;
            this.scheduler = scheduler;
            this.flags = flags;
        }
    }

        public static class BindServiceFlags {

        public static Context.BindServiceFlags of(long arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Context$BindServiceFlags;->of(J)Landroid/content/Context$BindServiceFlags;");
        }
        }
    }
