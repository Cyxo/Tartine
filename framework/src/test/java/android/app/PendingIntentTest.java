package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.PermissionManager;

/** In-process PendingIntent identity, flags and dispatch. */
class PendingIntentTest {
    private static final String PKG = "com.example.app";

    private Context context;

    @BeforeEach
    void setUp() {
        PermissionManager.configure(PKG, List.of(), 36, null);
        PendingIntent.resetForTests();
        context = new Context();
    }

    @AfterEach
    void tearDown() {
        PendingIntent.resetForTests();
        PermissionManager.reset();
    }

    @Test
    void broadcastIdentityFollowsTheFilterFields() {
        Intent first = new Intent("com.example.PING").putExtra("v", "old");

        PendingIntent a = PendingIntent.getBroadcast(context, 7, first, 0);
        PendingIntent b = PendingIntent.getBroadcast(context, 7,
                new Intent("com.example.PING").putExtra("v", "new"), 0);

        assertSame(a, b, "same operation returns the same record");
        assertEquals(PKG, a.getCreatorPackage());
        assertEquals(PKG, a.getTargetPackage());
        assertTrue(a.isBroadcast());
        assertFalse(a.isActivity());
        assertFalse(a.isService());
        assertFalse(a.isForegroundService());
        assertFalse(a.isImmutable());
        assertNull(PendingIntent.getBroadcast(context, 7,
                new Intent("com.example.OTHER"), PendingIntent.FLAG_NO_CREATE));
    }

    @Test
    void updateCurrentReplacesTheStoredExtras()
            throws PendingIntent.CanceledException {
        PendingIntent intent = PendingIntent.getBroadcast(context, 1,
                new Intent("com.example.PING").putExtra("v", "old"), 0);

        PendingIntent updated = PendingIntent.getBroadcast(context, 1,
                new Intent("com.example.PING").putExtra("v", "new"),
                PendingIntent.FLAG_UPDATE_CURRENT);

        assertSame(intent, updated);
        List<String> seen = new ArrayList<>();
        register(seen);
        intent.send();
        assertEquals(List.of("new"), seen);
    }

    @Test
    void cancelCurrentRetiresThePreviousRecord() {
        PendingIntent old = PendingIntent.getBroadcast(context, 2,
                new Intent("com.example.PING"), 0);
        PendingIntent replacement = PendingIntent.getBroadcast(context, 2,
                new Intent("com.example.PING"),
                PendingIntent.FLAG_CANCEL_CURRENT);

        assertNotSame(old, replacement);
        assertThrows(PendingIntent.CanceledException.class, old::send);
        assertSame(replacement, PendingIntent.getBroadcast(context, 2,
                new Intent("com.example.PING"), PendingIntent.FLAG_NO_CREATE));
    }

    @Test
    void sendMergesTheFillInIntentAndDispatchesInProcess()
            throws PendingIntent.CanceledException {
        PendingIntent intent = PendingIntent.getBroadcast(context, 3,
                new Intent("com.example.PING")
                        .putExtra("base", "B")
                        .putExtra("local", "kept"),
                PendingIntent.FLAG_IMMUTABLE);
        List<Intent> seen = new ArrayList<>();
        context.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context receiverContext, Intent broadcast) {
                seen.add(broadcast);
            }
        }, new IntentFilter("com.example.PING"));

        intent.send(context, 0, new Intent()
                .putExtra("remote", "added")
                .putExtra("local", "ignored"));

        assertEquals(1, seen.size());
        Intent delivered = seen.get(0);
        assertEquals("com.example.PING", delivered.getAction());
        assertEquals("B", delivered.getExtras().getString("base"));
        assertEquals("added", delivered.getExtras().getString("remote"));
        assertEquals("kept", delivered.getExtras().getString("local"));
        assertTrue(intent.isImmutable());
    }

    @Test
    void oneShotIsCanceledAfterItsFirstSend()
            throws PendingIntent.CanceledException {
        PendingIntent intent = PendingIntent.getBroadcast(context, 4,
                new Intent("com.example.PING"), PendingIntent.FLAG_ONE_SHOT);
        register(new ArrayList<>());

        intent.send();

        assertThrows(PendingIntent.CanceledException.class, intent::send);
    }

    @Test
    void activityRecordsLaunchEveryIntentInOrder()
            throws PendingIntent.CanceledException {
        RecordingContext recorder = new RecordingContext();
        PendingIntent intent = PendingIntent.getActivities(recorder, 5,
                new Intent[] {
                    new Intent("com.example.FIRST"),
                    new Intent("com.example.SECOND")
                }, 0);

        intent.send();

        assertTrue(intent.isActivity());
        assertEquals(2, recorder.started.size());
        assertEquals("com.example.FIRST", recorder.started.get(0).getAction());
        assertEquals("com.example.SECOND", recorder.started.get(1).getAction());
    }

    private void register(List<String> seen) {
        context.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context receiverContext, Intent intent) {
                seen.add(intent.getExtras() == null ? ""
                        : intent.getExtras().getString("v", ""));
            }
        }, new IntentFilter("com.example.PING"));
    }

    /** A Context that records the activity launches it receives. */
    private static final class RecordingContext extends Context {
        private final List<Intent> started = new ArrayList<>();

        @Override
        public void startActivity(Intent arg0) {
            started.add(arg0);
        }

        @Override
        public void startActivity(Intent arg0, android.os.Bundle arg1) {
            started.add(arg0);
        }
    }
}
