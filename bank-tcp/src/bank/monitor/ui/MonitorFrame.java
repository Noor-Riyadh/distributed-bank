package bank.monitor.ui;

import bank.common.Settings;
import bank.monitor.AlertSink;
import bank.monitor.MonitorConnection;
import bank.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;

/**
 * Head office monitor: the three queries and the alerts as they arrive. All
 * calls to the server run in their own threads. Arguments (both optional):
 * host and RMI port.
 */
public class MonitorFrame extends JFrame implements AlertSink {

    private static final int BALANCE = 0;
    private static final int RECENT = 1;
    private static final int TOP = 2;

    // null while not connected; used only on the UI thread
    private MonitorConnection connection = null;

    private JTextField hostField;
    private JTextField portField;
    private JTextField accountField = Theme.field("1001", 10);
    private JTextField countField = Theme.field("10", 10);
    private JTextField topField = Theme.field("3", 10);
    private JButton connectButton = Theme.button("Connect");
    private JButton disconnectButton = Theme.secondaryButton("Disconnect");
    private JButton balanceButton = Theme.button("Get balance");
    private JButton recentButton = Theme.button("Recent transactions");
    private JButton topButton = Theme.button("Top accounts");
    private JLabel status = Theme.status();
    private JTextPane results = Theme.console();
    private JTextPane alerts = Theme.console();

    public MonitorFrame(String host, long port) {
        super("Head Office Monitor");
        hostField = Theme.field(host, 12);
        portField = Theme.field("" + port, 6);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        add(Theme.header("Head Office Monitor", "Remote view of the bank server over RMI",
                status), BorderLayout.NORTH);

        // the results get the room that is left above the alerts
        JPanel live = Theme.card("Live alerts", Theme.scroll(alerts));
        live.setPreferredSize(new Dimension(100, 180));
        JPanel answers = new JPanel(new BorderLayout(0, 14));
        answers.setOpaque(false);
        answers.add(Theme.card("Results", Theme.scroll(results)), BorderLayout.CENTER);
        answers.add(live, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        body.add(connectionCard(), BorderLayout.NORTH);
        body.add(queryCard(), BorderLayout.WEST);
        body.add(answers, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        connectButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                connect();
            }
        });
        disconnectButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                disconnect();
            }
        });
        balanceButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ask(BALANCE, accountField.getText());
            }
        });
        recentButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ask(RECENT, countField.getText());
            }
        });
        topButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ask(TOP, topField.getText());
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeWindow();
            }
        });

        showState();
        // tall enough for the three query buttons
        setMinimumSize(new Dimension(900, 700));
        setSize(1120, 720);
        setLocationByPlatform(true);
    }

    private JPanel connectionCard() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(Theme.label("Host"));
        row.add(hostField);
        row.add(Theme.label("RMI port"));
        row.add(portField);
        row.add(connectButton);
        row.add(disconnectButton);
        return Theme.card("Connection", row);
    }

    private JPanel queryCard() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addQuery(form, 0, "Account", accountField, balanceButton);
        addQuery(form, 1, "Number of lines", countField, recentButton);
        addQuery(form, 2, "Number of accounts", topField, topButton);

        // keeps the rows at the top of the card
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        top.setPreferredSize(new Dimension(300, 100));
        return Theme.card("Queries", top);
    }

    private void addQuery(JPanel form, int number, String text, JTextField field,
            JButton button) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = number * 3;
        c.insets = new Insets(6, 0, 4, 0);
        form.add(Theme.label(text), c);
        c.gridy = number * 3 + 1;
        c.insets = new Insets(0, 0, 6, 0);
        form.add(field, c);
        c.gridy = number * 3 + 2;
        c.insets = new Insets(0, 0, 14, 0);
        form.add(button, c);
    }

    private void connect() {
        String host = hostField.getText();
        long port = 0;
        try {
            port = Long.parseLong(portField.getText());
        } catch (Exception ex) {
            System.out.println("Port is not a number");
        }
        if (port < 1 || port > 65535) {
            Theme.append(results, "Port must be a number from 1 to 65535", Theme.RED);
            return;
        }
        long number = port;
        connectButton.setEnabled(false);
        new Thread() {
            @Override
            public void run() {
                MonitorConnection created = new MonitorConnection();
                String failure = null;
                try {
                    created.connect(host, number, MonitorFrame.this);
                } catch (Exception ex) {
                    failure = MonitorConnection.reason(ex);
                }
                String problem = failure;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (problem == null) {
                            connection = created;
                            Theme.append(results, "Connected to " + host + ":" + number,
                                    Theme.MUTED);
                        } else {
                            Theme.append(results, "Cannot reach the bank server: " + problem,
                                    Theme.RED);
                        }
                        showState();
                    }
                });
            }
        }.start();
    }

    private void disconnect() {
        MonitorConnection leaving = connection;
        connection = null;
        showState();
        Theme.append(results, "Disconnected", Theme.MUTED);
        new Thread() {
            @Override
            public void run() {
                unregister(leaving);
            }
        }.start();
    }

    private void unregister(MonitorConnection leaving) {
        try {
            leaving.unregister();
        } catch (Exception ex) {
            // the server is gone; it drops the listener at its next alert
            System.out.println("Could not unregister: " + MonitorConnection.reason(ex));
        }
    }

    /** Unregisters first, then closes the window for good. */
    private void closeWindow() {
        MonitorConnection leaving = connection;
        connection = null;
        setVisible(false);
        new Thread() {
            @Override
            public void run() {
                if (leaving != null) {
                    unregister(leaving);
                }
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        // closing once more, now ending the program
                        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                        dispatchEvent(new WindowEvent(MonitorFrame.this,
                                WindowEvent.WINDOW_CLOSING));
                    }
                });
            }
        }.start();
    }

    private void ask(int query, String text) {
        MonitorConnection current = connection;
        if (current == null) {
            return;
        }
        long value = 0;
        if (query != BALANCE) {
            try {
                value = Long.parseLong(text);
            } catch (Exception ex) {
                Theme.append(results, "Please enter a whole number", Theme.RED);
                return;
            }
        }
        int number = (int) value;
        new Thread() {
            @Override
            public void run() {
                try {
                    if (query == BALANCE) {
                        double balance = current.getBalance(text);
                        show("> getBalance(" + text + ")", Theme.TEXT);
                        show("" + balance, Theme.GREEN);
                    } else if (query == RECENT) {
                        List<String> lines = current.getRecentTransactions(number);
                        show("> getRecentTransactions(" + number + ")", Theme.TEXT);
                        showLines(lines);
                    } else {
                        List<String> lines = current.getTopAccounts(number);
                        show("> getTopAccounts(" + number + ")", Theme.TEXT);
                        showLines(lines);
                    }
                } catch (Exception ex) {
                    show("ERR " + MonitorConnection.reason(ex), Theme.RED);
                }
            }
        }.start();
    }

    private void showLines(List<String> lines) {
        if (lines.size() == 0) {
            show("(nothing)", Theme.MUTED);
        }
        for (int i = 0; i < lines.size(); i++) {
            show(lines.get(i), Theme.GREEN);
        }
    }

    // called from other threads, so hand the work to the UI thread
    private void show(String line, Color color) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Theme.append(results, line, color);
            }
        });
    }

    /** An alert from the server, called by the RMI thread. */
    @Override
    public void show(String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Theme.append(alerts, "ALERT: " + message, Theme.RED);
            }
        });
    }

    private void showState() {
        boolean connected = connection != null;
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        balanceButton.setEnabled(connected);
        recentButton.setEnabled(connected);
        topButton.setEnabled(connected);
        if (connected) {
            Theme.setStatus(status, "Connected", Theme.GREEN);
        } else {
            Theme.setStatus(status, "Disconnected", Theme.RED);
        }
    }

    public static void main(String[] args) {
        String host = "localhost";
        if (args.length > 0) {
            host = args[0];
        }
        String server = host;
        long port = Settings.argument(args, 1, Settings.RMI_PORT);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new MonitorFrame(server, port).setVisible(true);
            }
        });
    }
}
