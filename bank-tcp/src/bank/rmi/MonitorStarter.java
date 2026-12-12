package bank.rmi;

import bank.common.Settings;
import bank.server.Bank;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Creates the RMI registry and binds the monitor as "bank" (Part 2, Task 1.A).
 */
public class MonitorStarter {

    // kept here so the exported objects stay alive as long as the program
    private static Registry registry = null;
    private static MonitorImpl monitor = null;

    /** Starts the RMI side once; later calls only return the same registry. */
    public static synchronized Registry start(long port, Bank bank) throws RemoteException {
        if (monitor == null) {
            if (registry == null) {
                registry = LocateRegistry.createRegistry((int) port);
            }
            MonitorImpl created = new MonitorImpl(bank);
            registry.rebind(Settings.RMI_NAME, created);
            monitor = created;
        }
        return registry;
    }
}
