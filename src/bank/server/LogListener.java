package bank.server;

/**
 * Lets a window follow what the server does without the server knowing
 * anything about Swing.
 */
public interface LogListener {

    void lineLogged(String line, String reply, boolean duplicate);

    void tellersChanged(int count);
}
