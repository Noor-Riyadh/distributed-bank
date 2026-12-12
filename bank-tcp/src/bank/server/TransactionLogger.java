package bank.server;

import bank.common.Request;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes one line per request to the screen and to transactions.log
 * (Task 4.A). log() is synchronized so lines from different tellers are
 * never mixed.
 */
public class TransactionLogger {

    private LogListener listener;

    private TransactionList transactions;

    public TransactionLogger(LogListener listener, TransactionList transactions) {
        this.listener = listener;
        this.transactions = transactions;
    }

    public synchronized void log(String teller, Request r, String reply, boolean duplicate) {
        String result = reply;
        if (duplicate) {
            result = "DUPLICATE, " + reply;
        }
        String line = time() + teller + " | " + r.idText + " | " + r.command
                + " | " + r.target + " | " + r.amountText + " | " + result;

        System.out.println(line);
        boolean saved = save(line);
        // the same line for the monitor, in the same order (Part 2, Task 3.A)
        transactions.add(line);

        if (listener != null) {
            listener.lineLogged(line, reply, duplicate);
            if (!saved) {
                listener.logFileFailed(line);
            }
        }
    }

    /**
     * The server's own line about an alert. It goes to the screen and the file,
     * not to the shared list, which holds the request lines.
     */
    public synchronized void alert(String text) {
        String line = time() + "ALERT " + text;
        System.out.println(line);
        boolean saved = save(line);

        if (listener != null) {
            listener.alertLogged(line);
            if (!saved) {
                listener.logFileFailed(line);
            }
        }
    }

    /** "[HH:mm:ss] " */
    private String time() {
        return "[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] ";
    }

    private boolean save(String line) {
        boolean saved = false;
        try {
            PrintWriter file = new PrintWriter(new FileWriter("transactions.log", true));
            file.println(line);
            // PrintWriter never throws on a failed write, it only remembers it
            saved = !file.checkError();
            file.close();
        } catch (IOException ex) {
            Logger.getLogger(TransactionLogger.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (!saved) {
            System.out.println("WARNING: the line above was NOT saved to transactions.log");
        }
        return saved;
    }
}
