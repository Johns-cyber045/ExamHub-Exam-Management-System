package ui;

import model.User;
import util.Theme;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Shared look for every role: dark sidebar, top bar and a content area that swaps pages. */
public abstract class DashboardFrame extends JFrame {

    public interface PageBuilder {
        JComponent build() throws Exception;
    }

    protected final User user;
    private final JPanel nav = new JPanel();
    private final JPanel holder = new JPanel(new BorderLayout());
    private final JLabel pageTitle = Theme.label("", new Font("Segoe UI", Font.BOLD, 22), Theme.TEXT);
    private final List<Theme.NavButton> buttons = new ArrayList<>();
    private Runnable firstPage;
    private Runnable current;

    protected DashboardFrame(User user, String portal) {
        super("ExamHub - " + portal);
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        setContentPane(root);

        root.add(buildSidebar(portal), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(buildTopBar(), BorderLayout.NORTH);
        holder.setOpaque(false);
        holder.setBorder(Theme.pad(24, 28, 24, 28));
        main.add(holder, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
    }

    /** Adds a sidebar item and the page it opens. The page is rebuilt each time it is opened (fresh data). */
    protected void addPage(String name, PageBuilder builder) {
        Theme.NavButton btn = new Theme.NavButton(name);
        Runnable show = () -> {
            for (Theme.NavButton b : buttons) b.setActive(b == btn);
            pageTitle.setText(name);
            holder.removeAll();
            try {
                holder.add(builder.build(), BorderLayout.CENTER);
            } catch (Exception ex) {
                ex.printStackTrace();
                holder.add(Theme.label("Could not load this page: " + ex.getMessage(), Theme.BOLD, Theme.DANGER),
                        BorderLayout.NORTH);
            }
            holder.revalidate();
            holder.repaint();
        };
        btn.addActionListener(e -> {
            current = show;
            show.run();
        });
        buttons.add(btn);
        nav.add(btn);
        nav.add(Box.createVerticalStrut(4));
        if (firstPage == null) {
            firstPage = () -> {
                current = show;
                show.run();
            };
        }
    }

    /** Re-opens the current page (reloads its data). */
    protected void refresh() {
        if (current != null) current.run();
    }

    protected void open() {
        if (firstPage != null) firstPage.run();
        setVisible(true);
    }

    private JComponent buildSidebar(String portal) {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(255, 0));

        // Brand
        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(Theme.pad(26, 22, 22, 22));
        brand.add(new Theme.Avatar("E", Theme.PRIMARY, 42), BorderLayout.WEST);
        JPanel names = new JPanel(new GridLayout(2, 1));
        names.setOpaque(false);
        names.add(Theme.label("ExamHub", new Font("Segoe UI", Font.BOLD, 20), Color.WHITE));
        names.add(Theme.label(portal, Theme.SMALL, new Color(148, 163, 184)));
        brand.add(names, BorderLayout.CENTER);
        side.add(brand, BorderLayout.NORTH);

        // Navigation
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setOpaque(false);
        nav.setBorder(Theme.pad(8, 12, 8, 12));
        side.add(nav, BorderLayout.CENTER);

        // Signed-in user + logout
        JPanel bottom = new JPanel(new BorderLayout(0, 14));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_HOVER),
                Theme.pad(16, 18, 20, 18)));

        JPanel who = new JPanel(new BorderLayout(10, 0));
        who.setOpaque(false);
        String initial = user.getFullName().isEmpty() ? "?" : user.getFullName().substring(0, 1).toUpperCase();
        who.add(new Theme.Avatar(initial, new Color(71, 85, 105), 38), BorderLayout.WEST);
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        info.add(Theme.label(user.getFullName(), Theme.BOLD, Color.WHITE));
        String role = user.getRole().substring(0, 1) + user.getRole().substring(1).toLowerCase();
        info.add(Theme.label(role, Theme.SMALL, new Color(148, 163, 184)));
        who.add(info, BorderLayout.CENTER);
        bottom.add(who, BorderLayout.NORTH);

        Theme.RoundButton logout = new Theme.RoundButton("Log out", new Color(51, 65, 85));
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        bottom.add(logout, BorderLayout.SOUTH);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JComponent buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                Theme.pad(0, 28, 0, 28)));
        bar.setPreferredSize(new Dimension(0, 68));
        bar.add(pageTitle, BorderLayout.WEST);
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy"));
        bar.add(Theme.label(today, Theme.FONT, Theme.MUTED), BorderLayout.EAST);
        return bar;
    }
}
