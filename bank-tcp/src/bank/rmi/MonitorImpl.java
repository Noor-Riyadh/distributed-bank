package bank.rmi;

import bank.server.Account;
import bank.server.Bank;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

/** The monitor object of the server, working on the same Bank as the tellers. */
public class MonitorImpl extends UnicastRemoteObject implements Monitor {

    private Bank bank;

    public MonitorImpl(Bank bank) throws RemoteException {
        this.bank = bank;
    }

    @Override
    public double getBalance(String account) throws RemoteException {
        Account found = null;
        try {
            found = bank.findAccount(Long.parseLong(account));
        } catch (Exception ex) {
            System.out.println("Monitor asked for a bad account number");
        }
        if (found == null) {
            throw new RemoteException("unknown account");
        }
        return found.getBalance();
    }

    @Override
    public List<String> getRecentTransactions(int count) throws RemoteException {
        return bank.getTransactions().last(count);
    }

    @Override
    public List<String> getTopAccounts(int n) throws RemoteException {
        return bank.topAccounts(n);
    }

    @Override
    public void registerAlert(AlertListener l) throws RemoteException {
        bank.getAlerts().register(l);
        System.out.println("Monitor registered for alerts");
    }

    @Override
    public void unregisterAlert(AlertListener l) throws RemoteException {
        bank.getAlerts().unregister(l);
        System.out.println("Monitor unregistered");
    }
}
