package bank.monitor;

/** Whatever shows the alerts of a monitor: the console or the window. */
public interface AlertSink {

    void show(String message);
}
