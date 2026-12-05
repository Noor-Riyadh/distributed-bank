package bank.client;

import java.io.IOException;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple console teller.
 */
public class client {

    public static void main(String[] args) {
        TellerConnection connection = new TellerConnection();
        Scanner sc = new Scanner(System.in);

        try {
            System.out.println("Teller name (press Enter to skip):");
            String name = sc.nextLine();
            connection.connect("localhost", 8000, name);

            System.out.println("Connected. Type requests such as: REQ 101 BALANCE 1001");
            System.out.println("Type resend to send the last request again, exit to quit.");

            while (true) {
                String line = sc.nextLine();
                if (line.equals("exit")) {
                    break;
                }
                if (line.equals("resend")) {
                    line = connection.getLastRequest();
                    if (line == null) {
                        System.out.println("Nothing to resend");
                        continue;
                    }
                    System.out.println("> " + line + "   (resent)");
                }

                try {
                    System.out.println(connection.send(line));
                } catch (IOException ex) {
                    System.out.println("Connection lost: " + ex.getMessage());
                    System.out.println(connection.reconnectAndResend());
                    if (!connection.isConnected()) {
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            Logger.getLogger(client.class.getName()).log(Level.SEVERE, null, ex);
        }

        connection.close();
        sc.close();
    }
}
