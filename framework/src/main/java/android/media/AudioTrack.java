package android.media;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;

/**
 * Tartine: PCM audio output. Guest instrument code writes 16-bit samples
 * exactly as it would to Android, and the host streams them to a Java Sound
 * line from a dedicated daemon thread so neither the guest UI thread nor the
 * guest writer ever blocks on the audio device.
 *
 * <p>AOSP semantics modelled here: {@link #MODE_STATIC} tracks collect their
 * whole buffer in memory and loop over {@link #setLoopPoints} from the playback
 * thread, while {@link #MODE_STREAM} tracks queue written chunks for the
 * writer thread (a bounded queue drops the oldest audio instead of stalling the
 * caller). A machine without an audio device accepts and discards the samples
 * instead of failing the guest, pacing static loops by the nominal byte rate.
 */
public class AudioTrack {

    public static final int PLAYSTATE_STOPPED = 1;
    public static final int PLAYSTATE_PAUSED = 2;
    public static final int PLAYSTATE_PLAYING = 3;

    public static final int STATE_UNINITIALIZED = 0;
    public static final int STATE_INITIALIZED = 1;
    public static final int STATE_NO_STATIC_DATA = 2;

    public static final int MODE_STATIC = 0;
    public static final int MODE_STREAM = 1;

    public static final int STREAM_VOICE_CALL = 0;
    public static final int STREAM_SYSTEM = 1;
    public static final int STREAM_RING = 2;
    public static final int STREAM_MUSIC = 3;
    public static final int STREAM_ALARM = 4;
    public static final int STREAM_NOTIFICATION = 5;

    public static final int CHANNEL_OUT_MONO = 4;
    public static final int CHANNEL_OUT_STEREO = 12;
    public static final int CHANNEL_OUT_FRONT_LEFT = 4;
    public static final int CHANNEL_OUT_FRONT_RIGHT = 8;

    public static final int ENCODING_INVALID = 0;
    public static final int ENCODING_PCM_16BIT = 2;
    public static final int ENCODING_PCM_8BIT = 3;
    public static final int ENCODING_PCM_FLOAT = 4;

    /** Legacy {@code AudioFormat.CHANNEL_CONFIGURATION_STEREO} value. */
    private static final int CHANNEL_CONFIGURATION_STEREO = 3;
    /** Legacy {@code AudioFormat.CHANNEL_CONFIGURATION_MONO} value. */
    private static final int CHANNEL_CONFIGURATION_MONO = 2;

    private static final int MAX_CHUNK = 8192;

    private final int mSampleRate;
    private final int mChannels;
    private final int mEncoding;
    private final int mBufferSize;
    private final boolean mStaticMode;

    private final Object mLock = new Object();
    private final ByteArrayOutputStream mStaticData = new ByteArrayOutputStream();
    private final ArrayDeque<byte[]> mQueue = new ArrayDeque<>();
    private long mQueuedBytes;

    private SourceDataLine mLine;
    private volatile boolean mReleased;
    private volatile boolean mPlaying;
    private volatile int mPlayState = PLAYSTATE_STOPPED;
    private volatile long mFramesWritten;
    /** AOSP static-mode playback head, in frames within the loop range. */
    private volatile int mHeadFrame;
    private volatile float mVolume = 1.0f;
    private int mGeneration;

    private volatile int mLoopStartFrame;
    private volatile int mLoopEndFrame = -1;
    private volatile int mLoopCount;

    public AudioTrack(int streamType, int sampleRateInHz,
            int channelConfig, int audioFormat, int bufferSizeInBytes,
            int mode) {
        mSampleRate = sampleRateInHz > 0 ? sampleRateInHz : 44100;
        mChannels = channelCount(channelConfig);
        mEncoding = audioFormat;
        mBufferSize = bufferSizeInBytes > 0 ? bufferSizeInBytes : 4096;
        mStaticMode = mode == MODE_STATIC;
    }

    /**
     * AOSP accepts both the modern {@code CHANNEL_OUT_*} masks and the legacy
     * {@code AudioFormat.CHANNEL_CONFIGURATION_*} values used by apps built
     * against the old API: mono is 2 and stereo is 3, not the modern masks'
     * 4 and 12.
     */
    private static int channelCount(int channelConfig) {
        if (channelConfig == CHANNEL_OUT_STEREO
                || channelConfig == CHANNEL_CONFIGURATION_STEREO) {
            return 2;
        }
        if (channelConfig == CHANNEL_OUT_MONO
                || channelConfig == CHANNEL_CONFIGURATION_MONO) {
            return 1;
        }
        return 1;
    }

    public static int getMinBufferSize(int sampleRateInHz, int channelConfig,
            int audioFormat) {
        int channels = channelCount(channelConfig);
        return Math.max(1024, sampleRateInHz * channels / 10);
    }

    public int getState() {
        return mReleased ? STATE_UNINITIALIZED : STATE_INITIALIZED;
    }

    public int getPlayState() {
        return mPlayState;
    }

    public int getSampleRate() {
        return mSampleRate;
    }

    public int getChannelCount() {
        return mChannels;
    }

    public int getBufferSizeInFrames() {
        return Math.max(1, mBufferSize / (mChannels * 2));
    }

    public int getPlaybackHeadPosition() {
        if (mStaticMode) {
            return mReleased ? 0 : mHeadFrame;
        }
        return (int) mFramesWritten;
    }

    public int getUnderrunCount() {
        return 0;
    }

    public void play() {
        final int generation;
        synchronized (mLock) {
            if (mReleased) {
                return;
            }
            generation = ++mGeneration;
            mPlaying = true;
            mPlayState = PLAYSTATE_PLAYING;
            mHeadFrame = 0;
        }
        if (mStaticMode) {
            byte[] data = staticBytes();
            if (data.length > 0) {
                spawn("AudioTrack playback",
                        () -> playStatic(generation, data));
            }
        } else {
            spawn("AudioTrack writer", () -> writeStream(generation));
        }
    }

    public void stop() {
        SourceDataLine line;
        synchronized (mLock) {
            mPlaying = false;
            mGeneration++;
            mPlayState = PLAYSTATE_STOPPED;
            mHeadFrame = 0;
            line = mLine;
            mLock.notifyAll();
        }
        if (line != null) {
            try {
                line.stop();
                line.flush();
            } catch (RuntimeException closed) {
                // A released or already-stopped line needs no further work.
            }
        }
    }

    public void pause() {
        SourceDataLine line;
        synchronized (mLock) {
            mPlaying = false;
            mGeneration++;
            mPlayState = PLAYSTATE_PAUSED;
            line = mLine;
            mLock.notifyAll();
        }
        if (line != null) {
            try {
                line.stop();
            } catch (RuntimeException closed) {
                // A released or already-stopped line needs no further work.
            }
        }
    }

    public void flush() {
        SourceDataLine line;
        synchronized (mLock) {
            mQueue.clear();
            mQueuedBytes = 0;
            mHeadFrame = 0;
            line = mLine;
        }
        if (line != null) {
            try {
                line.flush();
            } catch (RuntimeException closed) {
                // Nothing buffered to discard.
            }
        }
    }

    public void release() {
        SourceDataLine line;
        synchronized (mLock) {
            mReleased = true;
            mPlaying = false;
            mGeneration++;
            mPlayState = PLAYSTATE_STOPPED;
            line = mLine;
            mLine = null;
            mLock.notifyAll();
        }
        if (line != null) {
            try {
                line.stop();
            } catch (RuntimeException closed) {
                // Never opened.
            }
            try {
                line.close();
            } catch (RuntimeException closed) {
                // Already closed.
            }
        }
    }

    public int write(short[] audioData, int offsetInShorts,
            int sizeInShorts) {
        if (audioData == null || sizeInShorts <= 0) {
            return 0;
        }
        int limit = Math.min(audioData.length, offsetInShorts + sizeInShorts);
        int written = Math.max(0, limit - offsetInShorts);
        byte[] bytes = new byte[written * 2];
        int out = 0;
        for (int i = offsetInShorts; i < limit; i++) {
            short sample = audioData[i];
            bytes[out++] = (byte) (sample & 0xff);
            bytes[out++] = (byte) ((sample >> 8) & 0xff);
        }
        commit(bytes);
        mFramesWritten += written / mChannels;
        return written;
    }

    public int write(byte[] audioData, int offsetInBytes, int sizeInBytes) {
        if (audioData == null || sizeInBytes <= 0) {
            return 0;
        }
        int limit = Math.min(audioData.length, offsetInBytes + sizeInBytes);
        int written = Math.max(0, limit - offsetInBytes);
        commit(Arrays.copyOfRange(audioData, offsetInBytes, limit));
        mFramesWritten += written / (mChannels * 2);
        return written;
    }

    public int write(float[] audioData, int offsetInFloats,
            int sizeInFloats, int writeMode) {
        if (audioData == null || sizeInFloats <= 0) {
            return 0;
        }
        short[] pcm = new short[sizeInFloats];
        for (int i = 0; i < sizeInFloats; i++) {
            float value = Math.max(-1.0f, Math.min(1.0f,
                    audioData[offsetInFloats + i]));
            pcm[i] = (short) (value * 32767);
        }
        return write(pcm, 0, pcm.length);
    }

    public int setStereoVolume(float leftVolume, float rightVolume) {
        return setVolume((leftVolume + rightVolume) / 2.0f);
    }

    public int setVolume(float volume) {
        mVolume = Math.max(0.0f, Math.min(1.0f, volume));
        SourceDataLine line;
        synchronized (mLock) {
            line = mLine;
        }
        if (line != null) {
            applyGain(line);
        }
        return 0;
    }

    /**
     * AOSP static-mode loop points, in frames. {@code loopCount} is the
     * number of loop repetitions: 0 plays the buffer once and -1 loops
     * indefinitely. The values are validated when playback starts, so an
     * out-of-range range simply falls back to the whole buffer.
     */
    public int setLoopPoints(int startInFrames, int endInFrames,
            int loopCount) {
        mLoopStartFrame = startInFrames;
        mLoopEndFrame = endInFrames;
        mLoopCount = loopCount;
        return 0;
    }

    private void commit(byte[] bytes) {
        if (mStaticMode) {
            synchronized (mLock) {
                if (mReleased) {
                    return;
                }
                mStaticData.write(bytes, 0, bytes.length);
            }
            return;
        }
        int maxQueued = Math.max(65536, mBufferSize * 4);
        synchronized (mLock) {
            if (mReleased) {
                return;
            }
            mQueue.addLast(bytes);
            mQueuedBytes += bytes.length;
            while (mQueuedBytes > maxQueued && mQueue.size() > 1) {
                byte[] dropped = mQueue.removeFirst();
                mQueuedBytes -= dropped.length;
            }
            mLock.notifyAll();
        }
    }

    private byte[] staticBytes() {
        synchronized (mLock) {
            return mStaticData.toByteArray();
        }
    }

    private boolean isCurrent(int generation) {
        synchronized (mLock) {
            return mPlaying && !mReleased && mGeneration == generation;
        }
    }

    private void spawn(String name, Runnable body) {
        Thread worker = new Thread(body, name);
        worker.setDaemon(true);
        worker.start();
    }

    private void playStatic(int generation, byte[] data) {
        SourceDataLine line = acquireLine();
        if (line != null) {
            try {
                line.start();
            } catch (RuntimeException closed) {
                line = null;
            }
        }
        int frameSize = mChannels * 2;
        int totalFrames = data.length / frameSize;
        int startFrame = mLoopStartFrame;
        int endFrame = mLoopEndFrame;
        boolean loop = mLoopCount != 0;
        if (startFrame < 0 || startFrame >= totalFrames
                || endFrame < startFrame) {
            startFrame = 0;
            endFrame = totalFrames - 1;
        }
        if (endFrame >= totalFrames) {
            endFrame = totalFrames - 1;
        }
        int startByte = startFrame * frameSize;
        int endByte = (endFrame + 1) * frameSize;
        int remaining = mLoopCount;
        long startNanos = System.nanoTime();
        try {
            do {
                if (!writeChunked(line, startNanos, data, startByte, endByte,
                        generation)) {
                    return;
                }
                if (remaining > 0 && --remaining == 0) {
                    break;
                }
            } while (loop && isCurrent(generation));
        } finally {
            synchronized (mLock) {
                if (mGeneration == generation
                        && mPlayState == PLAYSTATE_PLAYING) {
                    mPlayState = PLAYSTATE_STOPPED;
                }
            }
        }
    }

    /**
     * Writes one loop pass and keeps the AOSP playback head on the frame the
     * device should have played by now. Wall-clock progress is used instead
     * of the line counter because the device buffer can hold a whole static
     * loop, which would let a counter-of-written-frames jump ahead; without a
     * device the discard sleep stands in for playback.
     */
    private boolean writeChunked(SourceDataLine line, long startNanos,
            byte[] data, int start, int end, int generation) {
        int frameSize = mChannels * 2;
        int startFrame = start / frameSize;
        int loopFrames = Math.max(1, (end - start) / frameSize);
        for (int offset = start; offset < end; offset += MAX_CHUNK) {
            if (!isCurrent(generation)) {
                return false;
            }
            int length = Math.min(MAX_CHUNK, end - offset);
            try {
                if (line != null) {
                    line.write(data, offset, length);
                } else {
                    // No device: accept and discard the samples at the
                    // nominal rate so timed loops do not spin.
                    Thread.sleep(Math.max(1L,
                            (long) length * 1000L / bytesPerSecond()));
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return false;
            } catch (RuntimeException closed) {
                // The line closed under us (release/stop); end playback.
                return false;
            }
            long played = (System.nanoTime() - startNanos)
                    * (long) mSampleRate / 1_000_000_000L;
            updateHead(generation,
                    startFrame + (int) (played % loopFrames));
        }
        return true;
    }

    /** Publishes a static playback position unless playback moved on. */
    private void updateHead(int generation, int frame) {
        synchronized (mLock) {
            if (mGeneration == generation && mPlaying && !mReleased) {
                mHeadFrame = frame;
            }
        }
    }

    private void writeStream(int generation) {
        SourceDataLine line = acquireLine();
        if (line != null) {
            try {
                line.start();
            } catch (RuntimeException closed) {
                line = null;
            }
        }
        try {
            while (true) {
                byte[] chunk;
                synchronized (mLock) {
                    while (mQueue.isEmpty() && isCurrent(generation)) {
                        mLock.wait(100);
                    }
                    if (!isCurrent(generation)) {
                        return;
                    }
                    chunk = mQueue.removeFirst();
                    mQueuedBytes -= chunk.length;
                }
                if (line != null) {
                    line.write(chunk, 0, chunk.length);
                } else {
                    Thread.sleep(Math.max(1L,
                            (long) chunk.length * 1000L / bytesPerSecond()));
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException closed) {
            // A line closed by stop/pause/release ends this writer quietly.
        } finally {
            synchronized (mLock) {
                if (mGeneration == generation
                        && mPlayState == PLAYSTATE_PLAYING) {
                    mPlayState = PLAYSTATE_STOPPED;
                }
            }
        }
    }

    private long bytesPerSecond() {
        return Math.max(1L, (long) mSampleRate * mChannels * 2);
    }

    private SourceDataLine acquireLine() {
        synchronized (mLock) {
            if (mReleased) {
                return null;
            }
            if (mLine != null) {
                return mLine;
            }
        }
        SourceDataLine line = openLine();
        synchronized (mLock) {
            if (mReleased) {
                closeLine(line);
                return null;
            }
            if (mLine == null) {
                mLine = line;
            }
            return mLine;
        }
    }

    private SourceDataLine openLine() {
        AudioFormat format = new AudioFormat(mSampleRate, 16, mChannels,
                true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        try {
            SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format,
                    Math.max(mBufferSize, format.getFrameSize() * 1024));
            line.start();
            applyGain(line);
            return line;
        } catch (Exception unavailable) {
            // No audio device on this machine: discard samples.
            return null;
        }
    }

    private static void closeLine(SourceDataLine line) {
        if (line != null) {
            try {
                line.close();
            } catch (RuntimeException closed) {
                // Already closed.
            }
        }
    }

    private void applyGain(SourceDataLine line) {
        try {
            if (!line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                return;
            }
            FloatControl gain = (FloatControl) line.getControl(
                    FloatControl.Type.MASTER_GAIN);
            float db = mVolume <= 0.0001f ? -80.0f
                    : (float) (20.0 * Math.log10(mVolume));
            gain.setValue(Math.max(gain.getMinimum(),
                    Math.min(gain.getMaximum(), db)));
        } catch (RuntimeException closed) {
            // The line went away between the check and the control lookup.
        }
    }

    @Override
    public String toString() {
        return "AudioTrack[" + mSampleRate + "Hz " + mChannels + "ch "
                + Arrays.toString(new int[] {mEncoding}) + "]";
    }
}
