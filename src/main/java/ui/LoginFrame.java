package ui;

import dao.UserDAO;
import model.User;
import util.Theme;

import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {

    private final JTextField username = Theme.field();
    private final JPasswordField password = Theme.password();
    private final JLabel error = Theme.label(" ", Theme.SMALL, Theme.DANGER);
    private final Theme.RoundButton loginBtn = new Theme.RoundButton("Sign In", Theme.PRIMARY);

    public LoginFrame() {
        super("ExamHub - Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 620);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(buildBrandPanel());
        root.add(buildFormPanel());
        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
    }

    // ---------- Left side: branding ----------
    private JComponent buildBrandPanel() {
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), getHeight(), new Color(37, 99, 235)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(-120, getHeight() - 260, 380, 380);
                g2.fillOval(getWidth() - 200, -100, 320, 320);
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillOval(getWidth() - 320, getHeight() - 200, 260, 260);
                g2.dispose();
            }
        };

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

        text.add(new Theme.Avatar("E", Theme.PRIMARY, 56));
        text.add(Box.createVerticalStrut(22));
        text.add(Theme.label("ExamHub", new Font("Segoe UI", Font.BOLD, 40), Color.WHITE));
        text.add(Box.createVerticalStrut(6));
        text.add(Theme.label("University Examination Management System", new Font("Segoe UI", Font.PLAIN, 16),
                new Color(191, 219, 254)));
        text.add(Box.createVerticalStrut(40));
        String[] features = {"Instant access to your results", "Exam timetables and seat numbers",
                "Raise and track mark complaints", "Secure role-based access"};
        for (String f : features) {
            text.add(Theme.label("\u2022  " + f, new Font("Segoe UI", Font.PLAIN, 15), new Color(226, 232, 240)));
            text.add(Box.createVerticalStrut(12));
        }
        p.add(text);
        return p;
    }

    // ---------- Right side: form ----------
    private JComponent buildFormPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        int row = 0;
        g.gridy = row++;
        g.insets = new Insets(0, 0, 4, 0);
        form.add(Theme.label("Welcome back", Theme.H1, Theme.TEXT), g);
        g.gridy = row++;
        g.insets = new Insets(0, 0, 28, 0);
        form.add(Theme.label("Sign in to continue to your portal", Theme.FONT, Theme.MUTED), g);

        g.gridy = row++;
        g.insets = new Insets(0, 0, 6, 0);
        form.add(Theme.label("Username / Registration number", Theme.BOLD, Theme.TEXT), g);
        g.gridy = row++;
        g.insets = new Insets(0, 0, 16, 0);
        username.setPreferredSize(new Dimension(360, 44));
        form.add(username, g);

        g.gridy = row++;
        g.insets = new Insets(0, 0, 6, 0);
        form.add(Theme.label("Password", Theme.BOLD, Theme.TEXT), g);
        g.gridy = row++;
        g.insets = new Insets(0, 0, 8, 0);
        password.setPreferredSize(new Dimension(360, 44));
        form.add(password, g);

        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(Theme.SMALL);
        show.setForeground(Theme.MUTED);
        show.setFocusPainted(false);
        show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : '\u2022'));
        g.gridy = row++;
        g.insets = new Insets(0, 0, 8, 0);
        form.add(show, g);

        g.gridy = row++;
        g.insets = new Insets(0, 0, 10, 0);
        form.add(error, g);

        loginBtn.setPreferredSize(new Dimension(360, 46));
        loginBtn.addActionListener(e -> doLogin());
        g.gridy = row++;
        g.insets = new Insets(0, 0, 18, 0);
        form.add(loginBtn, g);

        g.gridy = row;
        g.insets = new Insets(0, 0, 0, 0);
        form.add(Theme.label("Forgot your password? Contact the system administrator.", Theme.SMALL, Theme.MUTED), g);

        p.add(form);
        return p;
    }

    private void doLogin() {
        String u = username.getText().trim();
        String pw = new String(password.getPassword());
        if (u.isEmpty() || pw.isEmpty()) {
            error.setText("Please enter your username and password.");
            return;
        }
        error.setText(" ");
        loginBtn.setEnabled(false);
        loginBtn.setText("Signing in...");

        new SwingWorker<User, Void>() {
            private Exception failure;

            @Override
            protected User doInBackground() {
                try {
                    return new UserDAO().login(u, pw);
                } catch (Exception e) {
                    failure = e;
                    return null;
                }
            }

            @Override
            protected void done() {
                loginBtn.setEnabled(true);
                loginBtn.setText("Sign In");
                if (failure != null) {
                    failure.printStackTrace();
                    error.setText("Cannot reach the database. Is MySQL running?");
                    return;
                }
                User user;
                try {
                    user = get();
                } catch (Exception e) {
                    user = null;
                }
                if (user == null) {
                    error.setText("Invalid username or password.");
                    return;
                }
                openDashboard(user);
            }
        }.execute();
    }

    private void openDashboard(User user) {
        switch (user.getRole()) {
            case "STUDENT":
                new StudentDashboard(user);
                break;
            case "ADMIN":
                new AdminDashboard(user);
                break;
            case "LECTURER":
                new LecturerDashboard(user);
                break;
            case "HOD":
                new HodDashboard(user);
                break;
            default:
                JOptionPane.showMessageDialog(this, "Unknown role: " + user.getRole());
                return;
        }
        dispose();
    }
}
