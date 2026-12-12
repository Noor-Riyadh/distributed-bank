package bank.server;

import bank.common.Settings;
import java.util.ArrayList;

/**
 * One bank account. The balance and the history are only touched while this
 * account's lock is held, so the check "enough money?", the change and the
 * history entry happen together and always agree.
 */
public class Account {

    private long number;
    private long balance;

    // successful money changes, oldest first: "id:type:change:balance"
    private ArrayList<String> history = new ArrayList<>();

    // times of the large withdrawals of the last hour, oldest first
    private ArrayList<Long> largeTimes = new ArrayList<>();

    public Account(long number, long balance) {
        this.number = number;
        this.balance = balance;
    }

    public long getNumber() {
        return number;
    }

    public synchronized long getBalance() {
        return balance;
    }

    public synchronized String deposit(long id, long amount) {
        // a very large amount would wrap around to a negative number
        if (balance + amount < 0) {
            return "ERR invalid amount";
        }
        change(id, "DEPOSIT", amount);
        return "OK " + balance;
    }

    public synchronized String withdraw(long id, long amount) {
        if (amount > balance) {
            return "ERR insufficient funds";
        }
        change(id, "WITHDRAW", -amount);
        return "OK " + balance;
    }

    /**
     * Remembers a large withdrawal made at "now" and returns how many there
     * were in the hour that ends now.
     */
    synchronized long addLargeWithdrawal(long now) {
        while (largeTimes.size() > 0 && now - largeTimes.get(0) > Settings.ALERT_WINDOW) {
            largeTimes.remove(0);
        }
        largeTimes.add(now);
        return largeTimes.size();
    }

    /**
     * Changes the balance and records the change. The caller must already have
     * checked that the new balance is allowed.
     */
    synchronized void change(long id, String type, long difference) {
        balance = balance + difference;
        String sign = "";
        if (difference > 0) {
            sign = "+";
        }
        history.add(id + ":" + type + ":" + sign + difference + ":" + balance);
    }

    /** The last "count" history entries on one line, oldest first. */
    public synchronized String lastEntries(long count) {
        long start = history.size() - count;
        if (start < 0) {
            start = 0;
        }
        String line = "";
        for (int i = 0; i < history.size(); i++) {
            if (i >= start) {
                if (!line.equals("")) {
                    line = line + "; ";
                }
                line = line + history.get(i);
            }
        }
        return line;
    }
}
