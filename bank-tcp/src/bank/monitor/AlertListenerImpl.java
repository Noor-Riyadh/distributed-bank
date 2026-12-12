package bank.monitor;

import bank.rmi.AlertListener;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

/** The callback object the server calls when there is an alert. */
public class AlertListenerImpl extends UnicastRemoteObject implements AlertListener {

    private AlertSink sink;

    public AlertListenerImpl(AlertSink sink) throws RemoteException {
        this.sink = sink;
    }

    @Override
    public void alert(String message) throws RemoteException {
        sink.show(message);
    }
}
