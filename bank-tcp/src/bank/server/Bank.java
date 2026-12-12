package bank.server;

import bank.common.Request;
import bank.common.Settings;
import java.util.ArrayList;

/**
 * Keeps all the accounts and runs the account operations.
 * The list of accounts is filled once in the constructor and never changes
 * afterwards; each Account protects its own balance and history.
 */
public class Bank {

    /** HISTORY never returns more entries than this (writeUTF is limited). */
    public static final long MAX_HISTORY = 100;

    private ArrayList<Account> accounts = new ArrayList<>();

    // shared with the monitor (Part 2)
    private TransactionList transactions = new TransactionList();
    private AlertCenter alerts = new AlertCenter();
    private Clock clock = new Clock();
    private long largeWithdrawal;

    public Bank() {
        this(Settings.LARGE_WITHDRAWAL);
    }

    public Bank(long largeWithdrawal) {
        this.largeWithdrawal = largeWithdrawal;
        accounts.add(new Account(1001, 1000));
        accounts.add(new Account(1002, 500));
        accounts.add(new Account(1003, 2000));
    }

    public ArrayList<Account> getAccounts() {
        return accounts;
    }

    public TransactionList getTransactions() {
        return transactions;
    }

    public AlertCenter getAlerts() {
        return alerts;
    }

    public Clock getClock() {
        return clock;
    }

    public long getLargeWithdrawal() {
        return largeWithdrawal;
    }

    public Account findAccount(long number) {
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).getNumber() == number) {
                return accounts.get(i);
            }
        }
        return null;
    }

    /** Runs a valid request and returns the reply. */
    public String execute(Request r) {
        if (r.command.equals("TRANSFER")) {
            return transfer(r.id, r.account, r.toAccount, r.amount);
        }
        if (r.command.equals("HISTORY")) {
            return history(r.account, r.count);
        }

        Account account = findAccount(r.account);
        if (account == null) {
            return "ERR unknown account";
        }
        if (r.command.equals("DEPOSIT")) {
            return account.deposit(r.id, r.amount);
        }
        if (r.command.equals("WITHDRAW")) {
            return withdraw(account, r);
        }
        return "OK " + account.getBalance();
    }

    /**
     * Withdraws and, if it was a large withdrawal, counts it in the same step.
     * The alert itself is sent later, after the account lock is released.
     */
    private String withdraw(Account account, Request r) {
        synchronized (account) {
            String reply = account.withdraw(r.id, r.amount);
            if (r.amount >= largeWithdrawal && reply.split(" ")[0].equals("OK")) {
                r.largeCount = account.addLargeWithdrawal(clock.now());
            }
            return reply;
        }
    }

    /**
     * The "n" richest accounts as "number balance", richest first; equal
     * balances in the order of the account numbers.
     */
    public ArrayList<String> topAccounts(long n) {
        long[] balances = new long[accounts.size()];
        readBalances(0, balances);

        boolean[] taken = new boolean[balances.length];
        ArrayList<String> top = new ArrayList<>();
        while (top.size() < n && top.size() < balances.length) {
            int best = -1;
            for (int i = 0; i < balances.length; i++) {
                if (!taken[i] && (best < 0 || balances[i] > balances[best])) {
                    best = i;
                }
            }
            taken[best] = true;
            double balance = balances[best];
            top.add(accounts.get(best).getNumber() + " " + balance);
        }
        return top;
    }

    /**
     * Reads all balances while holding all account locks, taken in the same
     * order as in transfer, so money in the middle of a transfer is not seen
     * twice or missed.
     */
    private void readBalances(int index, long[] balances) {
        if (index == accounts.size()) {
            return;
        }
        synchronized (accounts.get(index)) {
            balances[index] = accounts.get(index).getBalance();
            readBalances(index + 1, balances);
        }
    }

    /**
     * Moves money as one step: everything is checked before any balance
     * changes. Replies with the new balance of the source account.
     */
    public String transfer(long id, long from, long to, long amount) {
        Account source = findAccount(from);
        Account target = findAccount(to);
        if (source == null || target == null) {
            return "ERR unknown account";
        }
        if (from == to) {
            return "ERR same account";
        }
        if (amount <= 0) {
            return "ERR invalid amount";
        }

        // Both locks are always taken in the same order (lower number first),
        // so A->B and B->A cannot wait for each other forever.
        Account first = source;
        Account second = target;
        if (to < from) {
            first = target;
            second = source;
        }

        synchronized (first) {
            synchronized (second) {
                if (amount > source.getBalance()) {
                    return "ERR insufficient funds";
                }
                if (target.getBalance() + amount < 0) {
                    return "ERR invalid amount";
                }
                source.change(id, "TRANSFER_OUT", -amount);
                target.change(id, "TRANSFER_IN", amount);
                return "OK " + source.getBalance();
            }
        }
    }

    /** The last "count" successful money changes of one account. */
    public String history(long number, long count) {
        Account account = findAccount(number);
        if (account == null) {
            return "ERR unknown account";
        }
        if (count <= 0) {
            return "ERR bad request";
        }
        if (count > MAX_HISTORY) {
            count = MAX_HISTORY;
        }
        String entries = account.lastEntries(count);
        if (entries.equals("")) {
            return "OK no transactions";
        }
        return "OK " + entries;
    }
}
