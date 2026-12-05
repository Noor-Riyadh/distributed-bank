package bank.client.ui;

import bank.client.TellerConnection;
import bank.common.RequestIds;
import bank.common.RequestParser;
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
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;

/** Teller window: connect, fill in a request, send it and see the reply. */
public class TellerFrame extends JFrame {

    private TellerConnection connection = new TellerConnection();
    private boolean busy = false;
    private boolean reconnecting = false;

    private JTextField hostField = Theme.field("localhost", 12);
    private JTextField portField = Theme.field("8000", 6);
    // a name is kept after reconnecting, so every window starts with one
    private JTextField nameField = Theme.field("desk-" + (System.currentTimeMillis() % 1000), 10);
    private JButton connectButton = Theme.button("Connect");
    private JButton disconnectButton = Theme.secondaryButton("Disconnect");
    private JLabel status = Theme.status();

    private JComboBox<String> operation = new JComboBox<>(
            new String[]{"BALANCE", "DEPOSIT", "WITHDRAW", "TRANSFER", "HISTORY"});
    // ids are global: each window starts from its own number
    private JTextField idField = Theme.field("" + RequestIds.firstId(), 16);
    private JTextField accountField = Theme.field("1001", 14);
    private JTextField toField = Theme.field("1002", 14);
    private JTextField amountField = Theme.field("100", 14);
    private JTextField countField = Theme.field("5", 14);
    private JLabel accountLabel = Theme.label("Account");
    private JLabel toLabel = Theme.label("To account");
    private JLabel amountLabel = Theme.label("Amount");
    private JLabel countLabel = Theme.label("Count");
    private JButton sendButton = Theme.button("Send");
    private JButton resendButton = Theme.secondaryButton("Resend last request");
    private JButton dropButton = Theme.secondaryButton("Simulate dropped connection");
    private JTextPane console = Theme.console();

    public TellerFrame() {
        super("Bank Teller");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        add(Theme.header("Bank Teller", "Send requests to the branch server", status),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        body.add(connectionCard(), BorderLayout.NORTH);
        body.add(requestCard(), BorderLayout.WEST);
        body.add(Theme.card("Console", Theme.scroll(console)), BorderLayout.CENTER);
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
                connection.close();
                Theme.append(console, "Disconnected", Theme.MUTED);
                showState();
            }
        });
        operation.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showFields();
            }
        });
        sendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String request = buildRequest();
                nextId();
                send(request, false, false);
            }
        });
        resendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                send(connection.getLastRequest(), true, false);
            }
        });

        dropButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String request = buildRequest();
                nextId();
                send(request, false, true);
            }
        });

        showFields();
        showState();
        // tall enough for TRANSFER, the operation with the most fields
        setMinimumSize(new Dimension(900, 700));
        setSize(1120, 720);
        setLocationByPlatform(true);
    }

    private JPanel connectionCard() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(Theme.label("Host"));
        row.add(hostField);
        row.add(Theme.label("Port"));
        row.add(portField);
        row.add(Theme.label("Name"));
        row.add(nameField);
        row.add(connectButton);
        row.add(disconnectButton);
        return Theme.card("Connection", row);
    }

    private JPanel requestCard() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        operation.setFont(Theme.NORMAL);
        operation.setBackground(Theme.CARD);

        addRow(form, 0, Theme.label("Operation"), operation);
        addRow(form, 1, Theme.label("Request id"), idField);
        addRow(form, 2, accountLabel, accountField);
        addRow(form, 3, toLabel, toField);
        addRow(form, 4, amountLabel, amountField);
        addRow(form, 5, countLabel, countField);
        addRow(form, 6, null, sendButton);
        addRow(form, 7, null, resendButton);
        addRow(form, 8, null, dropButton);

        // keeps the rows at the top of the card
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        top.setPreferredSize(new Dimension(340, 100));
        return Theme.card("Request", top);
    }

    private void addRow(JPanel form, int row, JLabel label, JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(5, 0, 5, 10);
        c.anchor = GridBagConstraints.WEST;
        if (label != null) {
            c.gridx = 0;
            form.add(label, c);
        }
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        form.add(component, c);
    }

    /** Shows only the fields that the selected operation uses. */
    private void showFields() {
        String command = selected();
        boolean transfer = command.equals("TRANSFER");
        boolean history = command.equals("HISTORY");
        boolean amount = !history && !command.equals("BALANCE");

        if (transfer) {
            accountLabel.setText("From account");
        } else {
            accountLabel.setText("Account");
        }
        toLabel.setVisible(transfer);
        toField.setVisible(transfer);
        amountLabel.setVisible(amount);
        amountField.setVisible(amount);
        countLabel.setVisible(history);
        countField.setVisible(history);
    }

    private String selected() {
        return "" + operation.getSelectedItem();
    }

    private String buildRequest() {
        String command = selected();
        String request = "REQ " + idField.getText() + " " + command + " " + accountField.getText();
        if (command.equals("TRANSFER")) {
            request = request + " " + toField.getText() + " " + amountField.getText();
        } else if (command.equals("HISTORY")) {
            request = request + " " + countField.getText();
        } else if (!command.equals("BALANCE")) {
            request = request + " " + amountField.getText();
        }
        return request;
    }

    private void nextId() {
        try {
            long id = Long.parseLong(idField.getText());
            idField.setText("" + (id + 1));
        } catch (Exception ex) {
            // not a number: leave it, the server will answer ERR bad request
            System.out.println("Request id is not a number");
        }
    }

    private void connect() {
        String host = hostField.getText();
        String name = nameField.getText();
        long number = 0;
        try {
            number = Long.parseLong(portField.getText());
        } catch (Exception ex) {
            System.out.println("Port is not a number");
        }
        if (number < 1 || number > 65535) {
            Theme.append(console, "Port must be a number from 1 to 65535", Theme.RED);
            return;
        }
        if (!name.equals("") && !RequestParser.isValidName(name)) {
            Theme.append(console, "The teller name must be one word without |", Theme.RED);
            return;
        }
        int port = (int) number;
        busy = true;
        showState();

        // network code never runs on the UI thread
        new Thread() {
            @Override
            public void run() {
                String message = "Connected to " + host + ":" + port;
                Color color = Theme.GREEN;
                try {
                    connection.connect(host, port, name);
                } catch (IOException ex) {
                    message = "Could not connect: " + ex.getMessage();
                    color = Theme.RED;
                }
                finish(message, color);
            }
        }.start();
    }

    private void send(String request, boolean resent, boolean drop) {
        if (request == null) {
            Theme.append(console, "Nothing to resend", Theme.MUTED);
            return;
        }
        if (resent) {
            Theme.append(console, "> " + request + "   (resent)", Theme.AMBER);
        } else {
            Theme.append(console, "> " + request, Theme.TEXT);
        }
        busy = true;
        showState();

        new Thread() {
            @Override
            public void run() {
                try {
                    String reply;
                    if (drop) {
                        reply = connection.sendAndDrop(request);
                    } else {
                        reply = connection.send(request);
                    }
                    finish(reply, replyColor(reply));
                } catch (IOException ex) {
                    if (connection.isClosedByUser()) {
                        finish("No reply: disconnected", Theme.RED);
                    } else {
                        showReconnecting();
                        String reply = connection.reconnectAndResend();
                        finish(reply, replyColor(reply));
                    }
                }
            }
        }.start();
    }

    private void showReconnecting() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                reconnecting = true;
                Theme.append(console, "Connection lost: reconnecting and sending the same request again",
                        Theme.AMBER);
                showState();
            }
        });
    }

    private Color replyColor(String reply) {
        if (reply.split(" ")[0].equals("OK")) {
            return Theme.GREEN;
        }
        return Theme.RED;
    }


    /** Called by a network thread when its work is done. */
    private void finish(String message, Color color) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Theme.append(console, message, color);
                busy = false;
                reconnecting = false;
                showState();
            }
        });
    }

    private void showState() {
        boolean connected = connection.isConnected();
        if (reconnecting && !connection.isClosedByUser()) {
            Theme.setStatus(status, "Reconnecting...", Theme.AMBER);
        } else if (connected) {
            Theme.setStatus(status, "Connected", Theme.GREEN);
        } else {
            Theme.setStatus(status, "Disconnected", Theme.RED);
        }
        hostField.setEnabled(!connected && !busy);
        portField.setEnabled(!connected && !busy);
        nameField.setEnabled(!connected && !busy);
        connectButton.setEnabled(!connected && !busy);
        // also usable while reconnecting, to give up
        disconnectButton.setEnabled(connected || reconnecting);
        sendButton.setEnabled(connected && !busy);
        resendButton.setEnabled(connected && !busy);
        dropButton.setEnabled(connected && !busy);
        dropButton.setToolTipText("Sends the request, then cuts the line before the reply arrives");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new TellerFrame().setVisible(true);
            }
        });
    }
}
