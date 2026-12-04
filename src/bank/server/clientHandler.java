package bank.server;

import bank.common.Request;
import bank.common.RequestParser;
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
        String reply = null;
        boolean duplicate = false;

        if (r.hasId) {
            reply = cache.findOrReserve(r.id);
        }

        if (reply != null) {
            duplicate = true;
        } else {
            if (r.error != null) {
                reply = "ERR " + r.error;
            } else {
                try {
                    reply = bank.execute(r);
                } catch (Exception ex) {
                    Logger.getLogger(clientHandler.class.getName()).log(Level.SEVERE, null, ex);
                    reply = "ERR internal error";
                }
            }
            if (r.hasId) {
                cache.save(r.id, reply);
            }
        }

        logger.log(teller, r, reply, duplicate);
        return reply;
    }

    public void close() {
        try {
            s.close();
        } catch (IOException ex) {
            System.out.println("Error closing socket");
        }
    }
}
