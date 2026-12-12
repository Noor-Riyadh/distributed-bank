package bank.server;

import bank.common.Settings;
import bank.rmi.MonitorStarter;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The bank server: accepts tellers and starts one clientHandler thread for
 * each of them (Task 1.A).
 */
public class server extends Thread {

    private ServerSocket ss;
    private Bank bank;
    private ReplyCache cache;
    private TransactionLogger logger;
    private LogListener listener;

    // clients, running and tellerNumber are used only inside synchronized (clients)
    private ArrayList<clientHandler> clients = new ArrayList<>();
    private boolean running = true;
    private int tellerNumber = 0;

    public server(int port, Bank bank, ReplyCache cache, LogListener listener)
            throws IOException {
        this.ss = new ServerSocket(port);
        this.bank = bank;
        this.cache = cache;
        this.listener = listener;
        this.logger = new TransactionLogger(listener, bank.getTransactions());
    }

    @Override
    public void run() {
        try {
            while (true) {
                Socket s = ss.accept();

                synchronized (clients) {
                    if (!running) {
                        s.close();
                        break;
                    }
                    tellerNumber++;
                    String teller = "teller-" + tellerNumber;
                    clientHandler client = new clientHandler(s, teller, this, bank, cache, logger);
                    clients.add(client);
                    notifyCount();
                    client.start();
                    System.out.println(teller + " connected");
                }
            }
        } catch (IOException ex) {
            synchronized (clients) {
                // stopServer() closes the socket on purpose, that is not an error
                if (running) {
                    Logger.getLogger(server.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        }
    }

    public void removeClient(clientHandler client) {
        synchronized (clients) {
            clients.remove(client);
            notifyCount();
        }
    }

    public void stopServer() {
        synchronized (clients) {
            running = false;
            try {
                ss.close();
            } catch (IOException ex) {
                Logger.getLogger(server.class.getName()).log(Level.SEVERE, null, ex);
            }
            for (int i = 0; i < clients.size(); i++) {
                clients.get(i).close();
            }
        }
    }

    private void notifyCount() {
        if (listener != null) {
            listener.tellersChanged(clients.size());
        }
    }

    /** Arguments (both optional): RMI port and large-withdrawal threshold. */
    public static void main(String[] args) {
        long rmiPort = Settings.argument(args, 0, Settings.RMI_PORT);
        Bank bank = new Bank(Settings.argument(args, 1, Settings.LARGE_WITHDRAWAL));
        try {
            server bankServer = new server(8000, bank, new ReplyCache(), null);
            System.out.println("Waiting for tellers on port 8000...");
            bankServer.start();
            MonitorStarter.start(rmiPort, bank);
            System.out.println("Monitor bound as \"bank\" on RMI port " + rmiPort);
        } catch (IOException ex) {
            Logger.getLogger(server.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
