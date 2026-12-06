package android.content;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.view.Display;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.IntConsumer;

    public class ContextWrapper extends Context {

    /** AOSP ContextWrapper: the package-visible base (file line 78). */
    Context mBase;

    /** AOSP ContextWrapper ctor (lines 95-96). */
    public ContextWrapper(Context arg0) {
        mBase = arg0;
    }

    /** AOSP ContextWrapper.attachBaseContext (lines 106-111). */
    protected void attachBaseContext(Context arg0) {
        if (mBase != null) {
            throw new IllegalStateException("Base context already set");
        }
        mBase = arg0;
    }

    /** AOSP ContextWrapper.getBaseContext (line 116-118). */
    public Context getBaseContext() {
        return mBase;
    }

    public boolean bindIsolatedService(Intent arg0, int arg1, String arg2, Executor arg3, ServiceConnection arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindIsolatedService(Landroid/content/Intent;ILjava/lang/String;Ljava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindService(Intent arg0, Context.BindServiceFlags arg1, Executor arg2, ServiceConnection arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindService(Landroid/content/Intent;Landroid/content/Context$BindServiceFlags;Ljava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindService(Intent arg0, ServiceConnection arg1, Context.BindServiceFlags arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindService(Landroid/content/Intent;Landroid/content/ServiceConnection;Landroid/content/Context$BindServiceFlags;)Z");
    }

    public boolean bindService(Intent arg0, ServiceConnection arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindService(Landroid/content/Intent;Landroid/content/ServiceConnection;I)Z");
    }

    public boolean bindService(Intent arg0, int arg1, Executor arg2, ServiceConnection arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindService(Landroid/content/Intent;ILjava/util/concurrent/Executor;Landroid/content/ServiceConnection;)Z");
    }

    public boolean bindServiceAsUser(Intent arg0, ServiceConnection arg1, Context.BindServiceFlags arg2, UserHandle arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindServiceAsUser(Landroid/content/Intent;Landroid/content/ServiceConnection;Landroid/content/Context$BindServiceFlags;Landroid/os/UserHandle;)Z");
    }

    public boolean bindServiceAsUser(Intent arg0, ServiceConnection arg1, int arg2, UserHandle arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->bindServiceAsUser(Landroid/content/Intent;Landroid/content/ServiceConnection;ILandroid/os/UserHandle;)Z");
    }

    public int checkCallingOrSelfPermission(String arg0) {
        return mBase == null ? super.checkCallingOrSelfPermission(arg0)
                : mBase.checkCallingOrSelfPermission(arg0);
    }

    public int checkCallingOrSelfUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkCallingOrSelfUriPermission(Landroid/net/Uri;I)I");
    }

    public int[] checkCallingOrSelfUriPermissions(List<Uri> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkCallingOrSelfUriPermissions(Ljava/util/List;I)[I");
    }

    public int checkCallingPermission(String arg0) {
        return mBase == null ? super.checkCallingPermission(arg0)
                : mBase.checkCallingPermission(arg0);
    }

    public int checkCallingUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkCallingUriPermission(Landroid/net/Uri;I)I");
    }

    public int[] checkCallingUriPermissions(List<Uri> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkCallingUriPermissions(Ljava/util/List;I)[I");
    }

    public int checkContentUriPermissionFull(Uri arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkContentUriPermissionFull(Landroid/net/Uri;III)I");
    }

    public int checkPermission(String arg0, int arg1, int arg2) {
        return mBase == null ? super.checkPermission(arg0, arg1, arg2)
                : mBase.checkPermission(arg0, arg1, arg2);
    }

    public int checkSelfPermission(String arg0) {
        return mBase == null ? super.checkSelfPermission(arg0)
                : mBase.checkSelfPermission(arg0);
    }

    public int checkUriPermission(Uri arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkUriPermission(Landroid/net/Uri;III)I");
    }

    public int checkUriPermission(Uri arg0, String arg1, String arg2, int arg3, int arg4, int arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkUriPermission(Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;III)I");
    }

    public int[] checkUriPermissions(List<Uri> arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->checkUriPermissions(Ljava/util/List;III)[I");
    }

    public void clearWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->clearWallpaper()V");
    }

    public Context createAttributionContext(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createAttributionContext(Ljava/lang/String;)Landroid/content/Context;");
    }

    public Context createConfigurationContext(Configuration arg0) {
        // AOSP ContextWrapper delegates to the base; a base-less wrapper is
        // its own root, like the other context methods on the shell.
        return mBase == null ? super.createConfigurationContext(arg0)
                : mBase.createConfigurationContext(arg0);
    }

    public Context createContext(ContextParams arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createContext(Landroid/content/ContextParams;)Landroid/content/Context;");
    }

    public Context createContextForSplit(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createContextForSplit(Ljava/lang/String;)Landroid/content/Context;");
    }

    public Context createDeviceContext(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createDeviceContext(I)Landroid/content/Context;");
    }

    public Context createDeviceProtectedStorageContext() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createDeviceProtectedStorageContext()Landroid/content/Context;");
    }

    public Context createDisplayContext(Display arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createDisplayContext(Landroid/view/Display;)Landroid/content/Context;");
    }

    public Context createPackageContext(String arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createPackageContext(Ljava/lang/String;I)Landroid/content/Context;");
    }

    public Context createWindowContext(Display arg0, int arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createWindowContext(Landroid/view/Display;ILandroid/os/Bundle;)Landroid/content/Context;");
    }

    public Context createWindowContext(int arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->createWindowContext(ILandroid/os/Bundle;)Landroid/content/Context;");
    }

    public String[] databaseList() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->databaseList()[Ljava/lang/String;");
    }

    public boolean deleteDatabase(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->deleteDatabase(Ljava/lang/String;)Z");
    }

    public boolean deleteFile(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->deleteFile(Ljava/lang/String;)Z");
    }

    public boolean deleteSharedPreferences(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->deleteSharedPreferences(Ljava/lang/String;)Z");
    }

    public void enforceCallingOrSelfPermission(String arg0, String arg1) {
        if (mBase == null) {
            super.enforceCallingOrSelfPermission(arg0, arg1);
        } else {
            mBase.enforceCallingOrSelfPermission(arg0, arg1);
        }
    }

    public void enforceCallingOrSelfUriPermission(Uri arg0, int arg1, String arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->enforceCallingOrSelfUriPermission(Landroid/net/Uri;ILjava/lang/String;)V");
    }

    public void enforceCallingPermission(String arg0, String arg1) {
        if (mBase == null) {
            super.enforceCallingPermission(arg0, arg1);
        } else {
            mBase.enforceCallingPermission(arg0, arg1);
        }
    }

    public void enforceCallingUriPermission(Uri arg0, int arg1, String arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->enforceCallingUriPermission(Landroid/net/Uri;ILjava/lang/String;)V");
    }

    public void enforcePermission(String arg0, int arg1, int arg2, String arg3) {
        if (mBase == null) {
            super.enforcePermission(arg0, arg1, arg2, arg3);
        } else {
            mBase.enforcePermission(arg0, arg1, arg2, arg3);
        }
    }

    public void enforceUriPermission(Uri arg0, int arg1, int arg2, int arg3, String arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->enforceUriPermission(Landroid/net/Uri;IIILjava/lang/String;)V");
    }

    public void enforceUriPermission(Uri arg0, String arg1, String arg2, int arg3, int arg4, int arg5, String arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->enforceUriPermission(Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;IIILjava/lang/String;)V");
    }

    public String[] fileList() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->fileList()[Ljava/lang/String;");
    }

    public Context getApplicationContext() {
        // AOSP frameworks-base core/java/android/content/ContextWrapper.java:
        // getApplicationContext delegates to the base context; the shell
        // context is its own root, so a null base answers super
        // (which returns itself here).
        if (mBase != null) {
            return mBase.getApplicationContext();
        }
        return super.getApplicationContext();
    }

    public ApplicationInfo getApplicationInfo() {
        return mBase == null ? super.getApplicationInfo()
                : mBase.getApplicationInfo();
    }

    public AssetManager getAssets() {
        if (mBase != null) {
            return mBase.getAssets();
        }
        return super.getAssets();
    }

    public String getAttributionTag() {
        return mBase == null ? super.getAttributionTag()
                : mBase.getAttributionTag();
    }

    public AttributionSource getAttributionSource() {
        return mBase == null ? super.getAttributionSource()
                : mBase.getAttributionSource();
    }

    public File getCacheDir() {
        return mBase == null ? super.getCacheDir() : mBase.getCacheDir();
    }

    public ClassLoader getClassLoader() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getClassLoader()Ljava/lang/ClassLoader;");
    }

    public File getCodeCacheDir() {
        return mBase == null ? super.getCodeCacheDir() : mBase.getCodeCacheDir();
    }

    public ContentResolver getContentResolver() {
        if (mBase != null) {
            return mBase.getContentResolver();
        }
        return new ContentResolver(this);
    }

    public File getDataDir() {
        return mBase == null ? super.getDataDir() : mBase.getDataDir();
    }

    public File getDatabasePath(String arg0) {
        return mBase == null ? super.getDatabasePath(arg0) : mBase.getDatabasePath(arg0);
    }

    public int getDeviceId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getDeviceId()I");
    }

    public File getDir(String arg0, int arg1) {
        return mBase == null ? super.getDir(arg0, arg1) : mBase.getDir(arg0, arg1);
    }

    public Display getDisplay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getDisplay()Landroid/view/Display;");
    }

    public File getExternalCacheDir() {
        return mBase == null ? super.getExternalCacheDir() : mBase.getExternalCacheDir();
    }

    public File[] getExternalCacheDirs() {
        return mBase == null ? super.getExternalCacheDirs() : mBase.getExternalCacheDirs();
    }

    public File getExternalFilesDir(String arg0) {
        return mBase == null ? super.getExternalFilesDir(arg0) : mBase.getExternalFilesDir(arg0);
    }

    public File[] getExternalFilesDirs(String arg0) {
        return mBase == null ? super.getExternalFilesDirs(arg0) : mBase.getExternalFilesDirs(arg0);
    }

    public File[] getExternalMediaDirs() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getExternalMediaDirs()[Ljava/io/File;");
    }

    public File getFileStreamPath(String arg0) {
        return mBase == null ? super.getFileStreamPath(arg0) : mBase.getFileStreamPath(arg0);
    }

    public File getFilesDir() {
        return mBase == null ? super.getFilesDir() : mBase.getFilesDir();
    }

    public Executor getMainExecutor() {
        // AOSP ContextWrapper.getMainExecutor: delegate to the base context.
        return mBase == null ? super.getMainExecutor() : mBase.getMainExecutor();
    }

    public Looper getMainLooper() {
        // AOSP ContextWrapper.getMainLooper: delegate to the base context.
        return mBase == null ? super.getMainLooper() : mBase.getMainLooper();
    }

    public File getNoBackupFilesDir() {
        return mBase == null ? super.getNoBackupFilesDir() : mBase.getNoBackupFilesDir();
    }

    public File getObbDir() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getObbDir()Ljava/io/File;");
    }

    public File[] getObbDirs() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getObbDirs()[Ljava/io/File;");
    }

    public String getOpPackageName() {
        return mBase == null ? super.getOpPackageName()
                : mBase.getOpPackageName();
    }

    public String getPackageCodePath() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getPackageCodePath()Ljava/lang/String;");
    }

    public PackageManager getPackageManager() {
        return mBase == null ? super.getPackageManager()
                : mBase.getPackageManager();
    }

    public String getPackageName() {
        return mBase == null ? super.getPackageName() : mBase.getPackageName();
    }

    public String getPackageResourcePath() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getPackageResourcePath()Ljava/lang/String;");
    }

    public ContextParams getParams() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getParams()Landroid/content/ContextParams;");
    }

    /**
     * AOSP ContextWrapper.getResources (lines 126-128) delegates to the
     * base; the shell deviates when a wrapper is its own context root —
     * shell-owned activities run without attachBaseContext (no
     * ActivityThread attach), so an unattached wrapper answers its own
     * Context.getResources() instead of NPE-ing on the null base (context
     * flows back for real once the launch pipeline fills attach()).
     */
    public Resources getResources() {
        if (mBase != null) {
            return mBase.getResources();
        }
        return super.getResources();
    }

    public SharedPreferences getSharedPreferences(String arg0, int arg1) {
        return mBase == null ? super.getSharedPreferences(arg0, arg1)
                : mBase.getSharedPreferences(arg0, arg1);
    }

    public Object getSystemService(String arg0) {
        // AOSP frameworks-base core/java/android/content/ContextWrapper.java:
        // getSystemService delegates to the base context; the shell
        // context is its own root, so a null base answers super
        // (matching the getResources() shape above).
        if (mBase != null) {
            return mBase.getSystemService(arg0);
        }
        return super.getSystemService(arg0);
    }

    public String getSystemServiceName(Class<?> arg0) {
        // AOSP frameworks-base core/java/android/content/ContextWrapper.java:
        // getSystemServiceName delegates to the base context; the shell
        // context is its own root, so a null base answers super
        // (matching the getResources() shape above).
        if (mBase != null) {
            return mBase.getSystemServiceName(arg0);
        }
        return super.getSystemServiceName(arg0);
    }

    public Resources.Theme getTheme() {
        // AOSP ContextWrapper.getTheme: delegates to mBase.getTheme(); a
        // root wrapper lazily owns one Theme per context.
        if (mBase != null) {
            return mBase.getTheme();
        }
        if (mTheme == null) {
            mTheme = getResources().newTheme();
        }
        return mTheme;
    }

    private Resources.Theme mTheme;

    public Drawable getWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getWallpaper()Landroid/graphics/drawable/Drawable;");
    }

    public int getWallpaperDesiredMinimumHeight() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getWallpaperDesiredMinimumHeight()I");
    }

    public int getWallpaperDesiredMinimumWidth() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->getWallpaperDesiredMinimumWidth()I");
    }

    public void grantUriPermission(String arg0, Uri arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->grantUriPermission(Ljava/lang/String;Landroid/net/Uri;I)V");
    }

    public boolean isDeviceProtectedStorage() {
        // AOSP ContextWrapper: delegate to the base context; a root wrapper
        // has one credential-protected data dir, so it is never device-
        // protected (WorkManager's data-path probe).
        return mBase == null ? super.isDeviceProtectedStorage()
                : mBase.isDeviceProtectedStorage();
    }

    public boolean isRestricted() {
        // AOSP ContextWrapper: delegate to the base context.
        return mBase == null ? super.isRestricted() : mBase.isRestricted();
    }

    public boolean isUiContext() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->isUiContext()Z");
    }

    public boolean moveDatabaseFrom(Context arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->moveDatabaseFrom(Landroid/content/Context;Ljava/lang/String;)Z");
    }

    public boolean moveSharedPreferencesFrom(Context arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->moveSharedPreferencesFrom(Landroid/content/Context;Ljava/lang/String;)Z");
    }

    public FileInputStream openFileInput(String arg0)
            throws java.io.FileNotFoundException {
        return mBase == null ? super.openFileInput(arg0)
                : mBase.openFileInput(arg0);
    }

    public FileOutputStream openFileOutput(String arg0, int arg1)
            throws java.io.FileNotFoundException {
        return mBase == null ? super.openFileOutput(arg0, arg1)
                : mBase.openFileOutput(arg0, arg1);
    }

    public SQLiteDatabase openOrCreateDatabase(String arg0, int arg1, SQLiteDatabase.CursorFactory arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->openOrCreateDatabase(Ljava/lang/String;ILandroid/database/sqlite/SQLiteDatabase$CursorFactory;)Landroid/database/sqlite/SQLiteDatabase;");
    }

    public SQLiteDatabase openOrCreateDatabase(String arg0, int arg1, SQLiteDatabase.CursorFactory arg2, DatabaseErrorHandler arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->openOrCreateDatabase(Ljava/lang/String;ILandroid/database/sqlite/SQLiteDatabase$CursorFactory;Landroid/database/DatabaseErrorHandler;)Landroid/database/sqlite/SQLiteDatabase;");
    }

    public Drawable peekWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->peekWallpaper()Landroid/graphics/drawable/Drawable;");
    }

    public void registerComponentCallbacks(ComponentCallbacks arg0) {
        // AOSP ContextWrapper.registerComponentCallbacks: delegates to
        // mBase.registerComponentCallbacks. No component lifecycle runs
        // headless, so callbacks never fire — the shell drops the
        // registration (a no-op, matching AOSP's headless behavior).
    }

    public void registerDeviceIdChangeListener(Executor arg0, IntConsumer arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->registerDeviceIdChangeListener(Ljava/util/concurrent/Executor;Ljava/util/function/IntConsumer;)V");
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1) {
        return mBase.registerReceiver(arg0, arg1);
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, int arg2) {
        return mBase.registerReceiver(arg0, arg1, arg2);
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, String arg2, Handler arg3) {
        return mBase.registerReceiver(arg0, arg1, arg2, arg3);
    }

    public Intent registerReceiver(BroadcastReceiver arg0, IntentFilter arg1, String arg2, Handler arg3, int arg4) {
        return mBase.registerReceiver(arg0, arg1, arg2, arg3, arg4);
    }

    public void removeStickyBroadcast(Intent arg0) {
        mBase.removeStickyBroadcast(arg0);
    }

    public void removeStickyBroadcastAsUser(Intent arg0, UserHandle arg1) {
        mBase.removeStickyBroadcastAsUser(arg0, arg1);
    }

    public void revokeSelfPermissionsOnKill(Collection<String> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->revokeSelfPermissionsOnKill(Ljava/util/Collection;)V");
    }

    public void revokeUriPermission(Uri arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->revokeUriPermission(Landroid/net/Uri;I)V");
    }

    public void revokeUriPermission(String arg0, Uri arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->revokeUriPermission(Ljava/lang/String;Landroid/net/Uri;I)V");
    }

    public void sendBroadcast(Intent arg0) {
        mBase.sendBroadcast(arg0);
    }

    public void sendBroadcast(Intent arg0, String arg1) {
        mBase.sendBroadcast(arg0, arg1);
    }

    public void sendBroadcast(Intent arg0, String arg1, Bundle arg2) {
        mBase.sendBroadcast(arg0, arg1, arg2);
    }

    public void sendBroadcastAsUser(Intent arg0, UserHandle arg1) {
        mBase.sendBroadcastAsUser(arg0, arg1);
    }

    public void sendBroadcastAsUser(Intent arg0, UserHandle arg1, String arg2) {
        mBase.sendBroadcastAsUser(arg0, arg1, arg2);
    }

    @Override
    public void sendBroadcastWithMultiplePermissions(Intent arg0, String[] arg1) {
        mBase.sendBroadcastWithMultiplePermissions(arg0, arg1);
    }

    public void sendOrderedBroadcast(Intent arg0, int arg1, String arg2, String arg3, BroadcastReceiver arg4, Handler arg5, String arg6, Bundle arg7, Bundle arg8) {
        mBase.sendOrderedBroadcast(arg0, arg3, arg2, arg4, arg5, 0, arg6, arg7);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1) {
        mBase.sendOrderedBroadcast(arg0, arg1);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, BroadcastReceiver arg2, Handler arg3, int arg4, String arg5, Bundle arg6) {
        mBase.sendOrderedBroadcast(arg0, arg1, arg2, arg3, arg4, arg5, arg6);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, Bundle arg2) {
        mBase.sendOrderedBroadcast(arg0, arg1, arg2);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, Bundle arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        mBase.sendOrderedBroadcast(arg0, arg1, arg2, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendOrderedBroadcast(Intent arg0, String arg1, String arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        mBase.sendOrderedBroadcast(arg0, arg1, arg2, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendOrderedBroadcastAsUser(Intent arg0, UserHandle arg1, String arg2, BroadcastReceiver arg3, Handler arg4, int arg5, String arg6, Bundle arg7) {
        mBase.sendOrderedBroadcastAsUser(arg0, arg1, arg2, arg3, arg4, arg5, arg6, arg7);
    }

    public void sendStickyBroadcast(Intent arg0) {
        mBase.sendStickyBroadcast(arg0);
    }

    public void sendStickyBroadcast(Intent arg0, Bundle arg1) {
        mBase.sendStickyBroadcast(arg0, arg1);
    }

    public void sendStickyBroadcastAsUser(Intent arg0, UserHandle arg1) {
        mBase.sendStickyBroadcastAsUser(arg0, arg1);
    }

    public void sendStickyOrderedBroadcast(Intent arg0, BroadcastReceiver arg1, Handler arg2, int arg3, String arg4, Bundle arg5) {
        mBase.sendStickyOrderedBroadcast(arg0, arg1, arg2, arg3, arg4, arg5);
    }

    public void sendStickyOrderedBroadcastAsUser(Intent arg0, UserHandle arg1, BroadcastReceiver arg2, Handler arg3, int arg4, String arg5, Bundle arg6) {
        mBase.sendStickyOrderedBroadcastAsUser(arg0, arg1, arg2, arg3, arg4, arg5, arg6);
    }

    public void setTheme(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->setTheme(I)V");
    }

    public void setWallpaper(Bitmap arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->setWallpaper(Landroid/graphics/Bitmap;)V");
    }

    public void setWallpaper(InputStream arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->setWallpaper(Ljava/io/InputStream;)V");
    }

    public void startActivities(Intent[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startActivities([Landroid/content/Intent;)V");
    }

    public void startActivities(Intent[] arg0, Bundle arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startActivities([Landroid/content/Intent;Landroid/os/Bundle;)V");
    }

    /**
     * AOSP ContextWrapper.startActivity delegates to the base context (else
     * the wrapper's own {@code Context.startActivity}, which resolves the
     * intent through {@code tartine.fw.ActivityTaskManager}).
     */
    public void startActivity(Intent arg0) {
        if (mBase != null) {
            mBase.startActivity(arg0);
        } else {
            super.startActivity(arg0);
        }
    }

    /** AOSP ContextWrapper.startActivity(Intent, Bundle): same delegation. */
    public void startActivity(Intent arg0, Bundle arg1) {
        if (mBase != null) {
            mBase.startActivity(arg0, arg1);
        } else {
            super.startActivity(arg0, arg1);
        }
    }

    public ComponentName startForegroundService(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startForegroundService(Landroid/content/Intent;)Landroid/content/ComponentName;");
    }

    public boolean startInstrumentation(ComponentName arg0, String arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startInstrumentation(Landroid/content/ComponentName;Ljava/lang/String;Landroid/os/Bundle;)Z");
    }

    public void startIntentSender(IntentSender arg0, Intent arg1, int arg2, int arg3, int arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startIntentSender(Landroid/content/IntentSender;Landroid/content/Intent;III)V");
    }

    public void startIntentSender(IntentSender arg0, Intent arg1, int arg2, int arg3, int arg4, Bundle arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startIntentSender(Landroid/content/IntentSender;Landroid/content/Intent;IIILandroid/os/Bundle;)V");
    }

    public ComponentName startService(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;");
    }

    public boolean stopService(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->stopService(Landroid/content/Intent;)Z");
    }

    public void unbindService(ServiceConnection arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->unbindService(Landroid/content/ServiceConnection;)V");
    }

    public void unregisterComponentCallbacks(ComponentCallbacks arg0) {
        // AOSP ContextWrapper.unregisterComponentCallbacks: delegates to
        // mBase.unregisterComponentCallbacks. Nothing was registered, so
        // nothing to remove (matches the interpreter's no-op builtin).
    }

    public void unregisterDeviceIdChangeListener(IntConsumer arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->unregisterDeviceIdChangeListener(Ljava/util/function/IntConsumer;)V");
    }

    public void unregisterReceiver(BroadcastReceiver arg0) {
        mBase.unregisterReceiver(arg0);
    }

    public void updateServiceGroup(ServiceConnection arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContextWrapper;->updateServiceGroup(Landroid/content/ServiceConnection;II)V");
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public ContextWrapper() {
        }
    }
