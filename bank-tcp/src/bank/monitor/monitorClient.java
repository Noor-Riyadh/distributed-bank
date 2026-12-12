package bank.monitor;

import bank.common.Settings;
import java.util.List;
import java.util.Scanner;

/**
 * The console monitor of the head office. Arguments (both optional): host and
 * RMI port.
 */
public class monitorClient implements AlertSink {

    @Override
    public void show(String message) {
        System.out.println("ALERT: " + message);
    }

    public static void main(String[] args) {
        String host = "localhost";
        if (args.length > 0) {
            host = args[0];
        }
        long port = Settings.argument(args, 1, Settings.RMI_PORT);

        MonitorConnection connection = new MonitorConnection();
        try {
            connection.connect(host, port, new monitorClient());
        } catch (Exception ex) {
            System.out.println("Cannot reach the bank server: " + MonitorConnection.reason(ex));
            System.exit(1);
        }
        System.out.println("Monitor connected to " + host + ":" + port);
        System.out.println("Commands: getBalance <account>, getRecentTransactions <count>,");
        System.out.println("          getTopAccounts <n>, unregister, register, quit");

        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            String line;
            try {
                line = in.nextLine();
            } catch (Exception ex) {
                break;
            }
            // "getTopAccounts 2" and "getTopAccounts(2)" are both accepted;
            // split takes a pattern: here any run of spaces and brackets
            String[] words = line.split("[ ()]+");
            if (words.length == 1 && words[0].equals("quit")) {
                break;
            }
            run(connection, words);
        }
        try {
            connection.unregister();
        } catch (Exception ex) {
            System.out.println("Could not unregister: " + MonitorConnection.reason(ex));
        }
        // the exported callback object would otherwise keep the program running
        System.exit(0);
    }

    private static void run(MonitorConnection connection, String[] words) {
        try {
            if (words.length == 1 && words[0].equals("unregister")) {
                connection.unregister();
                System.out.println("No more alerts");
            } else if (words.length == 1 && words[0].equals("register")) {
                connection.register();
                System.out.println("Receiving alerts");
            } else if (words.length == 2 && words[0].equals("getBalance")) {
                System.out.println(connection.getBalance(words[1]));
            } else if (words.length == 2 && words[0].equals("getRecentTransactions")) {
                print(connection.getRecentTransactions((int) Long.parseLong(words[1])));
            } else if (words.length == 2 && words[0].equals("getTopAccounts")) {
                print(connection.getTopAccounts((int) Long.parseLong(words[1])));
            } else {
                System.out.println("Unknown command");
            }
        } catch (Exception ex) {
            System.out.println("ERR " + MonitorConnection.reason(ex));
        }
    }

    private static void print(List<String> lines) {
        if (lines.size() == 0) {
            System.out.println("(nothing)");
        }
        for (int i = 0; i < lines.size(); i++) {
            System.out.println(lines.get(i));
        }
    }
}
