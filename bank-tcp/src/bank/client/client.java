package bank.client;

import bank.common.RequestIds;
import bank.common.RequestParser;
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
            while (!name.equals("") && !RequestParser.isValidName(name)) {
                System.out.println("A name is one word without | . Try again:");
                name = sc.nextLine();
            }
            connection.connect("localhost", 8000, name);

            long first = RequestIds.firstId();
            System.out.println("Connected. Type requests such as: REQ " + first + " BALANCE 1001");
            System.out.println("Ids are shared by all tellers: use a new id for every new request,");
            System.out.println("for example counting up from " + first + ".");
            System.out.println("resend = send the last request again, exit = quit,");
            System.out.println("drop REQ ... = send the request, then cut the connection.");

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
                    if (line.split(" ")[0].equals("drop")) {
                        // "drop REQ 7 ..." -> "REQ 7 ..."
                        System.out.println(connection.sendAndDrop(withoutFirstWord(line)));
                    } else {
                        System.out.println(connection.send(line));
                    }
                } catch (IOException ex) {
                    System.out.println("Connection lost, reconnecting...");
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

    private static String withoutFirstWord(String line) {
        String[] words = line.split(" ");
        String rest = "";
        for (int i = 1; i < words.length; i++) {
            if (i > 1) {
                rest = rest + " ";
            }
            rest = rest + words[i];
        }
        return rest;
    }
}
