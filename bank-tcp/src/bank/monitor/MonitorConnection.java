package bank.monitor;

import bank.common.Settings;
import bank.rmi.Monitor;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;

/**
 * The monitor's side of the connection. Used by the console monitor and by the
 * monitor window. It never asks for data or alerts by itself (no polling).
 */
public class MonitorConnection {

    private Monitor monitor;
    private AlertListenerImpl listener;

    /** Looks up "bank" and registers the callback object. */
    public void connect(String host, long port, AlertSink sink)
            throws RemoteException, NotBoundException {
        Registry reg = LocateRegistry.getRegistry(host, (int) port);
        monitor = (Monitor) reg.lookup(Settings.RMI_NAME);
        listener = new AlertListenerImpl(sink);
        register();
    }

    public void register() throws RemoteException {
        monitor.registerAlert(listener);
    }

    public void unregister() throws RemoteException {
        monitor.unregisterAlert(listener);
    }

    public double getBalance(String account) throws RemoteException {
        return monitor.getBalance(account);
    }

    public List<String> getRecentTransactions(int count) throws RemoteException {
        return monitor.getRecentTransactions(count);
    }

    public List<String> getTopAccounts(int n) throws RemoteException {
        return monitor.getTopAccounts(n);
    }

    /** The message of a failed call without the RMI wrapping around it. */
    public static String reason(Exception ex) {
        String[] parts = ("" + ex.getMessage()).split(": ");
        return parts[parts.length - 1];
    }
}
