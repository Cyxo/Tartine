package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

/**
 * Tartine: transport controls for the legacy media player screens. The
 * desktop window has no anchored playback bar yet, so the controller records
 * its player/anchor and visibility while the app owns the controls.
 */
public class MediaController extends FrameLayout {

    public interface MediaPlayerControl {
        void start();

        void pause();

        int getDuration();

        int getCurrentPosition();

        void seekTo(int pos);

        boolean isPlaying();

        int getBufferPercentage();

        boolean canPause();

        boolean canSeekBackward();

        boolean canSeekForward();

        int getAudioSessionId();
    }

    private MediaPlayerControl mPlayer;
    private View mAnchor;
    private boolean mShowing;

    public MediaController(Context context) {
        this(context, null);
    }

    public MediaController(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public MediaController(Context context, boolean useFastForward) {
        this(context);
    }

    public void setMediaPlayer(MediaPlayerControl player) {
        mPlayer = player;
    }

    public MediaPlayerControl getMediaPlayer() {
        return mPlayer;
    }

    public void setAnchorView(View view) {
        mAnchor = view;
    }

    public void setEnabled(boolean enabled) {
    }

    public void show() {
        mShowing = true;
        setVisibility(VISIBLE);
    }

    public void show(int timeout) {
        show();
    }

    public void hide() {
        mShowing = false;
        setVisibility(GONE);
    }

    public boolean isShowing() {
        return mShowing;
    }

    public void setPrevNextListeners(View.OnClickListener next,
            View.OnClickListener prev) {
    }

    public void setOnTouchListener(View.OnTouchListener listener) {
    }
}
