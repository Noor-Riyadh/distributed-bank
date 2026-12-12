package bank.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/** What the head office can call on the server (Part 2, Task 1). */
public interface Monitor extends Remote {

    double getBalance(String account) throws RemoteException;

    /** The last "count" log lines, oldest first. */
    List<String> getRecentTransactions(int count) throws RemoteException;

    /** The "n" richest accounts as "number balance", richest first. */
    List<String> getTopAccounts(int n) throws RemoteException;

    void registerAlert(AlertListener l) throws RemoteException;

    void unregisterAlert(AlertListener l) throws RemoteException;
}
