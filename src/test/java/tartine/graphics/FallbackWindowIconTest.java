package tartine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pins the bundled fallback artwork: it loads from the runtime classpath and
 * produces the same 16/32/48 straight-alpha RGBA window icons as the app-icon
 * path.
 */
class FallbackWindowIconTest {

    @Test
    void loadsBundledArtworkAtWindowSizes() throws IOException {
        List<WindowIcon> icons = FallbackWindowIcon.load();

        assertEquals(List.of(16, 32, 48),
                icons.stream().map(WindowIcon::width).toList());
        for (WindowIcon icon : icons) {
            assertEquals(icon.width(), icon.height());
            assertEquals(icon.width() * icon.height() * 4,
                    icon.rgba().length);
        }
    }

    @Test
    void preservesTheArtworkAlpha() throws IOException {
        WindowIcon icon = FallbackWindowIcon.load().get(2);
        int centre = (icon.height() / 2 * icon.width() + icon.width() / 2) * 4;

        assertEquals((byte) 0xFF, icon.rgba()[centre + 3]);
        assertEquals((byte) 0, icon.rgba()[3], "corner stays transparent");
    }

    @Test
    void resourceIsBundled() {
        assertNotNull(FallbackWindowIcon.class.getResource(
                FallbackWindowIcon.RESOURCE));
    }

    @Test
    void nonEmptyArtworkReachesEverySize() throws IOException {
        for (WindowIcon icon : FallbackWindowIcon.load()) {
            int opaque = 0;
            for (int pixel = 0; pixel < icon.width() * icon.height(); pixel++) {
                if (icon.rgba()[pixel * 4 + 3] != 0) {
                    opaque++;
                }
            }
            assertTrue(opaque > 0,
                    icon.width() + "x" + icon.height() + " icon is blank");
        }
    }
}
