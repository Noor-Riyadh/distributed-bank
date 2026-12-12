package bank.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

/** The callback object of a monitor (Part 2, Task 2). */
public interface AlertListener extends Remote {

    void alert(String message) throws RemoteException;
}
