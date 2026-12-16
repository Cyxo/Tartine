package android.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Audio writes must never block the guest thread on the host device. */
class AudioTrackTest {

    @Test
    void legacyMonoChannelConfigSelectsOneChannel() {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100, 2,
                AudioTrack.ENCODING_PCM_16BIT, 4096, AudioTrack.MODE_STATIC);

        assertEquals(1, track.getChannelCount(),
                "legacy CHANNEL_CONFIGURATION_MONO (2) is mono");
        track.release();
    }

    @Test
    void legacyStereoChannelConfigSelectsTwoChannels() {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100, 3,
                AudioTrack.ENCODING_PCM_16BIT, 4096, AudioTrack.MODE_STATIC);

        assertEquals(2, track.getChannelCount(),
                "legacy CHANNEL_CONFIGURATION_STEREO (3) is stereo");
        track.release();
    }

    @Test
    void modernChannelMasksSelectTheirChannelCount() {
        AudioTrack mono = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_MONO, AudioTrack.ENCODING_PCM_16BIT,
                4096, AudioTrack.MODE_STATIC);
        AudioTrack stereo = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_STEREO, AudioTrack.ENCODING_PCM_16BIT,
                4096, AudioTrack.MODE_STATIC);

        assertEquals(1, mono.getChannelCount());
        assertEquals(2, stereo.getChannelCount());
        mono.release();
        stereo.release();
    }

    @Test
    void staticWriteDoesNotBlockOnTheAudioDevice() {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_STEREO, AudioTrack.ENCODING_PCM_16BIT,
                1058400, AudioTrack.MODE_STATIC);
        short[] pattern = new short[44100 * 2 * 6];

        long started = System.nanoTime();
        int written = track.write(pattern, 0, pattern.length);
        long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

        assertEquals(pattern.length, written);
        assertTrue(elapsedMillis < 2000,
                "static write blocked for " + elapsedMillis + " ms");
        track.release();
    }

    @Test
    void staticPlaybackLoopsOnWorkerThread() {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_STEREO, AudioTrack.ENCODING_PCM_16BIT,
                4096, AudioTrack.MODE_STATIC);
        track.write(new short[44100 * 2], 0, 44100 * 2);
        track.setLoopPoints(0, 44100, -1);

        track.play();
        assertEquals(AudioTrack.PLAYSTATE_PLAYING, track.getPlayState());
        track.stop();
        assertEquals(AudioTrack.PLAYSTATE_STOPPED, track.getPlayState());
        track.release();
        assertEquals(AudioTrack.STATE_UNINITIALIZED, track.getState());
    }

    @Test
    void staticPlaybackAdvancesThePlaybackHead() throws Exception {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_STEREO, AudioTrack.ENCODING_PCM_16BIT,
                4096, AudioTrack.MODE_STATIC);
        track.write(new short[44100 * 2], 0, 44100 * 2);
        track.setLoopPoints(0, 44100, -1);
        track.play();

        long deadline = System.nanoTime() + 5_000_000_000L;
        while (track.getPlaybackHeadPosition() == 0
                && System.nanoTime() < deadline) {
            Thread.sleep(20L);
        }
        int head = track.getPlaybackHeadPosition();
        assertTrue(head > 0, "playback head stayed at " + head);
        assertTrue(head <= 44100, "playback head left the loop: " + head);

        track.stop();
        assertEquals(0, track.getPlaybackHeadPosition(),
                "AOSP stop resets a static playback head");
        track.release();
    }

    @Test
    void streamWriteDropsInsteadOfStalling() {
        AudioTrack track = new AudioTrack(AudioTrack.STREAM_MUSIC, 44100,
                AudioTrack.CHANNEL_OUT_STEREO, AudioTrack.ENCODING_PCM_16BIT,
                4096, AudioTrack.MODE_STREAM);
        byte[] chunk = new byte[44100 * 4];
        track.play();

        long started = System.nanoTime();
        for (int i = 0; i < 200; i++) {
            track.write(chunk, 0, chunk.length);
        }
        long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

        assertTrue(elapsedMillis < 2000,
                "stream writes blocked for " + elapsedMillis + " ms");
        track.release();
    }
}
