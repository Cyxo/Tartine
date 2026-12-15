package tartine.fw;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Same-process services declared by the launched app. This is the local half
 * of AOSP's ActivityManager/ActivityThread service protocol: one Service
 * instance per explicit component, local Binder objects passed unchanged,
 * started state kept independently of client bindings, and destruction only
 * when neither remains. External and implicit services are not resolved.
 */
public final class LocalServices {

    private static final Logger log = Logger.getLogger(
            LocalServices.class.getName());
    private static final Object LOCK = new Object();
    private static final Map<ComponentName, RunningService> RUNNING =
            new LinkedHashMap<>();
    private static final Map<Context, Map<ServiceConnection, Binding>> CLIENTS =
            new IdentityHashMap<>();

    private LocalServices() {
    }

    /** AOSP ContextImpl.bindServiceCommon for a local explicit service. */
    public static boolean bind(Context caller, Intent intent,
            ServiceConnection connection, int flags, Executor executor) {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(executor, "executor");
        ComponentName component = resolve(intent);
        if (component == null) {
            return false;
        }
        synchronized (LOCK) {
            Map<ServiceConnection, Binding> bindings = CLIENTS.computeIfAbsent(
                    caller, key -> new IdentityHashMap<>());
            if (bindings.containsKey(connection)) {
                throw new IllegalArgumentException(
                        "ServiceConnection already registered: " + connection);
            }
            RunningService running = RUNNING.get(component);
            if (running == null) {
                if ((flags & Context.BIND_AUTO_CREATE) == 0) {
                    return false;
                }
                running = create(component);
                if (running == null) {
                    return false;
                }
            }
            IntentKey key = new IntentKey(new Intent(intent));
            BindRecord record = running.bindings.get(key);
            if (record == null) {
                record = new BindRecord(new Intent(intent),
                        running.service.onBind(intent));
                running.bindings.put(key, record);
            }
            Binding binding = new Binding(running, record);
            record.clients++;
            bindings.put(connection, binding);
            ComponentName connected = component;
            IBinder binder = record.binder;
            executor.execute(() -> {
                if (binder == null) {
                    connection.onNullBinding(connected);
                } else {
                    connection.onServiceConnected(connected, binder);
                }
            });
            return true;
        }
    }

    /** AOSP ContextImpl.unbindService: unknown connections are an error. */
    public static void unbind(Context caller, ServiceConnection connection) {
        synchronized (LOCK) {
            Map<ServiceConnection, Binding> bindings = CLIENTS.get(caller);
            Binding binding = bindings == null ? null
                    : bindings.remove(connection);
            if (binding == null) {
                throw new IllegalArgumentException(
                        "ServiceConnection not registered: " + connection);
            }
            if (bindings.isEmpty()) {
                CLIENTS.remove(caller);
            }
            RunningService running = binding.running;
            BindRecord record = binding.record;
            record.clients--;
            if (record.clients == 0) {
                running.bindings.remove(new IntentKey(record.intent));
                running.service.onUnbind(record.intent);
            }
            destroyIfIdle(running);
        }
    }

    /** Starts (or reuses) an explicitly addressed declared service. */
    public static ComponentName start(Intent intent) {
        ComponentName component = resolve(intent);
        if (component == null) {
            return null;
        }
        synchronized (LOCK) {
            RunningService running = RUNNING.get(component);
            if (running == null) {
                running = create(component);
                if (running == null) {
                    return null;
                }
            }
            running.started = true;
            running.startId++;
            running.service.onStartCommand(intent, 0, running.startId);
            return component;
        }
    }

    /** Stops started state; live bindings keep the service instance alive. */
    public static boolean stop(Intent intent) {
        ComponentName component = resolve(intent);
        if (component == null) {
            return false;
        }
        synchronized (LOCK) {
            RunningService running = RUNNING.get(component);
            if (running == null) {
                return false;
            }
            stop(running, -1);
            return true;
        }
    }

    /** Service.stopSelfResult's id-scoped stop against the local registry. */
    public static boolean stopSelf(Service service, int startId) {
        synchronized (LOCK) {
            for (RunningService running : RUNNING.values()) {
                if (running.service == service) {
                    return stop(running, startId);
                }
            }
            return false;
        }
    }

    /** Process teardown: destroy services before their guest loader closes. */
    public static void reset() {
        List<RunningService> services;
        synchronized (LOCK) {
            services = new ArrayList<>(RUNNING.values());
            RUNNING.clear();
            CLIENTS.clear();
        }
        for (RunningService running : services) {
            try {
                running.service.onDestroy();
            } catch (RuntimeException | Error e) {
                log.log(Level.WARNING, "services: destroy failed for "
                        + running.component.flattenToShortString(), e);
            }
        }
    }

    private static boolean stop(RunningService running, int startId) {
        if (startId >= 0 && startId != running.startId) {
            return false;
        }
        boolean wasStarted = running.started;
        running.started = false;
        destroyIfIdle(running);
        return wasStarted;
    }

    private static void destroyIfIdle(RunningService running) {
        if (running.started || !running.bindings.isEmpty()) {
            return;
        }
        RUNNING.remove(running.component);
        running.service.onDestroy();
    }

    private static RunningService create(ComponentName component) {
        ClassLoader loader = GuestLoaders.get();
        if (loader == null) {
            loader = LocalServices.class.getClassLoader();
        }
        try {
            Service service = (Service) loader.loadClass(
                    component.getClassName()).getDeclaredConstructor()
                    .newInstance();
            service.attachBaseContext(new Context());
            RunningService running = new RunningService(component, service);
            RUNNING.put(component, running);
            try {
                service.onCreate();
                return running;
            } catch (RuntimeException | Error e) {
                RUNNING.remove(component);
                throw e;
            }
        } catch (ReflectiveOperationException | ClassCastException
                | LinkageError e) {
            log.log(Level.WARNING, "services: cannot create "
                    + component.flattenToShortString(), e);
            return null;
        }
    }

    private static ComponentName resolve(Intent intent) {
        if (intent == null) {
            return null;
        }
        ComponentName component = intent.getComponent();
        if (component == null
                || !component.getPackageName().equals(
                        PackageConfig.packageName())
                || !PackageConfig.hasService(component.getClassName())) {
            return null;
        }
        return component;
    }

    /** Intent.filterEquals key: extras do not split an AOSP bind record. */
    private record IntentKey(Intent intent) {
        @Override
        public boolean equals(Object other) {
            return other instanceof IntentKey key
                    && intent.filterEquals(key.intent);
        }

        @Override
        public int hashCode() {
            return intent.filterHashCode();
        }
    }

    private static final class BindRecord {
        private final Intent intent;
        private final IBinder binder;
        private int clients;

        BindRecord(Intent bindIntent, IBinder serviceBinder) {
            intent = bindIntent;
            binder = serviceBinder;
        }
    }

    private static final class Binding {
        private final RunningService running;
        private final BindRecord record;

        Binding(RunningService boundService, BindRecord bindRecord) {
            running = boundService;
            record = bindRecord;
        }
    }

    private static final class RunningService {
        private final ComponentName component;
        private final Service service;
        private final Map<IntentKey, BindRecord> bindings =
                new LinkedHashMap<>();
        private boolean started;
        private int startId;

        RunningService(ComponentName serviceComponent, Service instance) {
            component = serviceComponent;
            service = instance;
        }
    }
}
