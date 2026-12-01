package tartine;

import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import tartine.tx.InstallProgress;

/**
 * Modeless Swing progress dialog for GUI installs.
 *
 * <p>The dialog opens before the guest thread starts the translation sweep
 * and closes when the sweep finishes. Swing work is marshalled to the AWT
 * event dispatch thread; the guest thread never touches components. The
 * dialog can be closed by the window manager but has no cancel action: a
 * half-written install would not be published anyway, and the sweep is
 * bounded by the app's class count.
 */
final class InstallProgressDialog implements InstallProgress {
    private static final Logger log =
            Logger.getLogger(InstallProgressDialog.class.getName());

    private final List<Image> icons;
    private final boolean headless =
            GraphicsEnvironment.isHeadless();

    private JDialog dialog;
    private JProgressBar bar;

    InstallProgressDialog(List<Image> icons) {
        this.icons = icons == null ? List.of() : List.copyOf(icons);
    }

    @Override
    public void start(String packageName, int total) {
        if (headless) {
            return;
        }
        onEdt(() -> {
            closeDialog();
            JLabel label = new JLabel(
                    "Installing " + packageName + " ...");
            label.setBorder(new EmptyBorder(16, 16, 8, 16));
            bar = new JProgressBar(0, Math.max(1, total));
            bar.setStringPainted(true);
            bar.setString("0 / " + total + " classes");
            bar.setIndeterminate(total <= 0);
            bar.setBorder(new EmptyBorder(0, 16, 16, 16));
            JPanel content = new JPanel(new BorderLayout());
            content.add(label, BorderLayout.NORTH);
            content.add(bar, BorderLayout.CENTER);
            dialog = new JDialog((Frame) null, "Tartine installation", false);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            dialog.setIconImages(icons);
            dialog.setContentPane(content);
            dialog.setResizable(false);
            dialog.pack();
            dialog.setLocationRelativeTo(null);
            dialog.setAlwaysOnTop(true);
            dialog.setVisible(true);
        });
    }

    @Override
    public void update(int completed, int total) {
        if (headless) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (bar == null) {
                return;
            }
            if (total <= 0) {
                bar.setIndeterminate(true);
                return;
            }
            bar.setIndeterminate(false);
            bar.setMaximum(total);
            bar.setValue(Math.min(completed, total));
            bar.setString(completed + " / " + total + " classes");
        });
    }

    @Override
    public void finish(boolean success) {
        if (headless) {
            return;
        }
        SwingUtilities.invokeLater(this::closeDialog);
    }

    private void closeDialog() {
        if (dialog != null) {
            dialog.dispose();
            dialog = null;
        }
        bar = null;
    }

    /** Runs on the EDT, waiting when the caller is the guest thread. */
    private static void onEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
            return;
        }
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException e) {
            log.log(Level.WARNING, "installation dialog failed", e);
        }
    }
}
