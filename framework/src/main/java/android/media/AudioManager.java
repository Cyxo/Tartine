package android.media;

/**
 * Tartine: the audio-routing facade. Desktop playback has one logical music
 * stream; volume queries report a fixed mid-level value and focus requests
 * succeed without a system mixer.
 */
public class AudioManager {

    public static final int STREAM_VOICE_CALL = 0;
    public static final int STREAM_SYSTEM = 1;
    public static final int STREAM_RING = 2;
    public static final int STREAM_MUSIC = 3;
    public static final int STREAM_ALARM = 4;
    public static final int STREAM_NOTIFICATION = 5;

    public static final int MODE_NORMAL = 0;
    public static final int MODE_RINGTONE = 1;
    public static final int MODE_IN_CALL = 2;
    public static final int MODE_IN_COMMUNICATION = 3;

    public static final int AUDIOFOCUS_GAIN = 1;
    public static final int AUDIOFOCUS_GAIN_TRANSIENT = 2;
    public static final int AUDIOFOCUS_LOSS = -1;
    public static final int AUDIOFOCUS_LOSS_TRANSIENT = -2;
    public static final int AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK = -3;
    public static final int AUDIOFOCUS_REQUEST_GRANTED = 1;
    public static final int AUDIOFOCUS_REQUEST_FAILED = 0;

    public interface OnAudioFocusChangeListener {
        void onAudioFocusChange(int focusChange);
    }

    private int mMode = MODE_NORMAL;

    public int getStreamVolume(int streamType) {
        return 7;
    }

    public int getStreamMaxVolume(int streamType) {
        return 15;
    }

    public int getStreamMinVolume(int streamType) {
        return 0;
    }

    public void setStreamVolume(int streamType, int index, int flags) {
    }

    public void adjustStreamVolume(int streamType, int direction, int flags) {
    }

    public boolean isMusicActive() {
        return false;
    }

    public int requestAudioFocus(OnAudioFocusChangeListener listener,
            int streamType, int durationHint) {
        if (listener != null) {
            listener.onAudioFocusChange(AUDIOFOCUS_GAIN);
        }
        return AUDIOFOCUS_REQUEST_GRANTED;
    }

    public int abandonAudioFocus(OnAudioFocusChangeListener listener) {
        return AUDIOFOCUS_REQUEST_GRANTED;
    }

    public void setSpeakerphoneOn(boolean on) {
    }

    public boolean isSpeakerphoneOn() {
        return false;
    }

    public int getMode() {
        return mMode;
    }

    public void setMode(int mode) {
        mMode = mode;
    }

    public void setMicrophoneMute(boolean on) {
    }

    public boolean isMicrophoneMute() {
        return false;
    }

    public void setRingerMode(int ringerMode) {
    }

    public static boolean isWiredHeadsetOn() {
        return false;
    }
}
