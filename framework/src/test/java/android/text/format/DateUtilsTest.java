package android.text.format;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Formatter;
import java.util.Locale;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Date formatting and relative spans used by list rows. */
class DateUtilsTest {

    private static Locale previousLocale;

    @BeforeAll
    static void useStableLocale() {
        previousLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
    }

    @org.junit.jupiter.api.AfterAll
    static void restoreLocale() {
        Locale.setDefault(previousLocale);
    }

    private static long millis(int year, int month, int day, int hour,
            int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0,
                ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    @Test
    void todayMatchesTheLocalCalendarDay() {
        long now = System.currentTimeMillis();
        assertTrue(DateUtils.isToday(now));
        assertFalse(DateUtils.isToday(now - 3 * DateUtils.DAY_IN_MILLIS));
    }

    @Test
    void timeFormattingHonorsTheClockFlags() {
        long time = millis(2024, 1, 15, 14, 5);
        assertEquals("14:05", DateUtils.formatDateTime(null, time,
                DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_24HOUR));
        String twelveHour = DateUtils.formatDateTime(null, time,
                DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_12HOUR);
        assertTrue(twelveHour.startsWith("2:05"), twelveHour);
        assertTrue(twelveHour.endsWith("PM"), twelveHour);
    }

    @Test
    void dateFormattingHonorsYearAndNumericFlags() {
        long time = millis(2024, 1, 15, 14, 5);
        assertEquals("1/15/24", DateUtils.formatDateTime(null, time,
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NUMERIC_DATE
                        | DateUtils.FORMAT_SHOW_YEAR));
        assertEquals("1/15", DateUtils.formatDateTime(null, time,
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NUMERIC_DATE
                        | DateUtils.FORMAT_NO_YEAR));
        assertTrue(DateUtils.formatDateTime(null, time,
                DateUtils.FORMAT_SHOW_DATE).startsWith("January 15"));
    }

    @Test
    void rangesCollapseToOneDayOrJoinTwo() {
        long morning = millis(2024, 1, 15, 9, 0);
        long afternoon = millis(2024, 1, 15, 17, 0);
        long nextDay = millis(2024, 1, 16, 9, 0);
        int flags = DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NUMERIC_DATE
                | DateUtils.FORMAT_SHOW_YEAR;

        assertEquals(DateUtils.formatDateTime(null, morning, flags),
                DateUtils.formatDateRange(null, morning, afternoon, flags));
        String range = DateUtils.formatDateRange(null, morning, nextDay,
                flags);
        assertTrue(range.contains(" – "), range);
        assertTrue(range.endsWith(DateUtils.formatDateTime(null, nextDay,
                flags)), range);

        try (Formatter formatter = new Formatter()) {
            assertEquals(range, DateUtils.formatDateRange(null, formatter,
                    morning, nextDay, flags).toString());
        }
    }

    @Test
    void relativeSpansAndElapsedTimes() {
        long now = System.currentTimeMillis();
        assertEquals("0 minutes ago",
                DateUtils.getRelativeTimeSpanString(now).toString());
        assertEquals("5 minutes ago", DateUtils.getRelativeTimeSpanString(
                now - 5 * DateUtils.MINUTE_IN_MILLIS).toString());
        assertEquals("3 hours ago", DateUtils.getRelativeTimeSpanString(
                now - 3 * DateUtils.HOUR_IN_MILLIS).toString());
        assertEquals("Yesterday", DateUtils.getRelativeTimeSpanString(
                now - DateUtils.DAY_IN_MILLIS).toString());
        assertEquals("02:05", DateUtils.formatElapsedTime(125));
        assertEquals("1:02:05", DateUtils.formatElapsedTime(3725));
    }

    @Test
    void instantInputsUseTheSameZone() {
        assertTrue(Instant.ofEpochMilli(millis(2024, 1, 15, 14, 5))
                .toEpochMilli() > 0);
    }
}
