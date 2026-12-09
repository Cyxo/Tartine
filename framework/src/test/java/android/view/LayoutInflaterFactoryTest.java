package android.view;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.content.Context;
import android.util.AttributeSet;
import org.junit.jupiter.api.Test;

/**
 * AOSP {@code LayoutInflater} factory semantics: one factory per inflater,
 * and a clone may merge one more in front of the inherited factory (the
 * fragment manager's factory layered over AppCompat's view inflater).
 */
class LayoutInflaterFactoryTest {

    private static final class NamedFactory2 implements LayoutInflater.Factory2 {

        private final String name;

        NamedFactory2(String name) {
            this.name = name;
        }

        @Override
        public View onCreateView(View parent, String tag, Context context,
                AttributeSet attrs) {
            return name.equals(tag) ? new View(context) : null;
        }

        @Override
        public View onCreateView(String tag, Context context, AttributeSet attrs) {
            return name.equals(tag) ? new View(context) : null;
        }
    }

    @Test
    void setFactory2InstallsBothSlotsAndRefusesSecondFactory() {
        LayoutInflater inflater = new LayoutInflater(new Context());
        LayoutInflater.Factory2 factory = new NamedFactory2("first");

        inflater.setFactory2(factory);

        assertSame(factory, inflater.getFactory());
        assertSame(factory, inflater.getFactory2());
        assertThrows(IllegalStateException.class,
                () -> inflater.setFactory2(new NamedFactory2("second")));
        assertThrows(IllegalStateException.class,
                () -> inflater.setFactory(factory));
        assertThrows(NullPointerException.class,
                () -> new LayoutInflater(new Context()).setFactory2(null));
    }

    @Test
    void cloneMergesNewFactoryInFrontOfInheritedOne() {
        Context context = new Context();
        LayoutInflater original = new LayoutInflater(context);
        LayoutInflater.Factory2 existing = new NamedFactory2("existing");
        original.setFactory2(existing);

        LayoutInflater clone = original.cloneInContext(context);
        assertSame(existing, clone.getFactory2());
        clone.setFactory2(new NamedFactory2("incoming"));

        LayoutInflater.Factory2 merged = clone.getFactory2();
        assertNotNull(merged);
        assertSame(clone.getFactory(), merged);
        assertNotNull(merged.onCreateView(null, "incoming", context, null));
        assertNotNull(merged.onCreateView(null, "existing", context, null));
        assertNull(merged.onCreateView(null, "unknown", context, null));
        // The original keeps its single factory.
        assertSame(existing, original.getFactory2());
    }

    @Test
    void cloneMergesFactoryOverInheritedPlainFactory() {
        Context context = new Context();
        LayoutInflater original = new LayoutInflater(context);
        original.setFactory(new LayoutInflater.Factory() {
            @Override
            public View onCreateView(String tag, Context viewContext,
                    AttributeSet attrs) {
                return "existing".equals(tag) ? new View(viewContext) : null;
            }
        });

        LayoutInflater clone = original.cloneInContext(context);
        assertNull(clone.getFactory2());
        clone.setFactory(new NamedFactory2("incoming"));

        LayoutInflater.Factory merged = clone.getFactory();
        assertNotNull(merged);
        assertNull(clone.getFactory2());
        assertNotNull(merged.onCreateView("incoming", context, null));
        assertNotNull(merged.onCreateView("existing", context, null));
        assertNull(merged.onCreateView("unknown", context, null));
    }
}
