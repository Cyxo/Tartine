package tartine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Console install-bar formatting and disable switch pins. */
class ConsoleInstallProgressTest {

    @Test
    void disabledBarWritesNothing() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ConsoleInstallProgress bar = new ConsoleInstallProgress(
                new PrintStream(bytes, true, StandardCharsets.UTF_8), false);
        bar.start("com.example.app", 100);
        bar.update(50, 100);
        bar.finish(true);
        assertEquals(0, bytes.size());
    }

    @Test
    void enabledBarStaysOnOneLineUntilFinish() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ConsoleInstallProgress bar = new ConsoleInstallProgress(
                new PrintStream(bytes, true, StandardCharsets.UTF_8), true);
        bar.start("com.example.app", 100);
        bar.update(25, 100);
        bar.update(26, 100);
        String partial = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(partial.contains("Installing com.example.app"));
        assertTrue(partial.contains("25/100"));
        assertTrue(partial.contains("\r"));
        assertTrue(!partial.contains("\n"));

        bar.finish(true);
        String done = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(done.contains("100/100"));
        assertTrue(done.endsWith("\n"));
    }
}
