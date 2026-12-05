package bank.client;

import java.io.IOException;
import java.net.Socket;

/**
 * The socket of a teller and its flags. The methods are synchronized because the
 * window can disconnect while a network thread is reconnecting.
 */
class ConnectionState {

    private Socket socket;
    private boolean connected = false;
    private boolean closedByUser = false;

    /** The user asked to connect. */
    synchronized void start() {
        closedByUser = false;
    }

    /** Uses a new socket, unless the user has disconnected in the meantime. */
    synchronized boolean attach(Socket s) {
        if (closedByUser) {
            return false;
        }
        socket = s;
        connected = true;
        return true;
    }

    /** Closes the socket; the user still wants to be connected. */
    synchronized void drop() {
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ex) {
            System.out.println("Error closing socket");
        }
    }

    /** The user disconnected: also stops any reconnecting. */
    synchronized void close() {
        closedByUser = true;
        drop();
    }

    synchronized boolean isConnected() {
        return connected;
    }

    synchronized boolean isClosedByUser() {
        return closedByUser;
    }
}
