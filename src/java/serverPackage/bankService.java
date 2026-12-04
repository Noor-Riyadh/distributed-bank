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

    /** Connects to the TCP server, sends one request and reads its one reply. */
    private String sendToBank(String request) {
        Socket s = null;
        try {
            s = new Socket("localhost", 8000);
            DataOutputStream send = new DataOutputStream(s.getOutputStream());
            DataInputStream receive = new DataInputStream(s.getInputStream());

            send.writeUTF("HELLO web");
            send.writeUTF(request);
            send.flush();
            return receive.readUTF();
        } catch (IOException ex) {
            Logger.getLogger(bankService.class.getName()).log(Level.SEVERE, null, ex);
            return retry(request);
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

    private String retry(String request) {
        // TODO (TEAMMATE, Task 3.B): called when the connection to the TCP
        // server fails or drops before the reply arrives.
        //  1. Try again a few times: open a new Socket, send "HELLO web" and
        //     then "request" WITHOUT changing it, so it keeps the same
        //     requestId (loop with try/catch and Thread.sleep, as in lab3).
        //  2. Return the reply as soon as one arrives.
        //  3. If every try fails, return "ERR server unavailable".
        //  Needs Task 3.A first: if the request was already executed and only
        //  the reply was lost, a retry without the reply cache runs it twice.
        return "ERR server unavailable";
    }
}
