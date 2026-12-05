package bank.server;

/**
 * One bank account. Every method that reads or changes the balance is
 * synchronized, so the check "enough money?" and the withdrawal happen
 * together and the balance never goes negative (Task 2.A).
 */
public class Account {

    private long number;
    private long balance;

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

    public synchronized String deposit(long amount) {
        // a very large amount would wrap around to a negative number
        if (balance + amount < 0) {
            return "ERR invalid amount";
        }
        balance = balance + amount;
        // TODO (TEAMMATE, Task 2.C): record this deposit in the account history
        return "OK " + balance;
    }

    public synchronized String withdraw(long amount) {
        if (amount > balance) {
            return "ERR insufficient funds";
        }
        balance = balance - amount;
        // TODO (TEAMMATE, Task 2.C): record this withdrawal in the account history
        return "OK " + balance;
    }
}
