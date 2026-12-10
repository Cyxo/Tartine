package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

/**
 * AOSP parity for the frame-time field Compose reads reflectively. Source:
 * aosp-mirror/platform_frameworks_base core/java/android/view/Choreographer.java
 * ({@code mLastFrameTimeNanos}, assigned in doFrame before callbacks run).
 */
class ChoreographerTest {

    @Test
    void pumpRecordsTheFrameTimeForReflectiveReaders() throws Exception {
        Choreographer choreographer = Choreographer.getInstance();
        long[] seen = {0};
        choreographer.postFrameCallback(nanos -> seen[0] = nanos);

        long frameTimeNanos = 1_234_567_890L;
        assertEquals(1, Choreographer.pumpFrameCallbacks(frameTimeNanos));
        assertEquals(frameTimeNanos, seen[0]);

        Field field = Choreographer.class.getDeclaredField("mLastFrameTimeNanos");
        field.setAccessible(true);
        assertEquals(frameTimeNanos, field.getLong(choreographer));
    }
}
