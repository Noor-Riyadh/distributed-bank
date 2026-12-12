package bank.server;

import bank.common.Request;
import bank.common.RequestParser;
import bank.common.Settings;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One thread for each connected teller (Task 1.A). It reads one request,
 * sends exactly one reply, then reads the next request (Task 1.B).
 */
public class clientHandler extends Thread {

    private Socket s;
    private String teller;
    private server owner;
    private Bank bank;
    private ReplyCache cache;
    private TransactionLogger logger;

    public clientHandler(Socket s, String teller, server owner, Bank bank,
            ReplyCache cache, TransactionLogger logger) {
        this.s = s;
        this.teller = teller;
        this.owner = owner;
        this.bank = bank;
        this.cache = cache;
        this.logger = logger;
    }

    @Override
    public void run() {
        try {
            DataInputStream receive = new DataInputStream(s.getInputStream());
            DataOutputStream send = new DataOutputStream(s.getOutputStream());

            boolean first = true;
            while (true) {
                String msg = receive.readUTF();

                // HELLO name is optional, allowed only as the first message,
                // and gets no reply
                if (first) {
                    first = false;
                    String name = RequestParser.helloName(msg);
                    if (name != null) {
                        teller = name;
                        continue;
                    }
                }

                String reply = process(msg);
                send.writeUTF(reply);
                send.flush();
            }
        } catch (IOException ex) {
            System.out.println(teller + " disconnected");
        } finally {
            owner.removeClient(this);
            close();
        }
    }

    /** Handles one request, writes its log line and returns its reply. */
    private String process(String msg) {
        Request r = RequestParser.parse(msg);

        // without a readable id there is nothing to remember
        if (!r.hasId) {
            String reply = run(r);
            logger.log(teller, r, reply, false);
            return reply;
        }

        ReplyEntry entry = cache.entry(r.id);
        String reply;
        // only one thread at a time for this id (Task 3.A)
        synchronized (entry) {
            boolean duplicate = true;
            if (entry.reply == null) {
                duplicate = false;
                entry.reply = run(r);
            }
            // logged inside the lock: the first line comes before its duplicates
            logger.log(teller, r, entry.reply, duplicate);
            reply = entry.reply;
        }
        // here no account lock and no entry lock is held (Part 2, Task 2.B)
        if (r.largeCount > Settings.LARGE_ALLOWED) {
            alert(r.account, r.largeCount);
        }
        return reply;
    }

    private void alert(long account, long count) {
        String what = count + " large withdrawals within 1 hour";
        logger.alert("account " + account + ": " + what);
        bank.getAlerts().send("account " + account + " - " + what);
    }

    private String run(Request r) {
        if (r.error != null) {
            return "ERR " + r.error;
        }
        try {
            return bank.execute(r);
        } catch (Exception ex) {
            Logger.getLogger(clientHandler.class.getName()).log(Level.SEVERE, null, ex);
            return "ERR internal error";
        }
    }

    public void close() {
        try {
            s.close();
        } catch (IOException ex) {
            System.out.println("Error closing socket");
        }
    }
}
