package android.media;

import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;

/**
 * Tartine: streaming PCM audio output. Guest instrument code writes
 * 16-bit samples exactly as it would to Android; the host streams them to a
 * Java Sound line. A machine without an audio device accepts and discards the
 * samples instead of failing the guest.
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

    private final int mSampleRate;
    private final int mChannels;
    private final int mEncoding;
    private final int mBufferSize;
    private SourceDataLine mLine;
    private boolean mReleased;
    private int mPlayState = PLAYSTATE_STOPPED;
    private long mFramesWritten;
    private float mVolume = 1.0f;

    public AudioTrack(int streamType, int sampleRateInHz,
            int channelConfig, int audioFormat, int bufferSizeInBytes,
            int mode) {
        mSampleRate = sampleRateInHz > 0 ? sampleRateInHz : 44100;
        mChannels = channelConfig == CHANNEL_OUT_STEREO ? 2 : 1;
        mEncoding = audioFormat;
        mBufferSize = bufferSizeInBytes > 0 ? bufferSizeInBytes : 4096;
    }

    public static int getMinBufferSize(int sampleRateInHz, int channelConfig,
            int audioFormat) {
        int channels = channelConfig == CHANNEL_OUT_STEREO ? 2 : 1;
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
        return (int) mFramesWritten;
    }

    public int getUnderrunCount() {
        return 0;
    }

    public void play() {
        ensureLine();
        if (mLine != null) {
            mLine.start();
        }
        mPlayState = PLAYSTATE_PLAYING;
    }

    public void stop() {
        if (mLine != null) {
            mLine.stop();
            mLine.flush();
        }
        mPlayState = PLAYSTATE_STOPPED;
    }

    public void pause() {
        if (mLine != null) {
            mLine.stop();
        }
        mPlayState = PLAYSTATE_PAUSED;
    }

    public void flush() {
        if (mLine != null) {
            mLine.flush();
        }
    }

    public void release() {
        mReleased = true;
        if (mLine != null) {
            mLine.stop();
            mLine.close();
            mLine = null;
        }
        mPlayState = PLAYSTATE_STOPPED;
    }

    public int write(short[] audioData, int offsetInShorts,
            int sizeInShorts) {
        if (audioData == null || sizeInShorts <= 0) {
            return 0;
        }
        ensureLine();
        if (mLine == null) {
            mFramesWritten += sizeInShorts / mChannels;
            return sizeInShorts;
        }
        int limit = Math.min(audioData.length, offsetInShorts + sizeInShorts);
        byte[] bytes = new byte[Math.max(0, limit - offsetInShorts) * 2];
        int out = 0;
        for (int i = offsetInShorts; i < limit; i++) {
            short sample = audioData[i];
            bytes[out++] = (byte) (sample & 0xff);
            bytes[out++] = (byte) ((sample >> 8) & 0xff);
        }
        mLine.write(bytes, 0, bytes.length);
        mFramesWritten += (limit - offsetInShorts) / mChannels;
        return limit - offsetInShorts;
    }

    public int write(byte[] audioData, int offsetInBytes, int sizeInBytes) {
        if (audioData == null || sizeInBytes <= 0) {
            return 0;
        }
        ensureLine();
        if (mLine != null) {
            mLine.write(audioData, offsetInBytes, sizeInBytes);
        }
        mFramesWritten += sizeInBytes / (mChannels * 2);
        return sizeInBytes;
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
        mVolume = Math.max(0.0f, Math.min(1.0f,
                (leftVolume + rightVolume) / 2.0f));
        applyGain();
        return 0;
    }

    public int setVolume(float volume) {
        mVolume = Math.max(0.0f, Math.min(1.0f, volume));
        applyGain();
        return 0;
    }

    public int setLoopPoints(int startInFrames, int endInFrames,
            int loopCount) {
        return 0;
    }

    private void ensureLine() {
        if (mLine != null || mReleased) {
            return;
        }
        AudioFormat format = new AudioFormat(mSampleRate, 16, mChannels,
                true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        try {
            mLine = (SourceDataLine) AudioSystem.getLine(info);
            mLine.open(format,
                    Math.max(mBufferSize, format.getFrameSize() * 1024));
            mLine.start();
            applyGain();
        } catch (Exception unavailable) {
            mLine = null;
        }
    }

    private void applyGain() {
        if (mLine == null || !mLine.isControlSupported(
                FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) mLine.getControl(
                FloatControl.Type.MASTER_GAIN);
        float db = mVolume <= 0.0001f ? -80.0f
                : (float) (20.0 * Math.log10(mVolume));
        gain.setValue(Math.max(gain.getMinimum(),
                Math.min(gain.getMaximum(), db)));
    }

    @Override
    public String toString() {
        return "AudioTrack[" + mSampleRate + "Hz " + mChannels + "ch "
                + Arrays.toString(new int[] {mEncoding}) + "]";
    }
}
