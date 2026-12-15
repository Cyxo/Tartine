package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Application;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.IBinder;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Same-process service creation, local binding and started/bound lifetime. */
class LocalServicesTest {

    private static final String PACKAGE = "com.example.app";

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @BeforeEach
    void configureDeclaredServices() {
        RecordingService.resetFixture();
        PackageConfig.install(PACKAGE, 36, 0);
        PackageConfig.installServices(Set.of(RecordingService.class.getName(),
                NullBindingService.class.getName()));
    }

    @AfterEach
    void resetServices() {
        LocalServices.reset();
        AppContext.reset();
        PackageConfig.reset();
    }

    @Test
    void contextWrapperBindsLocalBinderAndOrderlyUnbindDestroys() {
        Application application = new Application();
        AppContext.install(application);
        ContextWrapper context = new ContextWrapper(new Context());
        RecordingConnection connection = new RecordingConnection();
        Intent intent = serviceIntent(RecordingService.class);

        assertTrue(context.bindService(intent, connection,
                Context.BIND_AUTO_CREATE));

        assertNotNull(RecordingService.latest);
        assertTrue(connection.receivedExpectedBinder,
                "the local Binder object must arrive unchanged");
        assertSame(application, RecordingService.latest.getApplication());
        assertEquals(List.of("create", "bind", "connected"),
                RecordingService.events);

        context.unbindService(connection);

        assertEquals(List.of("create", "bind", "connected", "unbind",
                "destroy"), RecordingService.events);
        assertFalse(connection.disconnected,
                "ordinary unbind is not an unexpected disconnection");
        assertThrows(IllegalArgumentException.class,
                () -> context.unbindService(connection));
    }

    @Test
    void startedStateSurvivesLastUnbindUntilStopService() {
        Context context = new Context();
        Intent intent = serviceIntent(RecordingService.class);
        RecordingConnection connection = new RecordingConnection();
        assertTrue(context.bindService(intent, Context.BIND_AUTO_CREATE,
                Runnable::run, connection));

        ComponentName started = context.startService(intent);
        context.unbindService(connection);

        assertEquals(new ComponentName(PACKAGE,
                RecordingService.class.getName()), started);
        assertEquals(List.of("create", "bind", "connected", "start:1",
                "unbind"), RecordingService.events);
        assertTrue(context.stopService(intent));
        assertEquals("destroy", RecordingService.events.get(
                RecordingService.events.size() - 1));
        assertFalse(context.stopService(intent));
    }

    @Test
    void bindingDoesNotCreateWithoutAutoCreate() {
        Context context = new Context();
        RecordingConnection connection = new RecordingConnection();

        assertFalse(context.bindService(serviceIntent(RecordingService.class),
                0, Runnable::run, connection));

        assertNull(RecordingService.latest);
        assertTrue(RecordingService.events.isEmpty());
    }

    @Test
    void nullBinderUsesOptionalNullBindingCallback() {
        Context context = new Context();
        RecordingConnection connection = new RecordingConnection();

        assertTrue(context.bindService(serviceIntent(NullBindingService.class),
                Context.BIND_AUTO_CREATE, Runnable::run, connection));

        assertTrue(connection.nullBinding);
        assertFalse(connection.connected);
        context.unbindService(connection);
    }

    private static Intent serviceIntent(Class<? extends Service> type) {
        return new Intent().setComponent(new ComponentName(PACKAGE,
                type.getName()));
    }

    /** Records callbacks without imposing any guest-specific behavior. */
    private static final class RecordingConnection
            implements ServiceConnection {
        private boolean connected;
        private boolean disconnected;
        private boolean nullBinding;
        private boolean receivedExpectedBinder;

        @Override
        @SuppressWarnings("PMD.CompareObjectsWithEquals")
        public void onServiceConnected(ComponentName name, IBinder service) {
            connected = true;
            receivedExpectedBinder = service == RecordingService.latest.binder;
            RecordingService.events.add("connected");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            disconnected = true;
        }

        @Override
        public void onNullBinding(ComponentName name) {
            nullBinding = true;
        }
    }

    /** Local-binder service with an observable AOSP lifecycle. */
    public static class RecordingService extends Service {
        private static final List<String> events = new ArrayList<>();
        private static RecordingService latest;
        private final IBinder binder = new Binder();

        public RecordingService() {
        }

        private static void resetFixture() {
            events.clear();
            latest = null;
        }

        private static void recordCreation(RecordingService service) {
            latest = service;
        }

        @Override
        public void onCreate() {
            super.onCreate();
            recordCreation(this);
            events.add("create");
        }

        @Override
        public IBinder onBind(Intent intent) {
            events.add("bind");
            return binder;
        }

        @Override
        public boolean onUnbind(Intent intent) {
            events.add("unbind");
            return false;
        }

        @Override
        public int onStartCommand(Intent intent, int flags, int startId) {
            events.add("start:" + startId);
            return START_NOT_STICKY;
        }

        @Override
        public void onDestroy() {
            events.add("destroy");
            super.onDestroy();
        }
    }

    /** A service whose AOSP onBind legitimately returns null. */
    public static class NullBindingService extends Service {
        public NullBindingService() {
        }

        @Override
        public IBinder onBind(Intent intent) {
            return null;
        }
    }
}
