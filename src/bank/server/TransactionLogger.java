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

    public TransactionLogger(LogListener listener) {
        this.listener = listener;
    }

    public synchronized void log(String teller, Request r, String reply, boolean duplicate) {
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String result = reply;
        if (duplicate) {
            result = "DUPLICATE, " + reply;
        }
        String line = "[" + time + "] " + teller + " | " + r.idText + " | " + r.command
                + " | " + r.target + " | " + r.amountText + " | " + result;

        System.out.println(line);

        try {
            PrintWriter file = new PrintWriter(new FileWriter("transactions.log", true));
            file.println(line);
            file.close();
        } catch (IOException ex) {
            Logger.getLogger(TransactionLogger.class.getName()).log(Level.SEVERE, null, ex);
        }

        if (listener != null) {
            listener.lineLogged(line, reply, duplicate);
        }
    }
}
