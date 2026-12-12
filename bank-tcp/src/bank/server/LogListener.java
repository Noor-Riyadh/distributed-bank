package bank.server;

/**
 * Lets a window follow what the server does without the server knowing
 * anything about Swing.
 */
public interface LogListener {

    void lineLogged(String line, String reply, boolean duplicate);

    /** A line was shown on screen but could not be written to the file. */
    void logFileFailed(String line);

    void tellersChanged(int count);

    /** An ALERT line was written (Part 2). */
    void alertLogged(String line);
}
