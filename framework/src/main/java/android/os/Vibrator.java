package android.os;

import android.media.AudioAttributes;
import android.os.vibrator.VibratorEnvelopeEffectInfo;
import android.os.vibrator.VibratorFrequencyProfile;

    /**
     * Hosts have no Android vibration device. Calls follow the no-hardware
     * path: they are accepted and discarded instead of breaking haptic callers.
     */
    public class Vibrator {

    public static final int VIBRATION_EFFECT_SUPPORT_NO = 2;
    public static final int VIBRATION_EFFECT_SUPPORT_UNKNOWN = 0;
    public static final int VIBRATION_EFFECT_SUPPORT_YES = 1;

    public final int areAllEffectsSupported(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->areAllEffectsSupported([I)I");
    }

    public final boolean areAllPrimitivesSupported(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->areAllPrimitivesSupported([I)Z");
    }

    public int[] areEffectsSupported(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->areEffectsSupported([I)[I");
    }

    public boolean areEnvelopeEffectsSupported() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->areEnvelopeEffectsSupported()Z");
    }

    public boolean[] arePrimitivesSupported(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->arePrimitivesSupported([I)[Z");
    }

    public void cancel() {
        // No host vibration device.
    }

    public VibratorEnvelopeEffectInfo getEnvelopeEffectInfo() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getEnvelopeEffectInfo()Landroid/os/vibrator/VibratorEnvelopeEffectInfo;");
    }

    public VibratorFrequencyProfile getFrequencyProfile() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getFrequencyProfile()Landroid/os/vibrator/VibratorFrequencyProfile;");
    }

    public int getId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getId()I");
    }

    public int[] getPrimitiveDurations(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getPrimitiveDurations([I)[I");
    }

    public float getQFactor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getQFactor()F");
    }

    public float getResonantFrequency() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Vibrator;->getResonantFrequency()F");
    }

    public boolean hasAmplitudeControl() {
        return false;
    }

    public boolean hasVibrator() {
        return false;
    }

    public void vibrate(VibrationEffect arg0) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(VibrationEffect arg0, AudioAttributes arg1) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(VibrationEffect arg0, VibrationAttributes arg1) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(long arg0) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(long arg0, AudioAttributes arg1) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(long[] arg0, int arg1) {
        // Accepted and discarded without vibration hardware.
    }

    public void vibrate(long[] arg0, int arg1, AudioAttributes arg2) {
        // Accepted and discarded without vibration hardware.
    }
    }
