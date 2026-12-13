package ui;

import dao.LecturerDAO;
import db.Db;
import model.User;
import util.Item;
import util.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class LecturerDashboard extends DashboardFrame {

    private static final double MAX_CAT = 30;
    private static final double MAX_EXAM = 70;

    private final LecturerDAO dao = new LecturerDAO();

    public LecturerDashboard(User user) {
        super(user, "Lecturer Portal");
        addPage("Overview", this::overview);
        addPage("Enter Results", this::results);
        addPage("Student Complaints", this::complaints);
        open();
    }

    private static JPanel transparent(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    // ---------------- Overview ----------------
    private JComponent overview() throws SQLException {
        int id = user.getId();
        JPanel root = transparent(new BorderLayout(0, 20));

        JPanel welcome = transparent(new BorderLayout(0, 4));
        welcome.add(Theme.label("Welcome, " + user.getFullName(), Theme.H1, Theme.TEXT), BorderLayout.NORTH);
        welcome.add(Theme.label("Staff number: " + user.getUsername(), Theme.FONT, Theme.MUTED), BorderLayout.CENTER);

        JPanel stats = transparent(new GridLayout(1, 3, 16, 0));
        stats.add(new Theme.StatCard("Units I teach", String.valueOf(dao.countUnits(id)), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Students", String.valueOf(dao.countStudents(id)), Theme.SUCCESS));
        stats.add(new Theme.StatCard("Pending complaints", String.valueOf(dao.countPendingComplaints(id)), Theme.DANGER));

        JPanel north = transparent(new BorderLayout(0, 18));
        north.add(welcome, BorderLayout.NORTH);
        north.add(stats, BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("My units", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(new String[]{"Code", "Unit Name", "Students", "Results entered"},
                Db.query("SELECT u.unit_code, u.unit_name, " +
                         "(SELECT COUNT(*) FROM registrations rg WHERE rg.unit_id = u.unit_id), " +
                         "(SELECT COUNT(*) FROM results rs WHERE rs.unit_id = u.unit_id) " +
                         "FROM lecturer_units lu JOIN units u ON u.unit_id = lu.unit_id " +
                         "WHERE lu.lecturer_id=? ORDER BY u.unit_code", id).rows), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Enter / update results ----------------
    private JComponent results() throws SQLException {
        JPanel root = transparent(new BorderLayout(0, 16));

        List<Object[]> units = dao.getUnits(user.getId());
        if (units.isEmpty()) {
            Theme.Card empty = new Theme.Card();
            empty.setLayout(new BorderLayout());
            empty.add(Theme.label("You have not been assigned any units yet. Ask the administrator to assign you.",
                    Theme.FONT, Theme.MUTED), BorderLayout.NORTH);
            root.add(empty, BorderLayout.NORTH);
            return root;
        }

        // columns: 0 student_id (hidden), 1 reg no, 2 name, 3 CAT, 4 exam, 5 total, 6 grade
        String[] cols = {"id", "Reg. No.", "Student", "CAT (/30)", "Exam (/70)", "Total", "Grade"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return c == 3 || c == 4; }
        };
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        JScrollPane scroll = Theme.table(table);
        table.removeColumn(table.getColumnModel().getColumn(0));

        // live total + grade preview while typing
        final boolean[] updating = {false};
        model.addTableModelListener(e -> {
            if (updating[0] || e.getColumn() < 3 || e.getColumn() > 4) return;
            int r = e.getFirstRow();
            if (r < 0 || r >= model.getRowCount()) return;
            Double cat = parse(model.getValueAt(r, 3));
            Double exam = parse(model.getValueAt(r, 4));
            updating[0] = true;
            if (cat != null && exam != null) {
                double t = LecturerDAO.total(cat, exam);
                model.setValueAt(String.format("%.1f", t), r, 5);
                model.setValueAt(LecturerDAO.grade(t), r, 6);
            } else {
                model.setValueAt(null, r, 5);
                model.setValueAt(null, r, 6);
            }
            updating[0] = false;
        });

        JComboBox<Item> unitBox = new JComboBox<>();
        Theme.styleCombo(unitBox);
        unitBox.setPreferredSize(new Dimension(380, 40));
        for (Object[] u : units) unitBox.addItem(new Item(u[0], String.valueOf(u[1])));

        Runnable load = () -> {
            Item it = (Item) unitBox.getSelectedItem();
            if (it == null) return;
            try {
                updating[0] = true;
                model.setRowCount(0);
                for (Object[] r : dao.getStudentMarks(((Number) it.getId()).intValue())) model.addRow(r);
                updating[0] = false;
            } catch (SQLException ex) {
                updating[0] = false;
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };
        unitBox.addActionListener(e -> load.run());

        Theme.RoundButton save = new Theme.RoundButton("Save All Marks", Theme.SUCCESS);
        save.addActionListener(e -> {
            if (table.isEditing()) table.getCellEditor().stopCellEditing();
            Item it = (Item) unitBox.getSelectedItem();
            if (it == null) return;
            int unitId = ((Number) it.getId()).intValue();

            // validate everything first so nothing is half-saved
            for (int r = 0; r < model.getRowCount(); r++) {
                Object c = model.getValueAt(r, 3), x = model.getValueAt(r, 4);
                boolean hasCat = c != null && !c.toString().trim().isEmpty();
                boolean hasExam = x != null && !x.toString().trim().isEmpty();
                if (!hasCat && !hasExam) continue;
                String who = model.getValueAt(r, 1) + " (" + model.getValueAt(r, 2) + ")";
                Double cat = parse(c), exam = parse(x);
                if (cat == null || exam == null) {
                    JOptionPane.showMessageDialog(this, "Please enter valid numbers for both CAT and Exam for " + who + ".",
                            "Invalid marks", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (cat < 0 || cat > MAX_CAT || exam < 0 || exam > MAX_EXAM) {
                    JOptionPane.showMessageDialog(this, "Marks out of range for " + who + ".\nCAT must be 0-30 and Exam 0-70.",
                            "Invalid marks", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            int saved = 0;
            try {
                for (int r = 0; r < model.getRowCount(); r++) {
                    Double cat = parse(model.getValueAt(r, 3)), exam = parse(model.getValueAt(r, 4));
                    if (cat == null || exam == null) continue;
                    dao.saveResult(((Number) model.getValueAt(r, 0)).intValue(), unitId, cat, exam);
                    saved++;
                }
                JOptionPane.showMessageDialog(this, saved + " result(s) saved.");
                load.run();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not save: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));

        JPanel top = transparent(new BorderLayout(12, 0));
        JPanel pick = transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pick.add(Theme.label("Unit:", Theme.BOLD, Theme.MUTED));
        pick.add(unitBox);
        top.add(pick, BorderLayout.WEST);
        top.add(save, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(Theme.label("Double-click a CAT or Exam cell to type a mark. Total and grade update automatically " +
                "(A 70+, B 60+, C 50+, D 40+, F below 40). Click Save All Marks when done.",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        root.add(card, BorderLayout.CENTER);

        load.run();
        return root;
    }

    private static Double parse(Object v) {
        if (v == null) return null;
        String s = v.toString().trim();
        if (s.isEmpty() || s.equals("-")) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------- Complaints ----------------
    private JComponent complaints() throws SQLException {
        JPanel root = transparent(new BorderLayout(0, 16));

        // columns: 0 id (hidden), 1 reg, 2 name, 3 unit, 4 message, 5 status, 6 response, 7 submitted
        String[] cols = {"id", "Reg. No.", "Student", "Unit", "Complaint", "Status", "Response", "Submitted"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] r : dao.getComplaints(user.getId())) model.addRow(r);
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = Theme.table(table);
        table.removeColumn(table.getColumnModel().getColumn(0));

        Theme.Card tableCard = new Theme.Card();
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.add(Theme.label("Complaints about my units", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);
        root.add(tableCard, BorderLayout.CENTER);

        // --- response form ---
        Theme.Card form = new Theme.Card();
        form.setLayout(new BorderLayout(0, 10));
        form.add(Theme.label("Respond to the selected complaint", Theme.H2, Theme.TEXT), BorderLayout.NORTH);

        JTextArea text = new JTextArea(3, 40);
        text.setFont(Theme.FONT);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBorder(Theme.pad(8, 10, 8, 10));
        JScrollPane textScroll = new JScrollPane(text);
        textScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JComboBox<String> status = new JComboBox<>(new String[]{"RESOLVED", "REJECTED", "PENDING"});
        Theme.styleCombo(status);
        status.setPreferredSize(new Dimension(160, 40));

        Theme.RoundButton send = new Theme.RoundButton("Send Response", Theme.PRIMARY);

        JPanel row = transparent(new BorderLayout(12, 0));
        JPanel statusBox = transparent(new BorderLayout(0, 4));
        statusBox.add(Theme.label("Status", Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
        statusBox.add(status, BorderLayout.CENTER);
        JPanel textBox = transparent(new BorderLayout(0, 4));
        textBox.add(Theme.label("Your response to the student", Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
        textBox.add(textScroll, BorderLayout.CENTER);
        row.add(statusBox, BorderLayout.WEST);
        row.add(textBox, BorderLayout.CENTER);
        form.add(row, BorderLayout.CENTER);
        JPanel foot = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.add(send);
        form.add(foot, BorderLayout.SOUTH);
        root.add(form, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int r = table.getSelectedRow();
            if (r < 0) return;
            int m = table.convertRowIndexToModel(r);
            text.setText(String.valueOf(model.getValueAt(m, 6)));
            String st = String.valueOf(model.getValueAt(m, 5));
            status.setSelectedItem("PENDING".equals(st) ? "RESOLVED" : st);
        });

        send.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Select a complaint in the table first.");
                return;
            }
            String reply = text.getText().trim();
            if (reply.length() < 3) {
                JOptionPane.showMessageDialog(this, "Please write a response for the student.");
                return;
            }
            int m = table.convertRowIndexToModel(r);
            try {
                dao.respond(((Number) model.getValueAt(m, 0)).intValue(), (String) status.getSelectedItem(), reply);
                JOptionPane.showMessageDialog(this, "Response sent.");
                refresh();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not save: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return root;
    }
}
