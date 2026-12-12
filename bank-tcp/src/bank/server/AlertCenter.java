package bank.server;

import bank.rmi.AlertListener;
import java.util.ArrayList;

/**
 * The registered alert listeners (Part 2, Task 2). The list has its own lock;
 * no account lock is ever held here.
 */
public class AlertCenter {

    private ArrayList<AlertListener> listeners = new ArrayList<>();

    public void register(AlertListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (listeners) {
            for (int i = 0; i < listeners.size(); i++) {
                if (listeners.get(i).equals(listener)) {
                    return;
                }
            }
            listeners.add(listener);
        }
    }

    public void unregister(AlertListener listener) {
        synchronized (listeners) {
            for (int i = listeners.size() - 1; i >= 0; i--) {
                if (listeners.get(i).equals(listener)) {
                    listeners.remove(i);
                }
            }
        }
    }

    public int count() {
        synchronized (listeners) {
            return listeners.size();
        }
    }

    /**
     * Calls alert() on every listener. Each call has its own short thread, so a
     * slow or dead monitor delays neither the teller nor the other monitors.
     */
    public void send(String message) {
        ArrayList<AlertListener> copy = new ArrayList<>();
        synchronized (listeners) {
            for (int i = 0; i < listeners.size(); i++) {
                copy.add(listeners.get(i));
            }
        }
        // the calls are made outside the lock, on the copy
        for (int i = 0; i < copy.size(); i++) {
            new AlertSender(this, copy.get(i), message).start();
        }
    }
}

/** Delivers one alert to one listener and removes it if the call fails. */
class AlertSender extends Thread {

    private AlertCenter center;
    private AlertListener listener;
    private String message;

    AlertSender(AlertCenter center, AlertListener listener, String message) {
        this.center = center;
        this.listener = listener;
        this.message = message;
    }

    @Override
    public void run() {
        try {
            listener.alert(message);
        } catch (Exception ex) {
            center.unregister(listener);
            System.out.println("Monitor unreachable, removed: " + ex.getMessage());
        }
    }
}
