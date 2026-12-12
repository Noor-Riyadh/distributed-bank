package bank.web;

import bank.common.Settings;
import bank.monitor.MonitorConnection;
import bank.rmi.Monitor;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import javax.jws.WebMethod;
import javax.jws.WebParam;
import javax.jws.WebService;
import javax.xml.ws.Endpoint;

/**
 * Optional web service of the monitor (Part 2, bonus). It is one more RMI
 * client of the server, so the server does not depend on it. It needs JDK 1.8:
 * newer JDKs no longer contain JAX-WS. Arguments (all optional): web port, RMI
 * host and RMI port.
 */
@WebService(serviceName = "bankMonitor")
public class MonitorWebService {

    private String host;
    private long port;

    public MonitorWebService() {
        this("localhost", Settings.RMI_PORT);
    }

    private MonitorWebService(String host, long port) {
        this.host = host;
        this.port = port;
    }

    @WebMethod(operationName = "getBalance")
    public double getBalance(@WebParam(name = "account") String account)
            throws RemoteException {
        Monitor bank = monitor();
        try {
            return bank.getBalance(account);
        } catch (RemoteException ex) {
            // a short fault text instead of the RMI wrapping
            throw new RemoteException(MonitorConnection.reason(ex));
        }
    }

    @WebMethod(operationName = "getRecentTransactions")
    public List<String> getRecentTransactions(@WebParam(name = "count") int count)
            throws RemoteException {
        return monitor().getRecentTransactions(count);
    }

    @WebMethod(operationName = "getTopAccounts")
    public List<String> getTopAccounts(@WebParam(name = "n") int n) throws RemoteException {
        return monitor().getTopAccounts(n);
    }

    /** Looked up on every call, so a restarted bank server is found again. */
    private Monitor monitor() throws RemoteException {
        try {
            Registry reg = LocateRegistry.getRegistry(host, (int) port);
            return (Monitor) reg.lookup(Settings.RMI_NAME);
        } catch (Exception ex) {
            throw new RemoteException("bank server unavailable");
        }
    }

    public static void main(String[] args) {
        long webPort = Settings.argument(args, 0, Settings.WEB_PORT);
        String host = "localhost";
        if (args.length > 1) {
            host = args[1];
        }
        long rmiPort = Settings.argument(args, 2, Settings.RMI_PORT);

        String address = "http://localhost:" + webPort + "/bankMonitor";
        try {
            Endpoint.publish(address, new MonitorWebService(host, rmiPort));
            System.out.println("Web service running: " + address + "?wsdl");
        } catch (Exception ex) {
            System.out.println("Cannot start on port " + webPort
                    + " (is GlassFish running?): " + ex.getMessage());
        }
    }
}
