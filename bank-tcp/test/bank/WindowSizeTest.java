package bank;

import bank.client.ui.TellerFrame;
import bank.monitor.ui.MonitorFrame;
import bank.server.ui.ServerFrame;
import java.awt.Dimension;
import java.lang.reflect.InvocationTargetException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Checks that the three windows cannot stay smaller than their smallest size.
 * In NetBeans: right-click this file, then Run File (Shift+F6).
 * It needs a screen; the windows are not shown.
 */
public class WindowSizeTest {

    private static int failed = 0;
    private static int passed = 0;

    private static JFrame frame;

    public static void main(String[] args) {
        try {
            check("teller window", "teller", 900, 700);
            check("server window", "server", 900, 600);
            check("monitor window", "monitor", 900, 700);
        } catch (Exception ex) {
            Logger.getLogger(WindowSizeTest.class.getName()).log(Level.SEVERE, null, ex);
            failed++;
        }

        if (failed == 0) {
            System.out.println("ALL WINDOW TESTS PASSED (" + passed + " checks)");
        } else {
            System.out.println("FAILED CHECKS: " + failed + " (passed: " + passed + ")");
        }
        System.exit(failed);
    }

    private static void check(String what, final String which, int width, int height)
            throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                if (which.equals("teller")) {
                    frame = new TellerFrame();
                } else if (which.equals("server")) {
                    frame = new ServerFrame(1099, 500);
                } else {
                    frame = new MonitorFrame("localhost", 1099);
                }
                frame.addNotify();
                // what Windows does on a scaled screen: a smaller size gets through
                frame.setMinimumSize(new Dimension(1, 1));
                frame.setSize(500, 400);
            }
        });
        Thread.sleep(700);
        report(what + " goes back to " + width + "x" + height,
                frame.getWidth() == width && frame.getHeight() == height);

        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                frame.setSize(1300, 800);
            }
        });
        Thread.sleep(700);
        report(what + " can still be made larger",
                frame.getWidth() == 1300 && frame.getHeight() == 800);
        frame.dispose();
    }

    private static void report(String what, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + what);
        } else {
            System.out.println("FAIL  " + what);
            failed++;
        }
    }
}
