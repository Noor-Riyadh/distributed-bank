package bank;

import bank.client.TellerConnection;
import bank.common.Settings;
import bank.monitor.AlertSink;
import bank.monitor.MonitorConnection;
import bank.rmi.AlertListener;
import bank.rmi.MonitorImpl;
import bank.rmi.MonitorStarter;
import bank.server.Bank;
import bank.server.ReplyCache;
import bank.server.server;
import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tests Part 2 (monitor and alerts) over a real RMI registry and real sockets.
 * In NetBeans: right-click this file, then Run File (Shift+F6).
 * It uses TCP ports 8773 to 8778 and RMI port 8790.
 */
public class MonitorTest {

    private static final int RMI_PORT = 8790;

    private static int failed = 0;
    private static int passed = 0;

    private static Registry registry;
    // exported objects must stay referenced while they are bound
    private static ArrayList<MonitorImpl> monitors = new ArrayList<>();

    public static void main(String[] args) {
        try {
            registry = MonitorStarter.start(RMI_PORT, new Bank());
            queries(8773);
            alerts(8774);
            oneHourWindow(8775);
            callbacksOutsideTheLock(8776);
            failingListenersAndReconnect(8777);
            manyWithdrawalsAtOnce(8778);
        } catch (Exception ex) {
            Logger.getLogger(MonitorTest.class.getName()).log(Level.SEVERE, null, ex);
            failed++;
        }

        if (failed == 0) {
            System.out.println("ALL MONITOR TESTS PASSED (" + passed + " checks)");
        } else {
            System.out.println("FAILED CHECKS: " + failed + " (passed: " + passed + ")");
        }
        // the registry and the exported objects would keep the program running
        System.exit(failed);
    }

    private static void queries(int port) throws Exception {
        title("monitor queries over RMI");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);
        TellerConnection teller = connect(port);
        MonitorConnection monitor = monitorFor(bank, new Alerts());

        check("getBalance(1001) is 1000.0", monitor.getBalance("1001") == 1000.0);
        check("unknown account is an error", failure(monitor, "9999").equals("unknown account"));
        check("a text that is no number is an error",
                failure(monitor, "abc").equals("unknown account"));
        check("getTopAccounts(3) is richest first",
                join(monitor.getTopAccounts(3)).equals("1003 2000.0|1001 1000.0|1002 500.0"));
        check("getTopAccounts(2) returns two", monitor.getTopAccounts(2).size() == 2);
        check("getTopAccounts(10) returns all three", monitor.getTopAccounts(10).size() == 3);
        check("getTopAccounts(0) is empty", monitor.getTopAccounts(0).size() == 0);
        check("no transactions yet", monitor.getRecentTransactions(5).size() == 0);

        teller.send("REQ 1 WITHDRAW 1001 300");
        teller.send("REQ 2 WITHDRAW 1003 1600");
        teller.send("REQ 3 WITHDRAW 1002 50");
        teller.send("REQ 3 WITHDRAW 1002 50");
        teller.send("REQ 4 WITHDRAW 1002 9000");
        teller.send("hello");

        // the example of the project sheet
        check("getTopAccounts(2) gives 1001 700.0 and 1002 450.0",
                join(monitor.getTopAccounts(2)).equals("1001 700.0|1002 450.0"));
        List<String> all = monitor.getRecentTransactions(100);
        check("every log line is in the list, in order", all.size() == 6
                && join(all).equals(join(copy(lines))));
        check("it has the duplicate", all.get(3).split("DUPLICATE").length == 2);
        check("it has the errors", lines.hasText(4,
                " | 4 | WITHDRAW | 1002 | 9000 | ERR insufficient funds")
                && lines.hasText(5, " | - | - | - | - | ERR bad request"));
        List<String> last = monitor.getRecentTransactions(2);
        check("only the last two, oldest first", last.size() == 2
                && last.get(0).equals(all.get(4)) && last.get(1).equals(all.get(5)));
        check("a count of 0 gives nothing", monitor.getRecentTransactions(0).size() == 0);
        teller.close();
        bankServer.stopServer();
    }

    private static void alerts(int port) throws Exception {
        title("alerts");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);
        TellerConnection teller = connect(port);
        Alerts first = new Alerts();
        Alerts second = new Alerts();
        MonitorConnection one = monitorFor(bank, first);
        monitorFor(bank, second);

        teller.send("REQ 10 DEPOSIT 1001 10000");
        teller.send("REQ 11 WITHDRAW 1001 500");
        teller.send("REQ 12 WITHDRAW 1001 600");
        teller.send("REQ 13 WITHDRAW 1001 700");
        for (int i = 0; i < 5; i++) {
            teller.send("REQ " + (20 + i) + " WITHDRAW 1001 499");
        }
        teller.send("REQ 30 WITHDRAW 1001 90000");
        teller.send("REQ 31 TRANSFER 1001 1002 900");
        teller.send("REQ 13 WITHDRAW 1001 700");
        pause();
        check("3 large withdrawals: no alert", first.size() == 0 && lines.alertLines.size() == 0);
        check("small, refused, transferred and repeated ones do not count",
                second.size() == 0);

        check("the teller still gets the normal reply",
                teller.send("REQ 14 WITHDRAW 1001 500").split(" ")[0].equals("OK"));
        String text = "account 1001 - 4 large withdrawals within 1 hour";
        check("the 4th alerts the first monitor once",
                first.waitFor(1) && first.text(0).equals(text));
        check("and the second monitor once", second.waitFor(1) && second.text(0).equals(text));
        check("the server writes the ALERT line", lines.alertLines.size() == 1
                && lines.alertLines.get(0).equals(lines.alertLines.get(0).split(" ")[0]
                        + " ALERT account 1001: 4 large withdrawals within 1 hour"));
        check("the ALERT line is not in the request lines", join(bank.getTransactions().last(100))
                .split("ALERT").length == 1);

        teller.send("REQ 15 WITHDRAW 1001 500");
        check("the 5th alerts again", first.waitFor(2)
                && first.text(1).equals("account 1001 - 5 large withdrawals within 1 hour"));

        one.unregister();
        teller.send("REQ 16 WITHDRAW 1001 500");
        check("the other monitor still gets alerts", second.waitFor(3));
        pause();
        check("after unregisterAlert no more alerts", first.size() == 2);
        teller.close();
        bankServer.stopServer();
    }

    private static void oneHourWindow(int port) throws Exception {
        title("the one-hour window (the clock is moved)");
        Bank bank = new Bank();
        server bankServer = start(port, bank, new LineCollector());
        TellerConnection teller = connect(port);
        Alerts alerts = new Alerts();
        monitorFor(bank, alerts);
        long minute = 60 * 1000;

        teller.send("REQ 1 DEPOSIT 1001 100000");
        teller.send("REQ 2 WITHDRAW 1001 500");
        teller.send("REQ 3 WITHDRAW 1001 500");
        teller.send("REQ 4 WITHDRAW 1001 500");
        bank.getClock().advance(61 * minute);
        teller.send("REQ 5 WITHDRAW 1001 500");
        pause();
        check("older than 1 hour do not count", alerts.size() == 0);

        bank.getClock().advance(30 * minute);
        teller.send("REQ 6 WITHDRAW 1001 500");
        teller.send("REQ 7 WITHDRAW 1001 500");
        bank.getClock().advance(29 * minute);
        teller.send("REQ 8 WITHDRAW 1001 500");
        check("4 within any hour alert, also across clock hours", alerts.waitFor(1)
                && alerts.text(0).split("4 large").length == 2);

        // the withdrawal of request 5 is now more than an hour old
        bank.getClock().advance(2 * minute);
        teller.send("REQ 9 WITHDRAW 1001 500");
        check("the oldest one has dropped out", alerts.waitFor(2)
                && alerts.text(1).split("4 large").length == 2);

        teller.send("REQ 10 DEPOSIT 1002 100000");
        teller.send("REQ 11 WITHDRAW 1002 500");
        pause();
        check("every account is counted on its own", alerts.size() == 2);
        teller.close();
        bankServer.stopServer();
    }

    private static void callbacksOutsideTheLock(int port) throws Exception {
        title("callbacks run without the account lock");
        Bank bank = new Bank(100);
        server bankServer = start(port, bank, new LineCollector());
        TellerConnection teller = connect(port);
        CallingBack listener = new CallingBack(bank);
        listener.use(monitorFor(bank, listener));

        for (int i = 1; i <= 4; i++) {
            teller.send("REQ " + i + " WITHDRAW 1001 100");
        }
        long started = System.currentTimeMillis();
        while (!listener.isDone() && System.currentTimeMillis() - started < 10000) {
            Thread.sleep(50);
        }
        check("alert() can read and change the same account without deadlock",
                listener.isDone() && listener.seen() == 600.0);
        check("its deposit was done", bank.findAccount(1001).getBalance() == 601);
        check("the threshold is the one of the settings or the argument",
                bank.getLargeWithdrawal() == 100 && new Bank().getLargeWithdrawal() == 500);
        check("teller is served afterwards", teller.send("REQ 9 BALANCE 1001").equals("OK 601"));
        teller.close();
        bankServer.stopServer();
    }

    private static void failingListenersAndReconnect(int port) throws Exception {
        title("failing listeners and reconnecting monitors");
        Bank bank = new Bank();
        server bankServer = start(port, bank, new LineCollector());
        TellerConnection teller = connect(port);
        Broken broken = new Broken();
        bank.getAlerts().register(broken);
        Alerts good = new Alerts();
        MonitorConnection monitor = monitorFor(bank, good);
        bank.getAlerts().register(broken);
        check("registering twice keeps one entry", bank.getAlerts().count() == 2);

        teller.send("REQ 1 DEPOSIT 1001 100000");
        for (int i = 2; i <= 5; i++) {
            teller.send("REQ " + i + " WITHDRAW 1001 500");
        }
        check("the good monitor gets the alert", good.waitFor(1));
        long started = System.currentTimeMillis();
        while (bank.getAlerts().count() > 1 && System.currentTimeMillis() - started < 5000) {
            Thread.sleep(50);
        }
        check("the listener that failed was removed", bank.getAlerts().count() == 1);
        teller.send("REQ 6 WITHDRAW 1001 500");
        check("later alerts still arrive", good.waitFor(2));

        // close the monitor, change data, open a new one
        monitor.unregister();
        check("no listener left", bank.getAlerts().count() == 0);
        teller.send("REQ 7 DEPOSIT 1002 25");
        Alerts again = new Alerts();
        MonitorConnection restarted = new MonitorConnection();
        restarted.connect("localhost", RMI_PORT, again);
        check("a restarted monitor sees current data", restarted.getBalance("1002") == 525.0
                && restarted.getRecentTransactions(1).get(0).split("DEPOSIT").length == 2);
        teller.send("REQ 8 WITHDRAW 1001 500");
        check("and receives new alerts", again.waitFor(1));
        teller.close();
        bankServer.stopServer();
    }

    private static void manyWithdrawalsAtOnce(int port) throws Exception {
        title("50 large withdrawals at the same moment");
        Bank bank = new Bank();
        LineCollector lines = new LineCollector();
        server bankServer = start(port, bank, lines);
        Alerts alerts = new Alerts();
        monitorFor(bank, alerts);
        bank.findAccount(1001).deposit(1, 24000);

        ArrayList<Sender> tellers = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            tellers.add(new Sender(port, "REQ " + (100 + i) + " WITHDRAW 1001 500"));
        }
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).start();
        }
        for (int i = 0; i < tellers.size(); i++) {
            tellers.get(i).join();
        }
        check("all 50 succeed and the balance is 0", bank.findAccount(1001).getBalance() == 0);
        check("47 alerts arrive (4th to 50th)", alerts.waitFor(47));
        pause();
        int different = 0;
        for (long count = 4; count <= 50; count++) {
            if (alerts.has("account 1001 - " + count + " large withdrawals within 1 hour")) {
                different++;
            }
        }
        check("each count exactly once", alerts.size() == 47 && different == 47);
        check("47 ALERT lines", lines.alertLines.size() == 47);
        bankServer.stopServer();
    }

    private static server start(int port, Bank bank, LineCollector lines) throws IOException {
        server bankServer = new server(port, bank, new ReplyCache(), lines);
        bankServer.start();
        return bankServer;
    }

    private static TellerConnection connect(int port) throws IOException {
        TellerConnection teller = new TellerConnection();
        teller.connect("localhost", port, "");
        return teller;
    }

    /** Binds a monitor for this bank and connects to it like the monitor does. */
    private static MonitorConnection monitorFor(Bank bank, AlertSink sink) throws Exception {
        MonitorImpl impl = new MonitorImpl(bank);
        monitors.add(impl);
        registry.rebind(Settings.RMI_NAME, impl);
        MonitorConnection connection = new MonitorConnection();
        connection.connect("localhost", RMI_PORT, sink);
        return connection;
    }

    private static String failure(MonitorConnection monitor, String account) {
        try {
            monitor.getBalance(account);
        } catch (RemoteException ex) {
            return MonitorConnection.reason(ex);
        }
        return "no error";
    }

    private static String join(List<String> lines) {
        String all = "";
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                all = all + "|";
            }
            all = all + lines.get(i);
        }
        return all;
    }

    private static ArrayList<String> copy(LineCollector lines) {
        ArrayList<String> all = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            all.add(lines.text(i));
        }
        return all;
    }

    /** Time for an alert that should not exist to show up anyway. */
    private static void pause() throws InterruptedException {
        Thread.sleep(700);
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

/** Keeps the alerts a monitor received. */
class Alerts implements AlertSink {

    private ArrayList<String> messages = new ArrayList<>();

    @Override
    public synchronized void show(String message) {
        messages.add(message);
    }

    synchronized int size() {
        return messages.size();
    }

    synchronized String text(int index) {
        return messages.get(index);
    }

    synchronized boolean has(String message) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).equals(message)) {
                return true;
            }
        }
        return false;
    }

    /** Waits up to ten seconds until "count" alerts have arrived. */
    boolean waitFor(int count) throws InterruptedException {
        long started = System.currentTimeMillis();
        while (size() < count && System.currentTimeMillis() - started < 10000) {
            Thread.sleep(50);
        }
        return size() >= count;
    }
}

/** A monitor that uses the server again while it is being called. */
class CallingBack implements AlertSink {

    private Bank bank;
    private MonitorConnection monitor;
    private boolean done = false;
    private double seen = 0;

    CallingBack(Bank bank) {
        this.bank = bank;
    }

    synchronized void use(MonitorConnection connection) {
        monitor = connection;
    }

    @Override
    public synchronized void show(String message) {
        try {
            seen = monitor.getBalance("1001");
            bank.findAccount(1001).deposit(1000, 1);
            done = true;
        } catch (RemoteException ex) {
            System.out.println("Callback failed: " + ex.getMessage());
        }
    }

    synchronized boolean isDone() {
        return done;
    }

    synchronized double seen() {
        return seen;
    }
}

/** A listener whose call always fails. */
class Broken extends UnicastRemoteObject implements AlertListener {

    Broken() throws RemoteException {
    }

    @Override
    public void alert(String message) throws RemoteException {
        throw new RemoteException("this monitor is broken");
    }
}
