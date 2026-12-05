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

    private static final int TRIES = 5;
    private static final int PAUSE = 1000;

    private ConnectionState state = new ConnectionState();
    private DataOutputStream sendtoServer;
    private DataInputStream receiveFromServer;
    private boolean dropNextReply = false;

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
        state.start();
        open();
    }

    /** Opens a socket and says HELLO. Also used when reconnecting. */
    private void open() throws IOException {
        Socket socket = new Socket(host, port);
        if (!state.attach(socket)) {
            socket.close();
            throw new IOException("disconnected by the user");
        }
        sendtoServer = new DataOutputStream(socket.getOutputStream());
        receiveFromServer = new DataInputStream(socket.getInputStream());

        // HELLO gets no reply, so only send a name the server will accept
        if (RequestParser.isValidName(name)) {
            sendtoServer.writeUTF("HELLO " + name);
            sendtoServer.flush();
        }
    }

    /** Sends one request and waits for its one reply. */
    public synchronized String send(String request) throws IOException {
        lastRequest = request;
        boolean answered = false;
        try {
            sendtoServer.writeUTF(request);
            sendtoServer.flush();
            if (dropNextReply) {
                // for the demonstration: cut the line before the reply is read
                dropNextReply = false;
                state.drop();
            }
            String reply = receiveFromServer.readUTF();
            answered = true;
            return reply;
        } finally {
            // an exception got us here: the connection is not usable any more
            if (!answered) {
                state.drop();
            }
        }
    }

    /**
     * Like send, but the connection is closed after the request has left and
     * before the reply is read, so the caller gets an IOException.
     */
    public synchronized String sendAndDrop(String request) throws IOException {
        dropNextReply = true;
        return send(request);
    }

    /**
     * Called after the connection drops (Task 3.B). Reconnects and sends the
     * last request again, unchanged, so it keeps the same requestId. The server
     * runs it only if it has not run it before.
     */
    public synchronized String reconnectAndResend() {
        if (lastRequest == null) {
            return "ERR could not reconnect";
        }
        for (int attempt = 1; attempt <= TRIES; attempt++) {
            if (state.isClosedByUser()) {
                break;
            }
            try {
                Thread.sleep(PAUSE);
                state.drop();
                open();
                return send(lastRequest);
            } catch (IOException ex) {
                System.out.println("Reconnect try " + attempt + " failed: " + ex.getMessage());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return "ERR could not reconnect";
    }

    public void close() {
        state.close();
    }

    public boolean isConnected() {
        return state.isConnected();
    }

    public boolean isClosedByUser() {
        return state.isClosedByUser();
    }

    public String getLastRequest() {
        return lastRequest;
    }
}
