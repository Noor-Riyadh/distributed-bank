package serverPackage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.jws.WebService;
import javax.jws.WebMethod;
import javax.jws.WebParam;

/**
 * Bank web service. It keeps no balances of its own: every operation is sent
 * to the bank-tcp server as one teller request, and the server's reply
 * ("OK ..." or "ERR ...") is returned unchanged.
 */
@WebService(serviceName = "bankService")
public class bankService {

    @WebMethod(operationName = "balance")
    public String balance(@WebParam(name = "id") long id,
            @WebParam(name = "account") long account) {
        return sendToBank("REQ " + id + " BALANCE " + account);
    }

    @WebMethod(operationName = "deposit")
    public String deposit(@WebParam(name = "id") long id,
            @WebParam(name = "account") long account,
            @WebParam(name = "amount") long amount) {
        return sendToBank("REQ " + id + " DEPOSIT " + account + " " + amount);
    }

    @WebMethod(operationName = "withdraw")
    public String withdraw(@WebParam(name = "id") long id,
            @WebParam(name = "account") long account,
            @WebParam(name = "amount") long amount) {
        return sendToBank("REQ " + id + " WITHDRAW " + account + " " + amount);
    }

    @WebMethod(operationName = "transfer")
    public String transfer(@WebParam(name = "id") long id,
            @WebParam(name = "fromAccount") long fromAccount,
            @WebParam(name = "toAccount") long toAccount,
            @WebParam(name = "amount") long amount) {
        return sendToBank("REQ " + id + " TRANSFER " + fromAccount + " "
                + toAccount + " " + amount);
    }

    @WebMethod(operationName = "history")
    public String history(@WebParam(name = "id") long id,
            @WebParam(name = "account") long account,
            @WebParam(name = "count") long count) {
        return sendToBank("REQ " + id + " HISTORY " + account + " " + count);
    }

    /** Sends one request to the TCP server, trying again if that fails. */
    private String sendToBank(String request) {
        try {
            return exchange(request);
        } catch (IOException ex) {
            Logger.getLogger(bankService.class.getName()).log(Level.SEVERE, null, ex);
            return retry(request);
        }
    }

    /** Connects to the TCP server, sends one request and reads its one reply. */
    private String exchange(String request) throws IOException {
        Socket s = null;
        try {
            s = new Socket("localhost", 8000);
            DataOutputStream send = new DataOutputStream(s.getOutputStream());
            DataInputStream receive = new DataInputStream(s.getInputStream());

            send.writeUTF("HELLO web");
            send.writeUTF(request);
            send.flush();
            return receive.readUTF();
        } finally {
            if (s != null) {
                try {
                    s.close();
                } catch (IOException ex) {
                    System.out.println("Error closing socket");
                }
            }
        }
    }

    /**
     * Tries a few more times (Task 3.B). The request is sent unchanged, so it
     * keeps its requestId: if the server had already run it and only the reply
     * was lost, the stored reply comes back and nothing runs twice.
     */
    private String retry(String request) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Thread.sleep(500);
                return exchange(request);
            } catch (IOException ex) {
                System.out.println("Retry " + attempt + " failed: " + ex.getMessage());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return "ERR server unavailable";
    }
}
