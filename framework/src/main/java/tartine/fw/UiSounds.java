package tartine.fw;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Desktop UI sound effects behind {@code View.playSoundEffect}.
 *
 * <p>Android plays these from the system UI sound pack through the audio
 * service. The desktop shell has no Android sound pack, so it synthesizes the
 * equivalent short PCM cues and plays them on the host's default audio output
 * through {@code javax.sound.sampled}. Playback is asynchronous (AOSP never
 * blocks the UI thread on a sound effect), single-threaded so cues do not
 * overlap, and silently disables itself when the host has no audio device -
 * the click itself is never affected.
 */
public final class UiSounds {
    private static final Logger LOG = Logger.getLogger(UiSounds.class.getName());

    /** AOSP SoundEffectConstants ids the shell renders. */
    private static final int CLICK = 0;
    private static final int NAVIGATION_LEFT = 1;
    private static final int NAVIGATION_UP = 2;
    private static final int NAVIGATION_RIGHT = 3;
    private static final int NAVIGATION_DOWN = 4;
    private static final int NAVIGATION_REPEAT_LEFT = 5;
    private static final int NAVIGATION_REPEAT_UP = 6;
    private static final int NAVIGATION_REPEAT_RIGHT = 7;
    private static final int NAVIGATION_REPEAT_DOWN = 8;
    private static final int FOCUS = 9;
    private static final int ENTER = 10;
    private static final int EXIT = 11;
    private static final int TOGGLE_ON = 12;
    private static final int TOGGLE_OFF = 13;
    private static final int DOUBLE_CLICK = 16;
    private static final int TEXT_KEY = 17;
    private static final int RETURN = 18;
    private static final int BACKSPACE = 19;
    private static final int DELETE = 20;

    private static final int SAMPLE_RATE = 22050;
    private static final AudioFormat FORMAT =
            new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private static final ExecutorService PLAYER =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "tartine-ui-sounds");
                thread.setDaemon(true);
                return thread;
            });

    private static SourceDataLine line;
    private static boolean unavailable;

    private UiSounds() {
    }

    /** Plays one AOSP {@code SoundEffectConstants} cue, or ignores it. */
    public static void play(int effect) {
        if (unavailable) {
            return;
        }
        final byte[] pcm = render(effect);
        if (pcm.length == 0) {
            return;
        }
        PLAYER.execute(() -> write(pcm));
    }

    private static void write(byte[] pcm) {
        if (unavailable) {
            return;
        }
        try {
            if (line == null) {
                line = AudioSystem.getSourceDataLine(FORMAT);
                line.open(FORMAT, SAMPLE_RATE / 2);
                line.start();
            }
            line.write(pcm, 0, pcm.length);
        } catch (LineUnavailableException | IllegalArgumentException
                | SecurityException e) {
            unavailable = true;
            LOG.log(Level.INFO, "ui sounds: no host audio output", e);
        }
    }

    /**
     * Renders a cue as 16-bit mono PCM. A short percussive burst with an
     * exponential decay: pitch and length distinguish the effect families,
     * like the distinct samples in Android's UI sound pack.
     */
    static byte[] render(int effect) {
        int durationMs;
        double frequency;
        switch (effect) {
            case CLICK:
                durationMs = 35;
                frequency = 2100;
                break;
            case NAVIGATION_LEFT:
            case NAVIGATION_UP:
            case NAVIGATION_RIGHT:
            case NAVIGATION_DOWN:
                durationMs = 25;
                frequency = 1500;
                break;
            case NAVIGATION_REPEAT_LEFT:
            case NAVIGATION_REPEAT_UP:
            case NAVIGATION_REPEAT_RIGHT:
            case NAVIGATION_REPEAT_DOWN:
                durationMs = 20;
                frequency = 1500;
                break;
            case FOCUS:
            case ENTER:
            case TOGGLE_ON:
                durationMs = 45;
                frequency = 2600;
                break;
            case EXIT:
            case TOGGLE_OFF:
                durationMs = 45;
                frequency = 1200;
                break;
            case DOUBLE_CLICK:
                durationMs = 60;
                frequency = 2100;
                break;
            case TEXT_KEY:
            case BACKSPACE:
            case DELETE:
                durationMs = 15;
                frequency = 3200;
                break;
            case RETURN:
                durationMs = 50;
                frequency = 1800;
                break;
            default:
                // Unknown effects stay silent, as on a device whose sound
                // pack has no sample for them.
                return new byte[0];
        }
        int samples = SAMPLE_RATE * durationMs / 1000;
        byte[] pcm = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double time = (double) i / SAMPLE_RATE;
            double envelope = Math.exp(-6.0 * i / samples);
            // A touch of deterministic noise makes the cue a "tick" rather
            // than a pure sine beep.
            double noise = ((i * 1103515245 + 12345) & 0xFFFF) / 32768.0 - 1.0;
            double wave = Math.sin(2 * Math.PI * frequency * time)
                    + 0.25 * noise;
            int value = (int) (0.35 * envelope * wave * Short.MAX_VALUE);
            value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
            pcm[2 * i] = (byte) (value & 0xFF);
            pcm[2 * i + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return pcm;
    }
}
