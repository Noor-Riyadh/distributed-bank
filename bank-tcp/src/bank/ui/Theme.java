package bank.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Colors, fonts and small building blocks shared by the windows. */
public class Theme {

    public static final Color NAVY = new Color(0x0F1E3D);
    public static final Color NAVY_LIGHT = new Color(0x1C3058);
    public static final Color ACCENT = new Color(0x0E8C7F);
    public static final Color ACCENT_HOVER = new Color(0x12A594);
    public static final Color BACKGROUND = new Color(0xF3F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xDDE2EC);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color STRIPE = new Color(0xF1F5F9);
    public static final Color DISABLED = new Color(0xB8C1CF);

    public static final Color GREEN = new Color(0x15803D);
    public static final Color RED = new Color(0xC0392B);
    public static final Color AMBER = new Color(0xB45309);

    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font BOLD = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 14);

    /**
     * Gives a window a smallest size. On a scaled screen (125% and so on)
     * Windows lets it be dragged smaller than setMinimumSize says, so the size
     * is put back shortly after the dragging stops. Doing it while the window
     * is still being dragged leaves the contents and the frame out of step.
     */
    public static void keepMinimumSize(final JFrame frame, final int width, final int height) {
        frame.setMinimumSize(new Dimension(width, height));
        final Timer settled = new Timer(250, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int wide = frame.getWidth();
                int high = frame.getHeight();
                if (wide < width || high < height) {
                    frame.setSize(wide < width ? width : wide, high < height ? height : high);
                    frame.validate();
                }
            }
        });
        settled.setRepeats(false);
        frame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                settled.restart();
            }
        });
    }

    /** Dark header with a title on the left and a component on the right. */
    public static JPanel header(String title, String subtitle, JComponent right) {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, ACCENT),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));

        JPanel text = new JPanel(new BorderLayout());
        text.setOpaque(false);
        JLabel top = new JLabel(title);
        top.setFont(TITLE);
        top.setForeground(Color.WHITE);
        JLabel bottom = new JLabel(subtitle);
        bottom.setFont(SMALL);
        bottom.setForeground(new Color(0xB6C2DA));
        text.add(top, BorderLayout.NORTH);
        text.add(bottom, BorderLayout.SOUTH);

        header.add(text, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /** White box with a heading, used to group related controls. */
    public static JPanel card(String heading, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 16, 16)));
        JLabel title = new JLabel(heading);
        title.setFont(BOLD);
        title.setForeground(NAVY);
        card.add(title, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(MUTED);
        return label;
    }

    public static JTextField field(String text, int columns) {
        JTextField field = new JTextField(text, columns);
        field.setFont(NORMAL);
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        return field;
    }

    /** Filled button with rounded corners and a hover effect. */
    public static JButton button(String text) {
        return new FlatButton(text, ACCENT, ACCENT_HOVER);
    }

    /** Dark variant for the less important action. */
    public static JButton secondaryButton(String text) {
        return new FlatButton(text, NAVY_LIGHT, new Color(0x2B4577));
    }

    public static JTextPane console() {
        JTextPane pane = new JTextPane() {
            // keep each log line on one line and scroll sideways instead
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getUI().getPreferredSize(this).width <= getParent().getSize().width;
            }
        };
        pane.setEditable(false);
        pane.setFont(MONO);
        pane.setBackground(CARD);
        pane.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return pane;
    }

    public static JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(CARD);
        return scroll;
    }

    /** Adds one colored line to a console. */
    public static void append(JTextPane pane, String line, Color color) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        StyledDocument document = pane.getStyledDocument();
        try {
            document.insertString(document.getLength(), line + "\n", style);
        } catch (BadLocationException ex) {
            System.out.println(line);
        }
        pane.setCaretPosition(document.getLength());
    }

    /** A colored dot followed by a status text, for the dark header. */
    public static JLabel status() {
        JLabel status = new JLabel();
        status.setFont(BOLD);
        status.setOpaque(true);
        status.setBackground(Color.WHITE);
        status.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        status.setPreferredSize(new Dimension(170, 34));
        status.setHorizontalAlignment(JLabel.CENTER);
        return status;
    }

    public static void setStatus(JLabel status, String text, Color color) {
        status.setText("●  " + text);
        status.setForeground(color);
    }

    private static class FlatButton extends JButton {

        private final Color normal;
        private final Color hover;
        private boolean mouseOver = false;

        FlatButton(String text, Color normal, Color hover) {
            super(text);
            this.normal = normal;
            this.hover = hover;
            setFont(BOLD);
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    mouseOver = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    mouseOver = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (!isEnabled()) {
                g2.setColor(DISABLED);
            } else if (mouseOver) {
                g2.setColor(hover);
            } else {
                g2.setColor(normal);
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
