package android.text.format;

import android.content.Context;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.Locale;

/**
 * AOSP DateUtils on the desktop JVM: localized date/time formatting and the
 * relative ("3 hours ago") strings lists show. Uses the host's default time
 * zone and locale, like the device would use its own.
 */
public class DateUtils {

    public static final String ABBREV_MONTH_FORMAT = "%b";
    public static final String ABBREV_WEEKDAY_FORMAT = "%a";
    public static final long DAY_IN_MILLIS = 86400000L;
    public static final int FORMAT_12HOUR = 64;
    public static final int FORMAT_24HOUR = 128;
    public static final int FORMAT_ABBREV_ALL = 524288;
    public static final int FORMAT_ABBREV_MONTH = 65536;
    public static final int FORMAT_ABBREV_RELATIVE = 262144;
    public static final int FORMAT_ABBREV_TIME = 16384;
    public static final int FORMAT_ABBREV_WEEKDAY = 32768;
    public static final int FORMAT_CAP_AMPM = 256;
    public static final int FORMAT_CAP_MIDNIGHT = 4096;
    public static final int FORMAT_CAP_NOON = 1024;
    public static final int FORMAT_CAP_NOON_MIDNIGHT = 5120;
    public static final int FORMAT_NO_MIDNIGHT = 2048;
    public static final int FORMAT_NO_MONTH_DAY = 32;
    public static final int FORMAT_NO_NOON = 512;
    public static final int FORMAT_NO_NOON_MIDNIGHT = 2560;
    public static final int FORMAT_NO_YEAR = 8;
    public static final int FORMAT_NUMERIC_DATE = 131072;
    public static final int FORMAT_SHOW_DATE = 16;
    public static final int FORMAT_SHOW_TIME = 1;
    public static final int FORMAT_SHOW_WEEKDAY = 2;
    public static final int FORMAT_SHOW_YEAR = 4;
    public static final int FORMAT_UTC = 8192;
    public static final long HOUR_IN_MILLIS = 3600000L;
    public static final String HOUR_MINUTE_24 = "%H:%M";
    public static final int LENGTH_LONG = 10;
    public static final int LENGTH_MEDIUM = 20;
    public static final int LENGTH_SHORT = 30;
    public static final int LENGTH_SHORTER = 40;
    public static final int LENGTH_SHORTEST = 50;
    public static final long MINUTE_IN_MILLIS = 60000L;
    public static final String MONTH_DAY_FORMAT = "%-d";
    public static final String MONTH_FORMAT = "%B";
    public static final String NUMERIC_MONTH_FORMAT = "%m";
    public static final long SECOND_IN_MILLIS = 1000L;
    public static final String WEEKDAY_FORMAT = "%A";
    public static final long WEEK_IN_MILLIS = 604800000L;
    public static final String YEAR_FORMAT = "%Y";
    public static final String YEAR_FORMAT_TWO_DIGITS = "%g";
    public static final long YEAR_IN_MILLIS = 31449600000L;

    public DateUtils() {
    }

    /** AOSP isToday: same local calendar day as right now. */
    public static boolean isToday(long millis) {
        ZonedDateTime date = Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault());
        return date.toLocalDate().equals(ZonedDateTime.now().toLocalDate());
    }

    /** AOSP formatDateTime: honors the SHOW_/ABBREV_/12H/24H flag set. */
    public static String formatDateTime(Context context, long millis,
            int flags) {
        return format(millis, flags, ZoneId.systemDefault());
    }

    public static Formatter formatDateRange(Context context,
            Formatter formatter, long startMillis, long endMillis, int flags) {
        return formatDateRange(context, formatter, startMillis, endMillis,
                flags, null);
    }

    /**
     * AOSP formatDateRange: a single day formats once, otherwise the two
     * endpoints are joined into a range.
     */
    public static Formatter formatDateRange(Context context,
            Formatter formatter, long startMillis, long endMillis, int flags,
            String timezone) {
        ZoneId zone = timezone == null ? ZoneId.systemDefault()
                : ZoneId.of(timezone);
        String range = formatDateRange(context, startMillis, endMillis, flags,
                zone);
        formatter.format("%s", range);
        return formatter;
    }

    public static String formatDateRange(Context context, long startMillis,
            long endMillis, int flags) {
        return formatDateRange(context, startMillis, endMillis, flags,
                ZoneId.systemDefault());
    }

    private static String formatDateRange(Context context, long startMillis,
            long endMillis, int flags, ZoneId zone) {
        ZonedDateTime start = Instant.ofEpochMilli(startMillis).atZone(zone);
        ZonedDateTime end = Instant.ofEpochMilli(endMillis).atZone(zone);
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return format(startMillis, flags, zone);
        }
        return format(startMillis, flags, zone) + " – "
                + format(endMillis, flags, zone);
    }

    /** AOSP relative span with the current time and minute resolution. */
    public static CharSequence getRelativeTimeSpanString(long time) {
        return getRelativeTimeSpanString(time, System.currentTimeMillis(),
                MINUTE_IN_MILLIS);
    }

    public static CharSequence getRelativeTimeSpanString(long time,
            long now, long minResolution) {
        long duration = Math.abs(now - time);
        boolean past = time <= now;
        if (duration < MINUTE_IN_MILLIS) {
            return past ? "0 minutes ago" : "in 0 minutes";
        }
        if (duration < HOUR_IN_MILLIS) {
            long minutes = duration / MINUTE_IN_MILLIS;
            return past ? minutes + " minutes ago" : "in " + minutes
                    + " minutes";
        }
        if (duration < DAY_IN_MILLIS) {
            long hours = duration / HOUR_IN_MILLIS;
            return past ? hours + " hours ago" : "in " + hours + " hours";
        }
        if (duration < 2 * DAY_IN_MILLIS) {
            return past ? "Yesterday" : "Tomorrow";
        }
        if (duration < WEEK_IN_MILLIS) {
            long days = duration / DAY_IN_MILLIS;
            return past ? days + " days ago" : "in " + days + " days";
        }
        return format(time, FORMAT_SHOW_DATE | FORMAT_NUMERIC_DATE,
                ZoneId.systemDefault());
    }

    public static CharSequence getRelativeTimeSpanString(Context context,
            long millis) {
        return getRelativeTimeSpanString(millis);
    }

    public static CharSequence getRelativeTimeSpanString(Context context,
            long millis, boolean withPreposition) {
        return getRelativeTimeSpanString(millis);
    }

    /** AOSP relative day plus clock time ("Yesterday, 14:03"). */
    public static CharSequence getRelativeDateTimeString(Context context,
            long millis, long minResolution, int flags) {
        return getRelativeDateTimeString(context, millis,
                System.currentTimeMillis(), minResolution, flags);
    }

    public static CharSequence getRelativeDateTimeString(Context context,
            long millis, long now, long minResolution, int flags) {
        Object span = getRelativeTimeSpanString(millis, now, minResolution);
        if (isToday(millis) || (now - millis) < 2 * DAY_IN_MILLIS) {
            return span + ", " + format(millis, FORMAT_SHOW_TIME,
                    ZoneId.systemDefault());
        }
        return span.toString();
    }

    /** AOSP formatElapsedTime: H:MM:SS for hours, MM:SS below one hour. */
    public static String formatElapsedTime(long elapsedSeconds) {
        return formatElapsedTime(new StringBuilder(), elapsedSeconds);
    }

    public static String formatElapsedTime(StringBuilder recycle,
            long elapsedSeconds) {
        long hours = elapsedSeconds / 3600;
        long minutes = (elapsedSeconds % 3600) / 60;
        long seconds = elapsedSeconds % 60;
        recycle.setLength(0);
        if (hours > 0) {
            recycle.append(hours).append(':');
        }
        if (minutes < 10) {
            recycle.append('0');
        }
        recycle.append(minutes).append(':');
        if (seconds < 10) {
            recycle.append('0');
        }
        recycle.append(seconds);
        return recycle.toString();
    }

    private static String format(long millis, int flags, ZoneId zone) {
        ZonedDateTime time = Instant.ofEpochMilli(millis).atZone(zone);
        Locale locale = Locale.getDefault();
        boolean showDate = (flags & FORMAT_SHOW_DATE) != 0;
        boolean showTime = (flags & FORMAT_SHOW_TIME) != 0;
        boolean showWeekday = (flags & FORMAT_SHOW_WEEKDAY) != 0;
        boolean numeric = (flags & FORMAT_NUMERIC_DATE) != 0;
        boolean abbrev = (flags & (FORMAT_ABBREV_ALL
                | FORMAT_ABBREV_MONTH)) != 0;
        boolean includeYear = (flags & FORMAT_SHOW_YEAR) != 0
                || ((flags & FORMAT_NO_YEAR) == 0
                        && time.getYear() != ZonedDateTime.now().getYear());
        List<String> parts = new ArrayList<>();
        if (showWeekday) {
            parts.add(time.format(DateTimeFormatter.ofPattern(
                    abbrev ? "EEE" : "EEEE", locale)));
        }
        if (showDate) {
            String pattern;
            if (numeric) {
                pattern = includeYear ? "M/d/yy" : "M/d";
            } else {
                pattern = (abbrev ? "MMM d" : "MMMM d")
                        + (includeYear ? ", yyyy" : "");
            }
            parts.add(time.format(DateTimeFormatter.ofPattern(pattern,
                    locale)));
        }
        if (showTime) {
            boolean twentyFourHour = (flags & FORMAT_24HOUR) != 0;
            parts.add(time.format(DateTimeFormatter.ofPattern(
                    twentyFourHour ? "HH:mm" : "h:mm a", locale)));
        }
        return String.join(", ", parts);
    }
}
