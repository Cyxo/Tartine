package android.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.os.Looper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Context main-looper executor and its ContextWrapper delegation. */
class ContextMainExecutorTest {

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void mainThreadWorkRunsInline() {
        Executor executor = new Context().getMainExecutor();
        List<String> events = new ArrayList<>();

        executor.execute(() -> events.add("ran"));

        assertEquals(List.of("ran"), events);
    }

    @Test
    void contextWrapperDelegatesToItsBase() {
        Executor marker = command -> {
        };
        Context base = new Context() {
            @Override
            public Executor getMainExecutor() {
                return marker;
            }
        };
        ContextWrapper wrapper = new ContextWrapper();
        wrapper.attachBaseContext(base);

        assertNotSame(base, wrapper);
        assertSame(marker, wrapper.getMainExecutor());
    }
}
