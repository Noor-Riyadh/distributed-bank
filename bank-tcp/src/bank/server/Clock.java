package bank.server;

/**
 * The time used for the one-hour window of the alerts. The tests move it
 * forward, so they do not have to wait for an hour.
 */
public class Clock {

    private long moved = 0;

    public synchronized long now() {
        return System.currentTimeMillis() + moved;
    }

    public synchronized void advance(long milliseconds) {
        moved = moved + milliseconds;
    }
}
