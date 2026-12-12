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
 * Tests the server and the teller connection over real sockets.
 * In NetBeans: right-click this file, then Run File (Shift+F6).
 * It uses ports 8765 to 8772 and adds lines to transactions.log.
 */
public class ServerCoreTest {

    public static int failed = 0;
    private static int passed = 0;

    public static void main(String[] args) {
        try {
            concurrentWithdrawals(8765);
            oneReplyAndOneLogLinePerRequest(8766);
            transfers(8767);
            history(8768);
            exampleFromTheProjectSheet(8769);
            duplicates(8770);
            droppedConnection(8771);
            severalTellers(8772);
        } catch (Exception ex) {
            Logger.getLogger(ServerCoreTest.class.getName()).log(Level.SEVERE, null, ex);
            failed++;
        }

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED (" + passed + " checks)");
        } else {
            System.out.println("FAILED CHECKS: " + failed + " (passed: " + passed + ")");
        }
    }

    /** 50 tellers each try to withdraw 100 from account 1001, which has 1000. */
    private static void concurrentWithdrawals(int port) throws Exception {
        title("50 simultaneous withdrawals");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);

        ArrayList<Sender> tellers = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            tellers.add(new Sender(port, "REQ " + (i + 1) + " WITHDRAW 1001 100"));
        }
        runAll(tellers);

        int ok = 0;
        int refused = 0;
        for (int i = 0; i < tellers.size(); i++) {
            String reply = tellers.get(i).reply;
            if (reply.split(" ")[0].equals("OK")) {
                ok++;
            } else if (reply.equals("ERR insufficient funds")) {
                refused++;
            }
        }
        check("exactly 10 withdrawals succeed (got " + ok + ")", ok == 10);
        check("the other 40 are refused (got " + refused + ")", refused == 40);
        check("balance ends at 0, never negative", balance(bank, 1001) == 0);
        check("50 requests wrote 50 log lines", lines.size() == 50);
        bankServer.stopServer();
    }

    private static void oneReplyAndOneLogLinePerRequest(int port) throws Exception {
        title("one reply and one log line per request, bad input");
        LineCollector lines = new LineCollector();
        server bankServer = start(port, new Bank(), lines);
        TellerConnection teller = connect(port, "");

        // each reply must belong to its own request, so none is missing or extra
        expect(teller, "REQ 201 BALANCE 1002", "OK 500");
        expect(teller, "REQ 202 DEPOSIT 1002 250", "OK 750");
        expect(teller, "REQ 203 WITHDRAW 1002 50", "OK 700");
        expect(teller, "REQ 204 WITHDRAW 1002 900", "ERR insufficient funds");
        expect(teller, "REQ 205 TRANSFER 1001 1002 300", "OK 700");
        expect(teller, "REQ 206 HISTORY 1002 2",
                "OK 203:WITHDRAW:-50:700; 205:TRANSFER_IN:+300:1000");
        expect(teller, "REQ 207 BALANCE 1002", "OK 1000");
        check("7 requests wrote 7 log lines", lines.size() == 7);
        check("log line format of a balance", lines.hasText(0,
                " | 201 | BALANCE | 1002 | - | OK 500"));
        check("log line format of a transfer", lines.hasText(4,
                " | 205 | TRANSFER | 1001>1002 | 300 | OK 700"));

        // bad input gets ERR and the connection stays open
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
        expect(teller, "REQ 312 BALANCE 1002", "OK 1000");
        check("17 requests wrote 17 log lines", lines.size() - before == 17);
        check("no log line contains a line break", lines.noLineBreaks());
        teller.close();

        // names
        TellerConnection named = connect(port, "cairo");
        expect(named, "REQ 401 BALANCE 1003", "OK 2000");
        check("HELLO name appears in the log",
                lines.teller(lines.size() - 1).equals("cairo"));
        named.close();

        TellerConnection unnamed = connect(port, "");
        expect(unnamed, "REQ 402 BALANCE 1003", "OK 2000");
        check("without HELLO the server names the teller teller-N",
                lines.teller(lines.size() - 1).split("-")[0].equals("teller"));
        expect(unnamed, "HELLO a|b", "ERR bad request");
        unnamed.close();

        TellerConnection pipe = connect(port, "a|b");
        expect(pipe, "REQ 403 BALANCE 1003", "OK 2000");
        check("a name with | is not used",
                lines.teller(lines.size() - 1).split("-")[0].equals("teller"));
        pipe.close();
        bankServer.stopServer();
    }

    private static void transfers(int port) throws Exception {
        title("transfers");
        Bank bank = new Bank();
        server bankServer = start(port, bank, new LineCollector());
        TellerConnection teller = connect(port, "");

        expect(teller, "REQ 1 TRANSFER 1001 1002 5000", "ERR insufficient funds");
        expect(teller, "REQ 2 TRANSFER 1001 9999 10", "ERR unknown account");
        expect(teller, "REQ 3 TRANSFER 9999 1001 10", "ERR unknown account");
        expect(teller, "REQ 4 TRANSFER 1001 1001 10", "ERR same account");
        expect(teller, "REQ 5 TRANSFER 1001 1002 -10", "ERR invalid amount");
        expect(teller, "REQ 6 TRANSFER 1001 1002 0", "ERR invalid amount");
        check("failed transfers changed no balance",
                balance(bank, 1001) == 1000 && balance(bank, 1002) == 500);
        expect(teller, "REQ 7 HISTORY 1001 10", "OK no transactions");

        // a target that cannot hold the money: the source must not lose it
        expect(teller, "REQ 8 DEPOSIT 1002 9223372036854775000", "OK 9223372036854775500");
        expect(teller, "REQ 9 TRANSFER 1001 1002 1000", "ERR invalid amount");
        check("overflow refused before any change", balance(bank, 1001) == 1000);
        expect(teller, "REQ 10 WITHDRAW 1002 9223372036854775000", "OK 500");
        teller.close();

        // many transfers in both directions at the same moment
        ArrayList<Transferrer> workers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long from = 1001;
            long to = 1002;
            if (i % 4 == 1) {
                from = 1002;
                to = 1001;
            } else if (i % 4 == 2) {
                from = 1002;
                to = 1003;
            } else if (i % 4 == 3) {
                from = 1003;
                to = 1001;
            }
            workers.add(new Transferrer(bank, 1000 + i * 1000, from, to));
        }
        long started = System.currentTimeMillis();
        for (int i = 0; i < workers.size(); i++) {
            workers.get(i).start();
        }
        int finished = 0;
        for (int i = 0; i < workers.size(); i++) {
            long left = 20000 - (System.currentTimeMillis() - started);
            if (left < 1) {
                left = 1;
            }
            workers.get(i).join(left);
            if (workers.get(i).done) {
                finished++;
            }
        }
        check("no deadlock: all 20 threads finish in time (" + finished + ")", finished == 20);
        long total = balance(bank, 1001) + balance(bank, 1002) + balance(bank, 1003);
        check("money total unchanged after 10000 transfers (" + total + ")", total == 3500);
        check("no balance is negative", balance(bank, 1001) >= 0
                && balance(bank, 1002) >= 0 && balance(bank, 1003) >= 0);
        for (long account = 1001; account <= 1003; account++) {
            String[] parts = bank.history(account, 1).split(":");
            check("history of " + account + " ends with its balance",
                    parts[parts.length - 1].equals("" + balance(bank, account)));
        }
        bankServer.stopServer();
    }

    private static void history(int port) throws Exception {
        title("history");
        server bankServer = start(port, new Bank(), new LineCollector());
        TellerConnection teller = connect(port, "");

        expect(teller, "REQ 101 DEPOSIT 1001 500", "OK 1500");
        expect(teller, "REQ 102 TRANSFER 1001 1002 300", "OK 1200");
        expect(teller, "REQ 103 WITHDRAW 1001 9999", "ERR insufficient funds");
        expect(teller, "REQ 104 BALANCE 1001", "OK 1200");
        expect(teller, "REQ 105 HISTORY 1001 10",
                "OK 101:DEPOSIT:+500:1500; 102:TRANSFER_OUT:-300:1200");
        expect(teller, "REQ 106 HISTORY 1002 10", "OK 102:TRANSFER_IN:+300:800");
        expect(teller, "REQ 107 HISTORY 1001 1", "OK 102:TRANSFER_OUT:-300:1200");
        expect(teller, "REQ 108 HISTORY 1003 5", "OK no transactions");
        expect(teller, "REQ 109 HISTORY 9999 5", "ERR unknown account");
        expect(teller, "REQ 110 HISTORY 1001 -1", "ERR bad request");
        expect(teller, "REQ 111 HISTORY 1001 many", "ERR bad request");

        for (int i = 0; i < 150; i++) {
            teller.send("REQ " + (1000 + i) + " DEPOSIT 1003 1");
        }
        String reply = teller.send("REQ 112 HISTORY 1003 9223372036854775807");
        check("a huge count returns at most 100 entries", reply.split("; ").length == 100);
        check("oldest first: the last entry is the newest",
                reply.split("; ")[99].equals("1149:DEPOSIT:+1:2150"));
        teller.close();
        bankServer.stopServer();
    }

    private static void exampleFromTheProjectSheet(int port) throws Exception {
        title("example from the project sheet");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);
        TellerConnection teller = connect(port, "");

        expect(teller, "REQ 102 TRANSFER 1001 1002 300", "OK 700");
        expect(teller, "REQ 102 TRANSFER 1001 1002 300", "OK 700");
        check("the resend changed nothing",
                balance(bank, 1001) == 700 && balance(bank, 1002) == 800);
        expect(teller, "REQ 103 WITHDRAW 1001 900", "ERR insufficient funds");

        check("log line 1", lines.line(0, " teller-1 | 102 | TRANSFER | 1001>1002 | 300 | OK 700"));
        check("log line 2", lines.line(1,
                " teller-1 | 102 | TRANSFER | 1001>1002 | 300 | DUPLICATE, OK 700"));
        check("log line 3", lines.line(2,
                " teller-1 | 103 | WITHDRAW | 1001 | 900 | ERR insufficient funds"));
        teller.close();
        bankServer.stopServer();
    }

    private static void duplicates(int port) throws Exception {
        title("repeated request ids");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);

        ArrayList<Sender> tellers = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            tellers.add(new Sender(port, "REQ 7 DEPOSIT 1001 10"));
        }
        runAll(tellers);
        int same = 0;
        for (int i = 0; i < tellers.size(); i++) {
            if (tellers.get(i).reply.equals("OK 1010")) {
                same++;
            }
        }
        check("30 tellers sending id 7 at once all get OK 1010 (" + same + ")", same == 30);
        check("it was executed exactly once", balance(bank, 1001) == 1010);
        check("30 log lines, 29 of them DUPLICATE",
                lines.size() == 30 && lines.duplicates() == 29);
        check("the first line is the real one",
                lines.text(0).split("DUPLICATE").length == 1);

        TellerConnection teller = connect(port, "");
        expect(teller, "REQ 7 WITHDRAW 1002 100", "OK 1010");
        check("same id, other command: nothing executed", balance(bank, 1002) == 500);
        check("its log line shows the new command", lines.hasText(lines.size() - 1,
                " | 7 | WITHDRAW | 1002 | 100 | DUPLICATE, OK 1010"));
        expect(teller, "REQ 8 WITHDRAW 1002 900", "ERR insufficient funds");
        expect(teller, "REQ 9 DEPOSIT 1002 1000", "OK 1500");
        expect(teller, "REQ 8 WITHDRAW 1002 900", "ERR insufficient funds");
        check("a stored ERR is not tried again", balance(bank, 1002) == 1500);
        teller.close();
        bankServer.stopServer();
    }

    private static void droppedConnection(int port) throws Exception {
        title("dropped connection (takes a few seconds)");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);
        TellerConnection teller = connect(port, "cairo");

        boolean lost = false;
        try {
            teller.sendAndDrop("REQ 500 TRANSFER 1001 1002 300");
        } catch (IOException ex) {
            lost = true;
        }
        check("closing before the reply is read gives IOException", lost);
        String reply = teller.reconnectAndResend();
        check("the resent request gets the stored reply: " + reply, reply.equals("OK 700"));
        check("the money moved once",
                balance(bank, 1001) == 700 && balance(bank, 1002) == 800);
        check("one real line and one DUPLICATE line",
                lines.size() == 2 && lines.duplicates() == 1);
        check("the teller keeps its name after reconnecting",
                lines.teller(0).equals("cairo") && lines.teller(1).equals("cairo"));
        check("connected again", teller.isConnected());

        // server gone: five tries, then give up
        bankServer.stopServer();
        Thread.sleep(300);
        lost = false;
        try {
            teller.send("REQ 501 BALANCE 1001");
        } catch (IOException ex) {
            lost = true;
        }
        check("sending to a stopped server gives IOException", lost);
        reply = teller.reconnectAndResend();
        check("gives up: " + reply, reply.equals("ERR could not reconnect"));

        // Disconnect pressed while reconnecting
        Closer closer = new Closer(teller);
        closer.start();
        long started = System.currentTimeMillis();
        reply = teller.reconnectAndResend();
        long took = System.currentTimeMillis() - started;
        closer.join();
        check("disconnecting stops the retries (" + took + " ms)",
                reply.equals("ERR could not reconnect") && took < 8000
                && !teller.isConnected() && teller.isClosedByUser());
    }

    private static void severalTellers(int port) throws Exception {
        title("several tellers over real sockets");
        LineCollector lines = new LineCollector();
        server bankServer = start(port, new Bank(), lines);

        ArrayList<Repeater> tellers = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            tellers.add(new Repeater(port, 100 * (i + 1)));
        }
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).start();
        }
        int right = 0;
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).join();
            right = right + tellers.get(i).right;
        }
        check("160 requests got their own reply (" + right + ")", right == 160);
        check("160 requests wrote 160 log lines", lines.size() == 160);
        bankServer.stopServer();
    }

    private static server start(int port, Bank bank, LineCollector lines) throws IOException {
        server bankServer = new server(port, bank, new ReplyCache(), lines);
        bankServer.start();
        return bankServer;
    }

    private static TellerConnection connect(int port, String name) throws IOException {
        TellerConnection teller = new TellerConnection();
        teller.connect("localhost", port, name);
        return teller;
    }

    private static long balance(Bank bank, long account) {
        return bank.findAccount(account).getBalance();
    }

    private static void runAll(ArrayList<Sender> tellers) throws InterruptedException {
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).start();
        }
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).join();
        }
    }

    private static void expect(TellerConnection teller, String request, String reply)
            throws IOException {
        String actual = teller.send(request);
        check("'" + request + "' -> " + actual, actual.equals(reply));
    }

    private static void title(String what) {
        System.out.println("=== " + what);
    }

    private static void check(String what, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + what);
        } else {
            System.out.println("FAIL  " + what);
            failed++;
        }
    }
}

/** A teller that connects first and sends one request when started. */
class Sender extends Thread {

    private TellerConnection connection = new TellerConnection();
    private String request;
    String reply = "";

    Sender(int port, String request) throws IOException {
        this.request = request;
        connection.connect("localhost", port, "");
    }

    @Override
    public void run() {
        try {
            reply = connection.send(request);
        } catch (IOException ex) {
            System.out.println("Sender failed: " + ex.getMessage());
        }
        connection.close();
    }
}

/** A teller that sends 20 requests, each with a different expected reply. */
class Repeater extends Thread {

    private int port;
    private int firstId;
    int right = 0;

    Repeater(int port, int firstId) {
        this.port = port;
        this.firstId = firstId;
    }

    @Override
    public void run() {
        TellerConnection connection = new TellerConnection();
        try {
            connection.connect("localhost", port, "");
            for (int i = 0; i < 20; i++) {
                // bad ones in between must not disturb the following replies
                String request = "REQ " + (firstId + i) + " BALANCE 1003";
                String expected = "OK 2000";
                if (i % 2 == 1) {
                    request = "REQ " + (firstId + i) + " BALANCE " + i;
                    expected = "ERR unknown account";
                }
                if (connection.send(request).equals(expected)) {
                    right++;
                }
            }
        } catch (IOException ex) {
            System.out.println("Repeater failed: " + ex.getMessage());
        }
        connection.close();
    }
}

/** Calls the bank directly, 500 transfers of 1. */
class Transferrer extends Thread {

    private Bank bank;
    private long firstId;
    private long from;
    private long to;
    boolean done = false;

    Transferrer(Bank bank, long firstId, long from, long to) {
        this.bank = bank;
        this.firstId = firstId;
        this.from = from;
        this.to = to;
    }

    @Override
    public void run() {
        for (int i = 0; i < 500; i++) {
            bank.transfer(firstId + i, from, to, 1);
        }
        done = true;
    }
}

/** Disconnects a teller after a moment. */
class Closer extends Thread {

    private TellerConnection teller;

    Closer(TellerConnection teller) {
        this.teller = teller;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(1500);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        teller.close();
    }
}

/** Keeps the log lines so the test can check them. */
class LineCollector implements LogListener {

    private ArrayList<String> lines = new ArrayList<>();
    private int duplicates = 0;
    ArrayList<String> alertLines = new ArrayList<>();

    @Override
    public synchronized void lineLogged(String line, String reply, boolean duplicate) {
        lines.add(line);
        if (duplicate) {
            duplicates++;
        }
    }

    @Override
    public void logFileFailed(String line) {
        System.out.println("FAIL  could not write transactions.log");
        ServerCoreTest.failed++;
    }

    @Override
    public void tellersChanged(int count) {
    }

    @Override
    public synchronized void alertLogged(String line) {
        alertLines.add(line);
    }

    synchronized int size() {
        return lines.size();
    }

    synchronized int duplicates() {
        return duplicates;
    }

    synchronized String text(int index) {
        return lines.get(index);
    }

    /** The line is "[time] teller" followed by exactly "ending". */
    synchronized boolean hasText(int index, String ending) {
        String line = lines.get(index);
        String[] words = line.split(" ");
        return line.equals(words[0] + " " + words[1] + ending);
    }

    /** The line is "[time]" followed by exactly "ending". */
    synchronized boolean line(int index, String ending) {
        String line = lines.get(index);
        return line.equals(line.split(" ")[0] + ending);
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
