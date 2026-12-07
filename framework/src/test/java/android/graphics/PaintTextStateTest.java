package android.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.os.LocaleList;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Text locale and alignment state on Paint follows AOSP's contracts. */
class PaintTextStateTest {

    @Test
    void localeDefaultsToTheSystemLocale() {
        Paint paint = new Paint();
        assertEquals(Locale.getDefault(), paint.getTextLocale());
        assertEquals(LocaleList.getDefault(), paint.getTextLocales());
    }

    @Test
    void setTextLocaleReplacesTheLocaleList() {
        Paint paint = new Paint();
        paint.setTextLocale(Locale.CANADA);
        assertEquals(Locale.CANADA, paint.getTextLocale());
        assertEquals(1, paint.getTextLocales().size());
        assertEquals(Locale.CANADA, paint.getTextLocales().get(0));
    }

    @Test
    void setTextLocalesKeepsTheList() {
        Paint paint = new Paint();
        LocaleList locales = new LocaleList(Locale.CANADA, Locale.FRANCE);
        paint.setTextLocales(locales);
        assertSame(locales, paint.getTextLocales());
        assertEquals(Locale.CANADA, paint.getTextLocale());
    }

    @Test
    void rejectsMissingLocales() {
        Paint paint = new Paint();
        assertThrows(IllegalArgumentException.class,
                () -> paint.setTextLocale(null));
        assertThrows(IllegalArgumentException.class,
                () -> paint.setTextLocales(null));
        assertThrows(IllegalArgumentException.class,
                () -> paint.setTextLocales(new LocaleList()));
    }

    @Test
    void alignmentDefaultsToLeft() {
        Paint paint = new Paint();
        assertEquals(Paint.Align.LEFT, paint.getTextAlign());
        paint.setTextAlign(Paint.Align.CENTER);
        assertEquals(Paint.Align.CENTER, paint.getTextAlign());
    }

    @Test
    void copyConstructorCarriesTextState() {
        Paint source = new Paint();
        source.setTextLocale(Locale.FRANCE);
        source.setTextAlign(Paint.Align.RIGHT);

        Paint copy = new Paint(source);
        assertEquals(Locale.FRANCE, copy.getTextLocale());
        assertEquals(Paint.Align.RIGHT, copy.getTextAlign());

        Paint assigned = new Paint();
        assigned.set(source);
        assertEquals(Locale.FRANCE, assigned.getTextLocale());
        assertEquals(Paint.Align.RIGHT, assigned.getTextAlign());
    }
}
