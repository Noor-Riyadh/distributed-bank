package bank.server;

import bank.common.Request;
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

    public Bank() {
        accounts.add(new Account(1001, 1000));
        accounts.add(new Account(1002, 500));
        accounts.add(new Account(1003, 2000));
    }

    public ArrayList<Account> getAccounts() {
        return accounts;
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
            return account.withdraw(r.id, r.amount);
        }
        return "OK " + account.getBalance();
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
