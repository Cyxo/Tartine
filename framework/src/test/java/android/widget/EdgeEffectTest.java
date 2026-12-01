package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.graphics.BlendMode;
import org.junit.jupiter.api.Test;

/** The overscroll state RecyclerView/NestedScrollView drive during a fling. */
class EdgeEffectTest {

    @Test
    void pullAccumulatesDistanceAndReleaseFinishes() {
        EdgeEffect effect = new EdgeEffect(new Context());
        assertTrue(effect.isFinished());
        assertEquals(0f, effect.getDistance());

        assertEquals(0.25f, effect.onPullDistance(0.25f, 0.5f));
        assertFalse(effect.isFinished());
        assertEquals(0.25f, effect.getDistance());

        effect.onRelease();
        assertTrue(effect.isFinished());
        assertEquals(0f, effect.getDistance());
    }

    @Test
    void pullDistanceClampsAndReportsOnlyTheConsumedPart() {
        EdgeEffect effect = new EdgeEffect(new Context());
        effect.onPull(0.75f);

        assertEquals(0.25f, effect.onPullDistance(0.5f, 0.5f));
        assertEquals(1f, effect.getDistance());
        assertEquals(0f, effect.onPullDistance(0.5f, 0.5f),
                "a fully pulled glow consumes nothing more");
    }

    @Test
    void absorbAndDrawLeaveNothingAnimating() {
        EdgeEffect effect = new EdgeEffect(new Context());
        effect.setSize(480, 96);

        // RecyclerView$ViewFlinger.absorbGlows path: must not crash and must
        // not claim a glow that the shell never draws.
        effect.onAbsorb(3000);
        assertTrue(effect.isFinished());

        effect.onPull(0.5f, 0.25f);
        assertFalse(effect.draw(null), "no glow raster, no repaint request");
        assertTrue(effect.isFinished());
        assertEquals(96, effect.getMaxHeight());
    }

    @Test
    void finishCancelsAnActivePull() {
        EdgeEffect effect = new EdgeEffect(new Context());
        effect.onPull(0.5f);

        effect.finish();

        assertTrue(effect.isFinished());
        assertEquals(0f, effect.getDistance());
    }

    @Test
    void colorAndBlendModeAreStored() {
        EdgeEffect effect = new EdgeEffect(new Context());
        assertEquals(EdgeEffect.DEFAULT_BLEND_MODE, effect.getBlendMode());

        effect.setColor(0xFF123456);
        effect.setBlendMode(BlendMode.SRC_OVER);

        assertEquals(0xFF123456, effect.getColor());
        assertEquals(BlendMode.SRC_OVER, effect.getBlendMode());
    }
}
