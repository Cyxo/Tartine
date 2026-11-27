package android.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** APK-independent parity tests for reflective {@link Property} accessors. */
class PropertyTest {

    public static final class Accessors {
        private float elevation;
        private boolean enabled;

        public float getElevation() {
            return elevation;
        }

        public void setElevation(float elevation) {
            this.elevation = elevation;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static final class FieldHolder {
        public int count;
    }

    public static final class ReadOnly {
        public float getElevation() {
            return 3f;
        }
    }

    @Test
    void getterAndSetterAccessorsAreResolved() {
        Property<Accessors, Float> property =
                Property.of(Accessors.class, Float.class, "elevation");
        Accessors target = new Accessors();

        property.set(target, 6f);

        assertEquals(6f, property.get(target), 0f);
        assertEquals("elevation", property.getName());
        assertEquals(Float.class, property.getType());
        assertFalse(property.isReadOnly());
    }

    @Test
    void booleanIsAccessorIsResolved() {
        Property<Accessors, Boolean> property =
                Property.of(Accessors.class, Boolean.class, "enabled");
        Accessors target = new Accessors();

        property.set(target, true);

        assertTrue(property.get(target));
    }

    @Test
    void publicFieldIsTheFallbackAccessor() {
        Property<FieldHolder, Integer> property =
                Property.of(FieldHolder.class, Integer.class, "count");
        FieldHolder target = new FieldHolder();

        property.set(target, 4);

        assertEquals(4, target.count);
        assertEquals(4, property.get(target));
    }

    @Test
    void missingSetterMakesThePropertyReadOnly() {
        Property<ReadOnly, Float> property =
                Property.of(ReadOnly.class, Float.class, "elevation");

        assertTrue(property.isReadOnly());
        assertEquals(3f, property.get(new ReadOnly()), 0f);
        assertThrows(UnsupportedOperationException.class,
                () -> property.set(new ReadOnly(), 8f));
    }

    @Test
    void missingOrMismatchedAccessorsAreRejected() {
        assertThrows(NoSuchPropertyException.class,
                () -> Property.of(Accessors.class, Float.class, "missing"));
        assertThrows(NoSuchPropertyException.class,
                () -> Property.of(Accessors.class, Integer.class, "elevation"));
    }
}
