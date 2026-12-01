package tartine;

import java.io.PrintStream;
import java.util.Locale;
import tartine.tx.InstallProgress;

/**
 * Single-line console progress bar for the first-run installation sweep.
 *
 * <p>The bar redraws in place with a carriage return, so a long install stays
 * one line instead of flooding the terminal. Updates are throttled to whole
 * percent steps; {@link #finish} always ends the line. {@code enabled} is
 * false for non-interactive runs, {@code --no-progress}, and
 * {@code install.progress=false}, which keeps automated output free of bar
 * characters.
 */
final class ConsoleInstallProgress implements InstallProgress {
    private static final int BAR_WIDTH = 24;

    private final PrintStream out;
    private final boolean enabled;

    private String packageName = "";
    private int total;
    private int lastPercent = -1;
    private boolean started;

    ConsoleInstallProgress(PrintStream out, boolean enabled) {
        this.out = out;
        this.enabled = enabled;
    }

    @Override
    public void start(String appPackage, int classTotal) {
        if (!enabled) {
            return;
        }
        packageName = appPackage == null ? "" : appPackage;
        total = Math.max(0, classTotal);
        started = true;
        lastPercent = -1;
        draw(0, total);
    }

    @Override
    public void update(int completed, int classTotal) {
        if (!enabled || !started) {
            return;
        }
        total = Math.max(0, classTotal);
        int percent = percent(completed, total);
        if (percent == lastPercent) {
            return;
        }
        draw(completed, total);
    }

    @Override
    public void finish(boolean success) {
        if (!enabled || !started) {
            return;
        }
        if (success) {
            lastPercent = -1;
            draw(total, total);
        }
        out.println();
        out.flush();
        started = false;
        lastPercent = -1;
    }

    private void draw(int completed, int total) {
        int percent = percent(completed, total);
        lastPercent = percent;
        int filled = total <= 0 ? BAR_WIDTH
                : (int) Math.round((double) Math.min(completed, total)
                        * BAR_WIDTH / total);
        StringBuilder line = new StringBuilder(BAR_WIDTH + 64);
        line.append('\r').append("Installing ").append(packageName)
                .append(" [");
        for (int index = 0; index < BAR_WIDTH; index++) {
            if (index < filled) {
                line.append('=');
            } else if (index == filled) {
                line.append('>');
            } else {
                line.append(' ');
            }
        }
        line.append("] ");
        if (percent < 10) {
            line.append("  ");
        } else if (percent < 100) {
            line.append(' ');
        }
        line.append(percent).append("% ")
                .append(String.format(Locale.ROOT, "%d/%d", completed, total));
        out.print(line);
        out.flush();
    }

    private static int percent(int completed, int total) {
        if (total <= 0) {
            return 100;
        }
        long scaled = (long) Math.min(completed, total) * 100L / total;
        return (int) scaled;
    }
}
