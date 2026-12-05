package bank.client;

import bank.common.RequestParser;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

/**
 * The teller's side of the connection. Used by the console client and by the
 * teller window.
 */
public class TellerConnection {

    private Socket socket;
    private DataOutputStream sendtoServer;
    private DataInputStream receiveFromServer;
    private boolean connected = false;
    private boolean closedByUser = false;

    // kept so that the last request can be sent again with the same id
    private String lastRequest = null;
    private String host;
    private int port;
    private String name;

    /** name is optional: use "" to let the server name this teller. */
    public void connect(String host, int port, String name) throws IOException {
        this.host = host;
        this.port = port;
        this.name = name;
        closedByUser = false;

        socket = new Socket(host, port);
        sendtoServer = new DataOutputStream(socket.getOutputStream());
        receiveFromServer = new DataInputStream(socket.getInputStream());

        // HELLO gets no reply, so only send a name the server will accept
        if (RequestParser.isOneWord(name)) {
            sendtoServer.writeUTF("HELLO " + name);
            sendtoServer.flush();
        }
        connected = true;
    }

    /** Sends one request and waits for its one reply. */
    public synchronized String send(String request) throws IOException {
        lastRequest = request;
        boolean answered = false;
        try {
            sendtoServer.writeUTF(request);
            sendtoServer.flush();
            String reply = receiveFromServer.readUTF();
            answered = true;
            return reply;
        } finally {
            // an exception got us here: the connection is not usable any more
            if (!answered) {
                connected = false;
            }
        }
    }

    public String reconnectAndResend() {
        // TODO (TEAMMATE, Task 3.B): called after the connection drops.
        //  1. close the old socket, then try connect(host, port, name) again a few
        //     times, with Thread.sleep between tries (try/catch and Thread.sleep
        //     as in lab3).
        //  2. After reconnecting, send lastRequest again WITHOUT changing it, so
        //     it keeps the same requestId, and return the reply.
        //  3. If every try fails, return "ERR could not reconnect".
        //  Stop retrying if isClosedByUser() becomes true (note that connect()
        //  sets it back to false).
        //  The console client and the teller window already call this method.
        return "ERR not implemented yet";
    }

    public void close() {
        closedByUser = true;
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ex) {
            System.out.println("Error closing socket");
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isClosedByUser() {
        return closedByUser;
    }

    public String getLastRequest() {
        return lastRequest;
    }
}
