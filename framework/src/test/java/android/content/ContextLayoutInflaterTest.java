package android.content;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.view.LayoutInflater;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** Public Context layout-inflater API used directly by fragment host callbacks. */
class ContextLayoutInflaterTest {

    @Test
    void layoutInflaterIsPublicAndCachedPerContext() throws NoSuchMethodException {
        assertTrue(Modifier.isPublic(Context.class
                .getMethod("getLayoutInflater").getModifiers()));

        Context context = new Context();
        LayoutInflater inflater = context.getLayoutInflater();

        assertSame(inflater, context.getLayoutInflater());
        assertSame(inflater, context.getSystemService(Context.LAYOUT_INFLATER_SERVICE));
    }

    /**
     * AOSP delegates {@code getLayoutInflater()} to
     * {@code getSystemService(LAYOUT_INFLATER_SERVICE)}. Fragment hosts ask
     * the activity through this method, so the override must win over the
     * base class cache (a themed activity answers its AppCompat-equipped
     * clone, never a bare root inflater).
     */
    @Test
    void layoutInflaterDelegatesToTheServiceOverride() {
        LayoutInflater themed = new LayoutInflater(new Context());
        Context activity = new Context() {
            @Override
            public Object getSystemService(String name) {
                if (LAYOUT_INFLATER_SERVICE.equals(name)) {
                    return themed;
                }
                return super.getSystemService(name);
            }
        };

        assertSame(themed, activity.getLayoutInflater());
        assertSame(themed, LayoutInflater.from(activity));
    }
}
