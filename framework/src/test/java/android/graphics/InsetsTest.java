package android.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** The value arithmetic Compose and the insets model rely on. */
class InsetsTest {

    @Test
    void noneIsTheSharedZeroInstance() {
        assertSame(Insets.NONE, Insets.of(0, 0, 0, 0));
        assertSame(Insets.NONE, Insets.of(new Rect(0, 0, 0, 0)));
        assertEquals(0, Insets.NONE.describeContents());
    }

    @Test
    void arithmeticAndEqualityFollowAosp() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(10, 20, 30, 40);

        assertEquals(Insets.of(11, 22, 33, 44), Insets.add(a, b));
        assertEquals(Insets.of(9, 18, 27, 36), Insets.subtract(b, a));
        assertEquals(Insets.of(10, 20, 30, 40), Insets.max(a, b));
        assertEquals(Insets.of(1, 2, 3, 4), Insets.min(a, b));
        assertEquals(Insets.of(1, 2, 3, 4), Insets.of(new Rect(1, 2, 3, 4)));
        assertEquals(a, Insets.of(1, 2, 3, 4));
        assertEquals(a.hashCode(), Insets.of(1, 2, 3, 4).hashCode());
    }
}
