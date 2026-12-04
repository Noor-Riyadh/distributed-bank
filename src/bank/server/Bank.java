package bank.server;

import bank.common.Request;
import java.util.ArrayList;

/**
 * Keeps all the accounts and runs the account operations.
 * The list of accounts is filled once in the constructor and never changes
 * afterwards; each Account protects its own balance.
 */
public class Bank {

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
            return transfer(r.account, r.toAccount, r.amount);
        }
        if (r.command.equals("HISTORY")) {
            return history(r.account, r.count);
        }

        Account account = findAccount(r.account);
        if (account == null) {
            return "ERR unknown account";
        }
        if (r.command.equals("DEPOSIT")) {
            return account.deposit(r.amount);
        }
        if (r.command.equals("WITHDRAW")) {
            return account.withdraw(r.amount);
        }
        return "OK " + account.getBalance();
    }

    public String transfer(long from, long to, long amount) {
        // TODO (TEAMMATE, Task 2.B): move "amount" from "from" to "to" as ONE step.
        //  1. Find both accounts with findAccount(); if one is missing return
        //     "ERR unknown account". If from == to return "ERR same account".
        //  2. Lock BOTH accounts with nested synchronized blocks (lab3 uses
        //     synchronized blocks), always in the same order: the account with
        //     the smaller number first. This avoids deadlock when A->B and B->A
        //     arrive at the same time.
        //         synchronized (first) { synchronized (second) { ... } }
        //  3. Inside both locks check the balance ("ERR insufficient funds") and
        //     only then change both balances, so both changes happen or neither.
        //     Also reject an amount that would overflow the target balance.
        //  4. Return "OK " + new balance of the "from" account.
        //  5. Record the transfer in the history of BOTH accounts (Task 2.C).
        //  The amount is already checked to be greater than 0 by RequestParser.
        return "ERR not implemented yet";
    }

    public String history(long number, long count) {
        // TODO (TEAMMATE, Task 2.C): return the last "count" transactions.
        //  1. Keep an ArrayList<String> inside Account (like the ArrayLists in
        //     TopicManagerImpl from the RMI6 lab) and add to it inside the
        //     synchronized methods deposit() and withdraw(), and in transfer().
        //  2. Add a synchronized method in Account that returns the last "count"
        //     entries, oldest first, joined into ONE line.
        //  3. Reply format: OK 101:DEPOSIT:+500:1500; 102:TRANSFER_OUT:-300:1200
        //     (id:type:change:balance). Only successful money changes are listed.
        //     The request id is needed for this, so pass it to deposit(),
        //     withdraw() and transfer() from execute().
        //  4. Unknown account: "ERR unknown account".
        //  Note: writeUTF can send at most 65535 bytes, so limit the reply size.
        return "ERR not implemented yet";
    }
}
