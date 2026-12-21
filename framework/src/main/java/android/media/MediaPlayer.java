package android.media;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import tartine.fw.AppFiles;

/**
 * Tartine: audio-file playback through Java Sound. WAV data plays through a
 * {@link Clip}; unsupported compressed samples stay silent rather than
 * failing the guest's existing error handling.
 */
public class MediaPlayer {

    public static final int MEDIA_INFO_UNKNOWN = 1;
    public static final int MEDIA_ERROR_UNKNOWN = 1;

    public interface OnCompletionListener {
        void onCompletion(MediaPlayer mp);
    }

    public interface OnPreparedListener {
        void onPrepared(MediaPlayer mp);
    }

    public interface OnErrorListener {
        boolean onError(MediaPlayer mp, int what, int extra);
    }

    public interface OnInfoListener {
        boolean onInfo(MediaPlayer mp, int what, int extra);
    }

    public interface OnSeekCompleteListener {
        void onSeekComplete(MediaPlayer mp);
    }

    public interface OnBufferingUpdateListener {
        void onBufferingUpdate(MediaPlayer mp, int percent);
    }

    private Clip mClip;
    private String mPath;
    private FileDescriptor mFd;
    private long mFdOffset;
    private long mFdLength;
    private OnCompletionListener mOnCompletionListener;
    private OnPreparedListener mOnPreparedListener;
    private OnErrorListener mOnErrorListener;
    private OnInfoListener mOnInfoListener;
    private OnSeekCompleteListener mOnSeekCompleteListener;
    private OnBufferingUpdateListener mOnBufferingUpdateListener;
    private float mVolume = 1.0f;
    private boolean mLooping;
    private boolean mPlaying;
    private Thread mCompletionThread;

    public MediaPlayer() {
    }

    public static MediaPlayer create(Context context, int resId) {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(context.getResources().openRawResourceFd(
                    resId).getFileDescriptor(), 0, 0);
            player.prepare();
            return player;
        } catch (IOException e) {
            player.release();
            return null;
        }
    }

    public static MediaPlayer create(Context context, Uri uri) {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(context, uri);
            player.prepare();
            return player;
        } catch (IOException e) {
            player.release();
            return null;
        }
    }

    public void setDataSource(String path) throws IOException {
        mPath = path;
        mFd = null;
    }

    public void setDataSource(FileDescriptor fd) throws IOException {
        setDataSource(fd, 0, 0);
    }

    public void setDataSource(FileDescriptor fd, long offset, long length)
            throws IOException {
        mFd = fd;
        mFdOffset = offset;
        mFdLength = length;
        mPath = null;
    }

    public void setDataSource(Context context, Uri uri) throws IOException {
        mPath = uri == null ? null : uri.getPath();
    }

    public void prepare() throws IOException {
        release();
        InputStream input;
        if (mPath != null) {
            Path mapped = AppFiles.resolveGuestPath(mPath);
            input = new FileInputStream(mapped != null
                    ? mapped.toFile() : new File(mPath));
        } else if (mFd != null) {
            input = new FileInputStream(mFd);
            if (mFdOffset > 0) {
                input.skip(mFdOffset);
            }
        } else {
            throw new IOException("no data source");
        }
        try (InputStream source = input.markSupported()
                ? input : new java.io.BufferedInputStream(input)) {
            AudioInputStream audio = AudioSystem.getAudioInputStream(source);
            mClip = AudioSystem.getClip();
            mClip.open(audio);
            applyGain();
        } catch (Exception unsupported) {
            throw new IOException("unsupported media: " + unsupported, unsupported);
        }
        if (mOnPreparedListener != null) {
            mOnPreparedListener.onPrepared(this);
        }
    }

    public void prepareAsync() {
        try {
            prepare();
        } catch (IOException e) {
            if (mOnErrorListener != null) {
                mOnErrorListener.onError(this, MEDIA_ERROR_UNKNOWN, 0);
            }
        }
    }

    public void start() {
        if (mClip != null) {
            if (mLooping) {
                mClip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                mClip.start();
            }
            mPlaying = true;
            watchCompletion();
        }
    }

    public void pause() {
        if (mClip != null) {
            mClip.stop();
        }
        mPlaying = false;
    }

    public void stop() {
        if (mClip != null) {
            mClip.stop();
            mClip.setFramePosition(0);
        }
        mPlaying = false;
    }

    public void seekTo(int msec) {
        if (mClip != null) {
            mClip.setMicrosecondPosition(msec * 1000L);
            if (mOnSeekCompleteListener != null) {
                mOnSeekCompleteListener.onSeekComplete(this);
            }
        }
    }

    public boolean isPlaying() {
        return mClip != null && (mClip.isRunning() || mPlaying);
    }

    public int getCurrentPosition() {
        return mClip == null ? 0
                : (int) (mClip.getMicrosecondPosition() / 1000);
    }

    public int getDuration() {
        return mClip == null ? 0
                : (int) (mClip.getMicrosecondLength() / 1000);
    }

    public void setVolume(float leftVolume, float rightVolume) {
        mVolume = Math.max(0.0f, Math.min(1.0f,
                (leftVolume + rightVolume) / 2.0f));
        applyGain();
    }

    public void setLooping(boolean looping) {
        mLooping = looping;
    }

    public boolean isLooping() {
        return mLooping;
    }

    public void setAudioStreamType(int streamType) {
    }

    public void setWakeMode(Context context, int mode) {
    }

    public void setScreenOnWhilePlaying(boolean screenOn) {
    }

    public void setDisplay(android.view.SurfaceHolder holder) {
    }

    public int getVideoWidth() {
        return 0;
    }

    public int getVideoHeight() {
        return 0;
    }

    public void setOnCompletionListener(OnCompletionListener listener) {
        mOnCompletionListener = listener;
    }

    public void setOnPreparedListener(OnPreparedListener listener) {
        mOnPreparedListener = listener;
    }

    public void setOnErrorListener(OnErrorListener listener) {
        mOnErrorListener = listener;
    }

    public void setOnInfoListener(OnInfoListener listener) {
        mOnInfoListener = listener;
    }

    public void setOnSeekCompleteListener(OnSeekCompleteListener listener) {
        mOnSeekCompleteListener = listener;
    }

    public void setOnBufferingUpdateListener(
            OnBufferingUpdateListener listener) {
        mOnBufferingUpdateListener = listener;
    }

    public void reset() {
        release();
    }

    public void release() {
        mPlaying = false;
        if (mClip != null) {
            mClip.stop();
            mClip.close();
            mClip = null;
        }
    }

    private void watchCompletion() {
        if (mLooping || mOnCompletionListener == null || mClip == null) {
            return;
        }
        final Clip clip = mClip;
        final AtomicBoolean reported = new AtomicBoolean();
        mCompletionThread = new Thread(() -> {
            while (clip.isOpen() && (clip.isRunning() || mPlaying)) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    return;
                }
            }
            mPlaying = false;
            if (clip == mClip && reported.compareAndSet(false, true)
                    && mOnCompletionListener != null) {
                mOnCompletionListener.onCompletion(this);
            }
        }, "tartine-media-completion");
        mCompletionThread.setDaemon(true);
        mCompletionThread.start();
    }

    private void applyGain() {
        if (mClip == null || !mClip.isControlSupported(
                FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) mClip.getControl(
                FloatControl.Type.MASTER_GAIN);
        float db = mVolume <= 0.0001f ? -80.0f
                : (float) (20.0 * Math.log10(mVolume));
        gain.setValue(Math.max(gain.getMinimum(),
                Math.min(gain.getMaximum(), db)));
    }
}
