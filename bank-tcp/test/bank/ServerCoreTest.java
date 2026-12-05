package bank;

import bank.client.TellerConnection;
import bank.server.Bank;
import bank.server.LogListener;
import bank.server.ReplyCache;
import bank.server.server;
import java.io.IOException;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tests the implemented part of the server over real sockets.
 * In NetBeans: right-click this file, then Run File (Shift+F6).
 * It uses port 8765 and adds lines to transactions.log.
 */
public class ServerCoreTest {

    public static int PORT = 8765;
    public static int failed = 0;

    public static void main(String[] args) {
        try {
            Bank bank = new Bank();
            LineCollector lines = new LineCollector();
            server bankServer = new server(ServerCoreTest.PORT, bank, new ReplyCache(), lines);
            bankServer.start();

            concurrentWithdrawals(bank, lines);
            oneReplyAndOneLogLinePerRequest(lines);
            badInputKeepsConnectionOpen(lines);
            helloIsOptional(lines);

            bankServer.stopServer();
        } catch (Exception ex) {
            Logger.getLogger(ServerCoreTest.class.getName()).log(Level.SEVERE, null, ex);
            failed++;
        }

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED");
        } else {
            System.out.println("FAILED CHECKS: " + failed);
        }
    }

    /** 50 tellers each try to withdraw 100 from account 1001, which has 1000. */
    private static void concurrentWithdrawals(Bank bank, LineCollector lines)
            throws IOException, InterruptedException {
        int before = lines.size();
        ArrayList<Withdrawer> tellers = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            tellers.add(new Withdrawer(i + 1));
        }
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).start();
        }

        int ok = 0;
        int refused = 0;
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).join();
            String reply = tellers.get(i).reply;
            if (reply.split(" ")[0].equals("OK")) {
                ok++;
            } else if (reply.equals("ERR insufficient funds")) {
                refused++;
            }
        }
        check("exactly 10 withdrawals succeed (got " + ok + ")", ok == 10);
        check("the other 40 are refused (got " + refused + ")", refused == 40);
        check("balance ends at 0, never negative",
                bank.findAccount(1001).getBalance() == 0);
        check("50 requests wrote 50 log lines", lines.size() - before == 50);
    }

    private static void oneReplyAndOneLogLinePerRequest(LineCollector lines)
            throws IOException {
        TellerConnection teller = new TellerConnection();
        teller.connect("localhost", ServerCoreTest.PORT, "");
        int before = lines.size();

        // each reply must belong to its own request, so none is missing or extra
        expect(teller, "REQ 201 BALANCE 1002", "OK 500");
        expect(teller, "REQ 202 DEPOSIT 1002 250", "OK 750");
        expect(teller, "REQ 203 WITHDRAW 1002 50", "OK 700");
        expect(teller, "REQ 204 WITHDRAW 1002 900", "ERR insufficient funds");
        expect(teller, "REQ 205 TRANSFER 1001 1002 300", "ERR not implemented yet");
        expect(teller, "REQ 206 HISTORY 1002 5", "ERR not implemented yet");
        expect(teller, "REQ 207 BALANCE 1002", "OK 700");

        check("7 requests wrote 7 log lines", lines.size() - before == 7);
        check("log line format of a transfer", lines.hasText(before + 4,
                " | 205 | TRANSFER | 1001>1002 | 300 | ERR not implemented yet"));
        check("log line format of a balance", lines.hasText(before,
                " | 201 | BALANCE | 1002 | - | OK 500"));
        teller.close();
    }

    private static void badInputKeepsConnectionOpen(LineCollector lines) throws IOException {
        TellerConnection teller = new TellerConnection();
        teller.connect("localhost", ServerCoreTest.PORT, "");
        int before = lines.size();

        expect(teller, "", "ERR bad request");
        expect(teller, "hello", "ERR bad request");
        expect(teller, "REQ", "ERR bad request");
        expect(teller, "REQ abc BALANCE 1002", "ERR bad request");
        expect(teller, "REQ 301 FLY 1002", "ERR bad request");
        expect(teller, "REQ 302 BALANCE", "ERR bad request");
        expect(teller, "REQ 303 BALANCE abc", "ERR bad request");
        expect(teller, "REQ 304 BALANCE 9999", "ERR unknown account");
        expect(teller, "REQ 305 DEPOSIT 1002 -5", "ERR invalid amount");
        expect(teller, "REQ 306 DEPOSIT 1002 0", "ERR invalid amount");
        expect(teller, "REQ 307 WITHDRAW 1002 ten", "ERR invalid amount");
        expect(teller, "REQ 308 DEPOSIT 1002 9223372036854775807", "ERR invalid amount");
        expect(teller, "REQ 309 HISTORY 1002 0", "ERR bad request");
        expect(teller, "REQ 310  BALANCE 1002", "ERR bad request");
        expect(teller, "REQ 311 BALANCE 1002\nfake line", "ERR bad request");
        expect(teller, "HELLO late", "ERR bad request");
        expect(teller, "REQ 312 BALANCE 1002", "OK 700");

        check("17 requests wrote 17 log lines", lines.size() - before == 17);
        check("no log line contains a line break", lines.noLineBreaks());
        teller.close();
    }

    private static void helloIsOptional(LineCollector lines) throws IOException {
        TellerConnection named = new TellerConnection();
        named.connect("localhost", ServerCoreTest.PORT, "cairo");
        expect(named, "REQ 401 BALANCE 1003", "OK 2000");
        check("HELLO name appears in the log",
                lines.teller(lines.size() - 1).equals("cairo"));
        named.close();

        TellerConnection unnamed = new TellerConnection();
        unnamed.connect("localhost", ServerCoreTest.PORT, "");
        expect(unnamed, "REQ 402 BALANCE 1003", "OK 2000");
        check("without HELLO the server names the teller teller-N",
                lines.teller(lines.size() - 1).split("-")[0].equals("teller"));
        unnamed.close();
    }

    private static void expect(TellerConnection teller, String request, String reply)
            throws IOException {
        String actual = teller.send(request);
        check("'" + request + "' -> " + actual, actual.equals(reply));
    }

    private static void check(String what, boolean passed) {
        if (passed) {
            System.out.println("PASS  " + what);
        } else {
            System.out.println("FAIL  " + what);
            failed++;
        }
    }

}

class Withdrawer extends Thread {

    private int id;
    private TellerConnection connection = new TellerConnection();
    String reply = "";

    Withdrawer(int id) throws IOException {
        this.id = id;
        connection.connect("localhost", ServerCoreTest.PORT, "");
    }

    @Override
    public void run() {
        try {
            reply = connection.send("REQ " + id + " WITHDRAW 1001 100");
        } catch (IOException ex) {
            System.out.println("Teller " + id + " failed: " + ex.getMessage());
        }
        connection.close();
    }
}

/** Keeps the log lines so the test can count them. */
class LineCollector implements LogListener {

    private ArrayList<String> lines = new ArrayList<>();

    @Override
    public synchronized void lineLogged(String line, String reply, boolean duplicate) {
        lines.add(line);
    }

    @Override
    public void tellersChanged(int count) {
    }

    synchronized int size() {
        return lines.size();
    }

    synchronized boolean hasText(int index, String ending) {
        String line = lines.get(index);
        String[] words = line.split(" ");
        return line.equals(words[0] + " " + words[1] + ending);
    }

    // "[10:01:15] teller-1 | ..." -> "teller-1"
    synchronized String teller(int index) {
        return lines.get(index).split(" ")[1];
    }

    synchronized boolean noLineBreaks() {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).split("\n").length != 1) {
                return false;
            }
        }
        return true;
    }
}
