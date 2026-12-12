package bank.server.ui;

import bank.common.Settings;
import bank.rmi.MonitorStarter;
import bank.server.Account;
import bank.server.Bank;
import bank.server.LogListener;
import bank.server.ReplyCache;
import bank.server.server;
import bank.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Server window: start/stop, live log, connected tellers and balances. */
public class ServerFrame extends JFrame implements LogListener {

    private Bank bank;
    private long rmiPort;
    private ReplyCache cache = new ReplyCache();
    private server bankServer = null;

    private JTextField portField = Theme.field("8000", 6);
    private JButton startButton = Theme.button("Start");
    private JButton stopButton = Theme.secondaryButton("Stop");
    private JLabel status = Theme.status();
    private JLabel tellerCount = new JLabel("0");
    private JTextPane log = Theme.console();
    private DefaultTableModel accounts = new DefaultTableModel(
            new String[]{"Account", "Balance"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public ServerFrame(long rmiPort, long threshold) {
        super("Bank Server");
        this.rmiPort = rmiPort;
        this.bank = new Bank(threshold);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        add(Theme.header("Bank Server", "Branch requests over TCP", status),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        body.add(controls(), BorderLayout.NORTH);
        body.add(Theme.card("Live log  (also saved to transactions.log)", Theme.scroll(log)),
                BorderLayout.CENTER);
        body.add(sidePanel(), BorderLayout.EAST);
        add(body, BorderLayout.CENTER);

        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startServer();
            }
        });
        stopButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopServer();
            }
        });

        showStopped();
        refreshAccounts();
        // tall enough for every row of the accounts table
        setMinimumSize(new Dimension(900, 600));
        setSize(1120, 640);
        setLocationByPlatform(true);
    }

    private JPanel controls() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(Theme.label("Port"));
        row.add(portField);
        row.add(startButton);
        row.add(stopButton);
        return Theme.card("Server", row);
    }

    private JPanel sidePanel() {
        JPanel side = new JPanel(new BorderLayout(0, 14));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(280, 100));

        tellerCount.setFont(Theme.TITLE.deriveFont(36f));
        tellerCount.setForeground(Theme.ACCENT);
        side.add(Theme.card("Connected tellers", tellerCount), BorderLayout.NORTH);

        JTable table = new JTable(accounts);
        table.setFont(Theme.NORMAL);
        table.setRowHeight(30);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFocusable(false);
        table.setRowSelectionAllowed(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setFont(Theme.BOLD);
                setBackground(Theme.NAVY);
                setForeground(Color.WHITE);
                setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
                return this;
            }
        });
        // zebra rows
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                if (row % 2 == 0) {
                    setBackground(Theme.CARD);
                } else {
                    setBackground(Theme.STRIPE);
                }
                setForeground(Theme.TEXT);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
        JScrollPane scroll = Theme.scroll(table);
        side.add(Theme.card("Accounts", scroll), BorderLayout.CENTER);
        return side;
    }

    private void startServer() {
        long number = 0;
        try {
            number = Long.parseLong(portField.getText());
        } catch (Exception ex) {
            System.out.println("Port is not a number");
        }
        if (number < 1 || number > 65535) {
            Theme.append(log, "Port must be a number from 1 to 65535", Theme.RED);
            return;
        }
        startButton.setEnabled(false);
        int port = (int) number;

        // opening the socket is network work: keep it off the UI thread
        new Thread() {
            @Override
            public void run() {
                try {
                    server started = new server(port, bank, cache, ServerFrame.this);
                    started.start();
                    startMonitor();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            bankServer = started;
                            portField.setEnabled(false);
                            stopButton.setEnabled(true);
                            Theme.setStatus(status, "Running", Theme.GREEN);
                            Theme.append(log, "Waiting for tellers on port " + port, Theme.MUTED);
                        }
                    });
                } catch (IOException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            showStopped();
                            Theme.append(log, "Could not start: " + ex.getMessage(), Theme.RED);
                        }
                    });
                }
            }
        }.start();
    }

    /**
     * Binds the monitor once. It stays available when the tellers' server is
     * stopped, until the program is closed. Called from a background thread.
     */
    private void startMonitor() {
        String text = "Monitor bound as \"bank\" on RMI port " + rmiPort
                + ", large withdrawal: " + bank.getLargeWithdrawal() + " or more";
        Color color = Theme.MUTED;
        try {
            MonitorStarter.start(rmiPort, bank);
        } catch (IOException ex) {
            text = "Monitor (RMI) not available on port " + rmiPort + ": " + ex.getMessage();
            color = Theme.RED;
        }
        showLine(text, color);
    }

    private void showLine(String text, Color color) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Theme.append(log, text, color);
            }
        });
    }

    private void stopServer() {
        server stopping = bankServer;
        bankServer = null;
        stopButton.setEnabled(false);
        new Thread() {
            @Override
            public void run() {
                stopping.stopServer();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        showStopped();
                        Theme.append(log, "Server stopped", Theme.MUTED);
                    }
                });
            }
        }.start();
    }

    private void showStopped() {
        portField.setEnabled(true);
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        Theme.setStatus(status, "Stopped", Theme.RED);
    }

    private void refreshAccounts() {
        accounts.setRowCount(0);
        for (int i = 0; i < bank.getAccounts().size(); i++) {
            Account account = bank.getAccounts().get(i);
            accounts.addRow(new Object[]{account.getNumber(), account.getBalance()});
        }
    }

    // called from the server threads, so hand the work to the UI thread
    @Override
    public void lineLogged(String line, String reply, boolean duplicate) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Color color = Theme.GREEN;
                if (duplicate) {
                    color = Theme.AMBER;
                } else if (reply.split(" ")[0].equals("ERR")) {
                    color = Theme.RED;
                }
                Theme.append(log, line, color);
                refreshAccounts();
            }
        });
    }

    @Override
    public void alertLogged(String line) {
        showLine(line, Theme.RED);
    }

    @Override
    public void logFileFailed(String line) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Theme.append(log, "WARNING: not saved to transactions.log: " + line, Theme.RED);
            }
        });
    }

    @Override
    public void tellersChanged(int count) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                tellerCount.setText("" + count);
            }
        });
    }

    /** Arguments (both optional): RMI port and large-withdrawal threshold. */
    public static void main(String[] args) {
        long rmiPort = Settings.argument(args, 0, Settings.RMI_PORT);
        long threshold = Settings.argument(args, 1, Settings.LARGE_WITHDRAWAL);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new ServerFrame(rmiPort, threshold).setVisible(true);
            }
        });
    }
}
