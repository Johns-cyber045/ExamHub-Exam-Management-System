package util;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/** Colours, fonts and custom-painted components that give the whole app its modern look. */
public class Theme {

    // ---------- Colours ----------
    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color SIDEBAR = new Color(15, 23, 42);
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);
    public static final Color BG = new Color(241, 245, 249);
    public static final Color TEXT = new Color(15, 23, 42);
    public static final Color MUTED = new Color(100, 116, 139);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color WARNING = new Color(217, 119, 6);

    // ---------- Fonts ----------
    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font BOLD = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font H1 = new Font("Segoe UI", Font.BOLD, 28);
    public static final Font H2 = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 12);

    public static void init() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("OptionPane.messageFont", FONT);
        UIManager.put("OptionPane.buttonFont", FONT);
    }

    // ---------- Small helpers ----------
    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static Border pad(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static void onChange(JTextField field, Runnable r) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    private static Border fieldBorder(Color c) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(c, 1),
                BorderFactory.createEmptyBorder(0, 10, 0, 10));
    }

    public static void styleField(JTextField f) {
        f.setFont(FONT);
        f.setForeground(TEXT);
        f.setCaretColor(PRIMARY);
        f.setPreferredSize(new Dimension(180, 40));
        f.setBorder(fieldBorder(BORDER));
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { f.setBorder(fieldBorder(PRIMARY)); }
            public void focusLost(FocusEvent e) { f.setBorder(fieldBorder(BORDER)); }
        });
    }

    public static JTextField field() {
        JTextField f = new JTextField();
        styleField(f);
        return f;
    }

    public static JPasswordField password() {
        JPasswordField f = new JPasswordField();
        styleField(f);
        f.setEchoChar('\u2022');
        return f;
    }

    public static void styleCombo(JComboBox<?> cb) {
        cb.setFont(FONT);
        cb.setBackground(Color.WHITE);
        cb.setPreferredSize(new Dimension(180, 40));
    }

    // ---------- Components ----------

    /** Rounded coloured button with hover effect. */
    public static class RoundButton extends JButton {
        private final Color base;
        private boolean hover;

        public RoundButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(BOLD);
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = !isEnabled() ? new Color(148, 163, 184) : (hover ? base.darker() : base);
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** White rounded panel with a soft shadow. */
    public static class Card extends JPanel {
        public Card() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(15, 23, 42, 14));
            g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 4, 18, 18);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 3, 18, 18);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 3, getHeight() - 4, 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Dashboard statistic tile with a coloured accent bar. */
    public static class StatCard extends Card {
        private final Color accent;

        public StatCard(String title, String value, Color accent) {
            this.accent = accent;
            setLayout(new BorderLayout(0, 6));
            add(label(title, SMALL, MUTED), BorderLayout.NORTH);
            add(label(value, new Font("Segoe UI", Font.BOLD, 30), accent), BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(accent);
            g2.fillRoundRect(0, 18, 4, getHeight() - 40, 4, 4);
            g2.dispose();
        }
    }

    /** Sidebar navigation button. */
    public static class NavButton extends JButton {
        private boolean active, hover;

        public NavButton(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.PLAIN, 15));
            setForeground(new Color(203, 213, 225));
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        public void setActive(boolean a) {
            active = a;
            setForeground(a ? Color.WHITE : new Color(203, 213, 225));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            } else if (hover) {
                g2.setColor(SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Round avatar with a letter inside. */
    public static class Avatar extends JComponent {
        private final String text;
        private final Color bg;
        private final int size;

        public Avatar(String text, Color bg, int size) {
            this.text = text;
            this.bg = bg;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillOval(0, 0, size - 1, size - 1);
            g2.setColor(Color.WHITE);
            g2.setFont(BOLD.deriveFont(size * 0.42f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (size - fm.stringWidth(text)) / 2, (size + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    // ---------- Tables ----------

    private static String format(Object v) {
        if (v == null) return "-";
        String s = v.toString();
        if (v instanceof Time) return s.substring(0, 5);
        if (v instanceof Timestamp || v instanceof LocalDateTime) {
            s = s.replace('T', ' ');
            return s.length() > 16 ? s.substring(0, 16) : s;
        }
        return s;
    }

    /** Applies the modern table look and returns it wrapped in a scroll pane. */
    public static JScrollPane table(JTable t) {
        t.setFont(FONT);
        t.setForeground(TEXT);
        t.setRowHeight(36);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(new Color(219, 234, 254));
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(100, 40));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, false, false, r, c);
                setBackground(new Color(248, 250, 252));
                setForeground(MUTED);
                setFont(BOLD);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                String s = format(v);
                super.getTableCellRendererComponent(tb, s, sel, false, r, c);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setFont(FONT);
                if (!sel) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(250, 251, 253));
                    setForeground(TEXT);
                }
                switch (s) {
                    case "PENDING":
                        setForeground(WARNING);
                        setFont(BOLD);
                        break;
                    case "RESOLVED":
                    case "A":
                    case "B":
                        setForeground(SUCCESS);
                        setFont(BOLD);
                        break;
                    case "REJECTED":
                    case "F":
                        setForeground(DANGER);
                        setFont(BOLD);
                        break;
                    default:
                        break;
                }
                return this;
            }
        };
        t.setDefaultRenderer(Object.class, cell);
        t.setDefaultRenderer(Number.class, cell);

        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    /** Read-only, sortable table from raw rows. */
    public static JScrollPane simpleTable(String[] cols, List<Object[]> rows) {
        DefaultTableModel m = new DefaultTableModel(rows.toArray(new Object[0][]), cols) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable t = new JTable(m);
        t.setAutoCreateRowSorter(true);
        return table(t);
    }
}
