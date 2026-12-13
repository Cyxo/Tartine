package android.media;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/**
 * Tartine: short-sound effects through Java Sound clips. Each loaded sample is
 * decoded once and replayed on its own clip; unsupported compressed formats
 * load as silent entries so the app's playback path continues.
 */
public class SoundPool {

    public interface OnLoadCompleteListener {
        void onLoadComplete(SoundPool soundPool, int sampleId, int status);
    }

    private final Map<Integer, Clip> mSounds = new HashMap<>();
    private final Map<Integer, Integer> mStreamToSample = new HashMap<>();
    private int mNextSoundId = 1;
    private int mNextStreamId = 1;
    private OnLoadCompleteListener mOnLoadCompleteListener;

    public SoundPool(int maxStreams, int streamType, int srcQuality) {
    }

    public int load(Context context, int resId, int priority) {
        try {
            return load(context.getResources().openRawResource(resId),
                    priority);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public int load(String path, int priority) {
        try {
            return load(new FileInputStream(path), priority);
        } catch (Exception e) {
            return 0;
        }
    }

    public int load(AssetFileDescriptor afd, int priority) {
        if (afd == null) {
            return 0;
        }
        try {
            return load(afd.getFileDescriptor(), afd.getStartOffset(),
                    afd.getLength(), priority);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public int load(FileDescriptor fd, long offset, long length, int priority) {
        try {
            FileInputStream in = new FileInputStream(fd);
            if (offset > 0) {
                in.skip(offset);
            }
            return load(in, priority);
        } catch (Exception e) {
            return 0;
        }
    }

    private int load(InputStream input, int priority) {
        int id = mNextSoundId++;
        Clip clip = null;
        try (InputStream source = input) {
            AudioInputStream audio = AudioSystem.getAudioInputStream(source);
            clip = AudioSystem.getClip();
            clip.open(audio);
        } catch (Exception unsupported) {
            clip = null;
        }
        if (clip != null) {
            mSounds.put(id, clip);
        }
        if (mOnLoadCompleteListener != null) {
            mOnLoadCompleteListener.onLoadComplete(this, id,
                    clip == null ? -1 : 0);
        }
        return id;
    }

    public int play(int soundID, float leftVolume, float rightVolume,
            int priority, int loop, float rate) {
        Clip clip = mSounds.get(soundID);
        int stream = mNextStreamId++;
        if (clip == null) {
            return 0;
        }
        try {
            clip.stop();
            clip.setFramePosition(0);
            setVolume(clip, (leftVolume + rightVolume) / 2.0f);
            if (loop != 0) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                clip.start();
            }
            mStreamToSample.put(stream, soundID);
        } catch (RuntimeException e) {
            return 0;
        }
        return stream;
    }

    public void stop(int streamID) {
        Integer sound = mStreamToSample.remove(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.stop();
        }
    }

    public void pause(int streamID) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.stop();
        }
    }

    public void resume(int streamID) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            clip.start();
        }
    }

    public void autoPause() {
    }

    public void autoResume() {
    }

    public void setVolume(int streamID, float leftVolume, float rightVolume) {
        Integer sound = mStreamToSample.get(streamID);
        Clip clip = sound == null ? null : mSounds.get(sound);
        if (clip != null) {
            setVolume(clip, (leftVolume + rightVolume) / 2.0f);
        }
    }

    public void setRate(int streamID, float rate) {
    }

    public void setPriority(int streamID, int priority) {
    }

    public void setLoop(int streamID, int loop) {
    }

    public boolean unload(int soundID) {
        Clip clip = mSounds.remove(soundID);
        if (clip != null) {
            clip.stop();
            clip.close();
            return true;
        }
        return false;
    }

    public void release() {
        for (Clip clip : mSounds.values()) {
            clip.stop();
            clip.close();
        }
        mSounds.clear();
        mStreamToSample.clear();
    }

    public void setOnLoadCompleteListener(OnLoadCompleteListener listener) {
        mOnLoadCompleteListener = listener;
    }

    private static void setVolume(Clip clip, float volume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(
                FloatControl.Type.MASTER_GAIN);
        float clamped = Math.max(0.0f, Math.min(1.0f, volume));
        float db = clamped <= 0.0001f ? -80.0f
                : (float) (20.0 * Math.log10(clamped));
        gain.setValue(Math.max(gain.getMinimum(),
                Math.min(gain.getMaximum(), db)));
    }
}
