package ui;

import dao.StudentDAO;
import model.User;
import util.Item;
import util.Theme;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class StudentDashboard extends DashboardFrame {

    private final StudentDAO dao = new StudentDAO();

    public StudentDashboard(User user) {
        super(user, "Student Portal");
        addPage("Dashboard", this::home);
        addPage("My Results", this::results);
        addPage("Exam Timetable", this::timetable);
        addPage("Complaints", this::complaints);
        open();
    }

    private static JPanel transparent(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    // ---------------- Home ----------------
    private JComponent home() throws SQLException {
        int id = user.getId();
        JPanel root = transparent(new BorderLayout(0, 20));

        JPanel welcome = transparent(new BorderLayout(0, 4));
        welcome.add(Theme.label("Welcome back, " + user.getFullName(), Theme.H1, Theme.TEXT), BorderLayout.NORTH);
        welcome.add(Theme.label("Registration number: " + user.getUsername(), Theme.FONT, Theme.MUTED), BorderLayout.CENTER);

        Object avg = dao.averageMark(id);
        JPanel stats = transparent(new GridLayout(1, 4, 16, 0));
        stats.add(new Theme.StatCard("Registered units", String.valueOf(dao.countRegistered(id)), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Average mark", avg == null ? "-" : avg.toString(), Theme.SUCCESS));
        stats.add(new Theme.StatCard("Upcoming exams", String.valueOf(dao.countUpcomingExams(id)), Theme.WARNING));
        stats.add(new Theme.StatCard("Pending complaints", String.valueOf(dao.countPendingComplaints(id)), Theme.DANGER));

        JPanel north = transparent(new BorderLayout(0, 18));
        north.add(welcome, BorderLayout.NORTH);
        north.add(stats, BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("Your next examinations", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(TIMETABLE_COLS, dao.getTimetable(id, true)), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Results ----------------
    private JComponent results() throws SQLException {
        List<Object[]> rows = dao.getResults(user.getId());
        double sum = 0;
        int passed = 0;
        for (Object[] r : rows) {
            if (r[4] != null) {
                double total = ((Number) r[4]).doubleValue();
                sum += total;
                if (total >= 40) passed++;
            }
        }
        String avg = rows.isEmpty() ? "-" : String.format("%.1f", sum / rows.size());

        JPanel root = transparent(new BorderLayout(0, 18));
        JPanel stats = transparent(new GridLayout(1, 3, 16, 0));
        stats.add(new Theme.StatCard("Units graded", String.valueOf(rows.size()), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Average mark", avg, Theme.SUCCESS));
        stats.add(new Theme.StatCard("Units passed", passed + " / " + rows.size(), Theme.WARNING));
        root.add(stats, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("Examination results", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(new String[]{"Unit Code", "Unit Name", "CAT", "Exam", "Total", "Grade"}, rows),
                BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Timetable ----------------
    private static final String[] TIMETABLE_COLS =
            {"Unit Code", "Unit Name", "Date", "Start", "End", "Room", "Seat No."};

    private JComponent timetable() throws SQLException {
        JPanel root = transparent(new BorderLayout());
        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("My examination timetable and seat numbers", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(TIMETABLE_COLS, dao.getTimetable(user.getId(), false)), BorderLayout.CENTER);
        card.add(Theme.label("Seat numbers show 'Pending' until the administrator allocates seats.",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Complaints ----------------
    private JComponent complaints() throws SQLException {
        JPanel root = transparent(new BorderLayout(0, 18));

        // --- form ---
        Theme.Card form = new Theme.Card();
        form.setLayout(new BorderLayout(0, 12));
        form.add(Theme.label("Submit a complaint about your marks", Theme.H2, Theme.TEXT), BorderLayout.NORTH);

        JComboBox<Item> units = new JComboBox<>();
        Theme.styleCombo(units);
        for (Object[] r : dao.getRegisteredUnits(user.getId())) {
            units.addItem(new Item(r[0], String.valueOf(r[1])));
        }

        JTextArea msg = new JTextArea(4, 40);
        msg.setFont(Theme.FONT);
        msg.setLineWrap(true);
        msg.setWrapStyleWord(true);
        msg.setBorder(Theme.pad(8, 10, 8, 10));
        JScrollPane msgScroll = new JScrollPane(msg);
        msgScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JPanel unitRow = transparent(new BorderLayout(0, 4));
        unitRow.add(Theme.label("Unit", Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
        unitRow.add(units, BorderLayout.CENTER);
        JPanel msgRow = transparent(new BorderLayout(0, 4));
        msgRow.add(Theme.label("Describe your complaint", Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
        msgRow.add(msgScroll, BorderLayout.CENTER);

        JPanel fields = transparent(new BorderLayout(0, 10));
        fields.add(unitRow, BorderLayout.NORTH);
        fields.add(msgRow, BorderLayout.CENTER);
        form.add(fields, BorderLayout.CENTER);

        Theme.RoundButton submit = new Theme.RoundButton("Submit Complaint", Theme.PRIMARY);
        submit.addActionListener(e -> {
            Item unit = (Item) units.getSelectedItem();
            String text = msg.getText().trim();
            if (unit == null) {
                JOptionPane.showMessageDialog(this, "You are not registered for any unit yet.");
                return;
            }
            if (text.length() < 10) {
                JOptionPane.showMessageDialog(this, "Please describe your complaint in at least 10 characters.");
                return;
            }
            try {
                dao.submitComplaint(user.getId(), ((Number) unit.getId()).intValue(), text);
                JOptionPane.showMessageDialog(this, "Your complaint has been submitted.");
                refresh();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not submit: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel foot = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.add(submit);
        form.add(foot, BorderLayout.SOUTH);
        root.add(form, BorderLayout.NORTH);

        // --- history ---
        Theme.Card hist = new Theme.Card();
        hist.setLayout(new BorderLayout(0, 12));
        hist.add(Theme.label("My complaints", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        hist.add(Theme.simpleTable(new String[]{"Unit", "Complaint", "Status", "Response", "Submitted"},
                dao.getComplaints(user.getId())), BorderLayout.CENTER);
        root.add(hist, BorderLayout.CENTER);
        return root;
    }
}
