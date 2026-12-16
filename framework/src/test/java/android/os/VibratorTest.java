package android.os;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Context;
import org.junit.jupiter.api.Test;

/** A host without vibration hardware still supplies the Android service. */
class VibratorTest {

    @Test
    void contextSuppliesNonThrowingNoHardwareVibrator() {
        Context context = new Context();
        Vibrator vibrator = (Vibrator) context.getSystemService(
                Context.VIBRATOR_SERVICE);

        assertSame(vibrator, context.getSystemService(Vibrator.class));
        assertFalse(vibrator.hasVibrator());
        assertFalse(vibrator.hasAmplitudeControl());
        assertDoesNotThrow(() -> vibrator.vibrate(35));
        assertDoesNotThrow(() -> vibrator.vibrate(new long[] {0, 10}, -1));
        assertDoesNotThrow(vibrator::cancel);
    }
}
