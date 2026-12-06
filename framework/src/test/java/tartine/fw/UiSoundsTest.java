package tartine.fw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** PCM rendering behind the desktop UI sound effects. */
class UiSoundsTest {

    @Test
    void clickRendersShortDecayingCue() {
        byte[] pcm = UiSounds.render(0);

        // 35 ms at 22050 Hz, 16-bit mono.
        assertEquals(22050 * 35 / 1000 * 2, pcm.length);
        assertTrue(peak(pcm, 0, 100) > 0, "the attack is audible");
        assertTrue(peak(pcm, pcm.length - 200, pcm.length)
                < peak(pcm, 0, 200), "the tail decays");
    }

    @Test
    void differentEffectsHaveDifferentCues() {
        assertNotEquals(UiSounds.render(0).length, UiSounds.render(17).length,
                "a text key is shorter than a click");
        assertEquals(0, UiSounds.render(-1).length,
                "unknown effects stay silent");
        assertEquals(0, UiSounds.render(999).length);
    }

    private static int peak(byte[] pcm, int from, int to) {
        int peak = 0;
        for (int i = Math.max(0, from); i + 1 < Math.min(to, pcm.length);
                i += 2) {
            short sample = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak;
    }
}
