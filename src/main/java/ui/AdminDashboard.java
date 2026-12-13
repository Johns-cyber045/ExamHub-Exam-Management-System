package ui;

import dao.SeatDAO;
import db.Db;
import model.User;
import ui.CrudPanel.Field;
import util.Theme;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.sql.Time;
import java.util.List;

public class AdminDashboard extends DashboardFrame {

    private final SeatDAO seats = new SeatDAO();

    public AdminDashboard(User user) {
        super(user, "Administrator");
        addPage("Overview", this::overview);
        addPage("Users", this::users);
        addPage("Departments", this::departments);
        addPage("Units", this::units);
        addPage("Lecturer Assignments", this::assignments);
        addPage("Rooms", this::rooms);
        addPage("Student Registrations", this::registrations);
        addPage("Exam Timetable", this::exams);
        addPage("Seat Allocations", this::seatList);
        addPage("Complaints", this::complaints);
        open();
    }

    private static JPanel transparent(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    private void showWarnings(List<String> warnings) {
        if (!warnings.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Some exams could not be seated:\n\n" + String.join("\n", warnings),
                    "Seat allocation warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ---------------- Overview ----------------
    private JComponent overview() throws SQLException {
        JPanel root = transparent(new BorderLayout(0, 20));

        JPanel stats = transparent(new GridLayout(2, 3, 16, 16));
        stats.add(new Theme.StatCard("Students", String.valueOf(
                Db.count("SELECT COUNT(*) FROM users WHERE role='STUDENT'")), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Lecturers", String.valueOf(
                Db.count("SELECT COUNT(*) FROM users WHERE role='LECTURER'")), Theme.SUCCESS));
        stats.add(new Theme.StatCard("Units", String.valueOf(
                Db.count("SELECT COUNT(*) FROM units")), Theme.WARNING));
        stats.add(new Theme.StatCard("Rooms", String.valueOf(
                Db.count("SELECT COUNT(*) FROM rooms")), new Color(124, 58, 237)));
        stats.add(new Theme.StatCard("Upcoming exams", String.valueOf(
                Db.count("SELECT COUNT(*) FROM exams WHERE exam_date >= CURDATE()")), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Pending complaints", String.valueOf(
                Db.count("SELECT COUNT(*) FROM complaints WHERE status='PENDING'")), Theme.DANGER));
        root.add(stats, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("Upcoming examinations", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(
                new String[]{"Unit Code", "Unit Name", "Room", "Date", "Start", "End", "Seated"},
                Db.query("SELECT u.unit_code, u.unit_name, r.room_name, e.exam_date, e.start_time, e.end_time, " +
                         "(SELECT COUNT(*) FROM seat_allocations s WHERE s.exam_id = e.exam_id) " +
                         "FROM exams e JOIN units u ON u.unit_id = e.unit_id JOIN rooms r ON r.room_id = e.room_id " +
                         "WHERE e.exam_date >= CURDATE() ORDER BY e.exam_date, e.start_time LIMIT 8").rows),
                BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Users ----------------
    private JComponent users() {
        CrudPanel p = new CrudPanel(
                "SELECT u.user_id, u.username AS Username, u.full_name AS Full_Name, u.role AS Role, " +
                "IFNULL(d.dept_name, '-') AS Department " +
                "FROM users u LEFT JOIN departments d ON d.dept_id = u.dept_id ORDER BY u.user_id DESC",
                "INSERT INTO users (username, full_name, password_hash, role, dept_id) VALUES (?,?,?,?,?)",
                "DELETE FROM users WHERE user_id=?", 1,
                Field.text("Username / Reg. No."),
                Field.text("Full name"),
                Field.password("Password"),
                Field.choice("Role", "STUDENT", "LECTURER", "HOD", "ADMIN"),
                Field.lookup("Department", "SELECT dept_id, dept_name FROM departments ORDER BY dept_name", true));
        p.setDeleteValidator(k -> ((Number) k[0]).intValue() == user.getId()
                ? "You cannot delete the account you are signed in with." : null);
        return p;
    }

    // ---------------- Departments ----------------
    private JComponent departments() {
        return new CrudPanel(
                "SELECT dept_id, dept_name AS Department FROM departments ORDER BY dept_name",
                "INSERT INTO departments (dept_name) VALUES (?)",
                "DELETE FROM departments WHERE dept_id=?", 1,
                Field.text("Department name"));
    }

    // ---------------- Units ----------------
    private JComponent units() {
        return new CrudPanel(
                "SELECT u.unit_id, u.unit_code AS Code, u.unit_name AS Unit_Name, d.dept_name AS Department " +
                "FROM units u JOIN departments d ON d.dept_id = u.dept_id ORDER BY u.unit_code",
                "INSERT INTO units (unit_code, unit_name, dept_id) VALUES (?,?,?)",
                "DELETE FROM units WHERE unit_id=?", 1,
                Field.text("Unit code"),
                Field.text("Unit name"),
                Field.lookup("Department", "SELECT dept_id, dept_name FROM departments ORDER BY dept_name", false));
    }

    // ---------------- Lecturer assignments ----------------
    private JComponent assignments() {
        return new CrudPanel(
                "SELECT lu.lecturer_id, lu.unit_id, l.full_name AS Lecturer, u.unit_code AS Code, u.unit_name AS Unit_Name " +
                "FROM lecturer_units lu JOIN users l ON l.user_id = lu.lecturer_id " +
                "JOIN units u ON u.unit_id = lu.unit_id ORDER BY l.full_name, u.unit_code",
                "INSERT INTO lecturer_units (lecturer_id, unit_id) VALUES (?,?)",
                "DELETE FROM lecturer_units WHERE lecturer_id=? AND unit_id=?", 2,
                Field.lookup("Lecturer", "SELECT user_id, CONCAT(username, ' - ', full_name) FROM users " +
                        "WHERE role='LECTURER' ORDER BY full_name", false),
                Field.lookup("Unit", "SELECT unit_id, CONCAT(unit_code, ' - ', unit_name) FROM units ORDER BY unit_code", false));
    }

    // ---------------- Rooms ----------------
    private JComponent rooms() {
        CrudPanel p = new CrudPanel(
                "SELECT room_id, room_name AS Room, capacity AS Capacity FROM rooms ORDER BY room_name",
                "INSERT INTO rooms (room_name, capacity) VALUES (?,?)",
                "DELETE FROM rooms WHERE room_id=?", 1,
                Field.text("Room name"),
                Field.number("Capacity (seats)"));
        p.setValidator(v -> ((Integer) v[1]) <= 0 ? "Capacity must be greater than zero." : null);
        return p;
    }

    // ---------------- Registrations ----------------
    private JComponent registrations() {
        CrudPanel p = new CrudPanel(
                "SELECT r.student_id, r.unit_id, st.username AS Reg_No, st.full_name AS Student, " +
                "u.unit_code AS Code, u.unit_name AS Unit_Name " +
                "FROM registrations r JOIN users st ON st.user_id = r.student_id " +
                "JOIN units u ON u.unit_id = r.unit_id ORDER BY st.username, u.unit_code",
                "INSERT INTO registrations (student_id, unit_id) VALUES (?,?)",
                "DELETE FROM registrations WHERE student_id=? AND unit_id=?", 2,
                Field.lookup("Student", "SELECT user_id, CONCAT(username, ' - ', full_name) FROM users " +
                        "WHERE role='STUDENT' ORDER BY username", false),
                Field.lookup("Unit", "SELECT unit_id, CONCAT(unit_code, ' - ', unit_name) FROM units ORDER BY unit_code", false));
        p.withCleanup("DELETE sa FROM seat_allocations sa JOIN exams e ON e.exam_id = sa.exam_id " +
                "WHERE sa.student_id=? AND e.unit_id=?");
        // A new registration automatically gets a seat for the unit's upcoming exam
        p.setOnAdded(() -> showWarnings(seats.allocateUpcoming()));
        return p;
    }

    // ---------------- Exam timetable ----------------
    private JComponent exams() {
        CrudPanel p = new CrudPanel(
                "SELECT e.exam_id, u.unit_code AS Code, u.unit_name AS Unit_Name, r.room_name AS Room, " +
                "e.exam_date AS Exam_Date, e.start_time AS Start_Time, e.end_time AS End_Time, " +
                "(SELECT COUNT(*) FROM seat_allocations s WHERE s.exam_id = e.exam_id) AS Seated " +
                "FROM exams e JOIN units u ON u.unit_id = e.unit_id JOIN rooms r ON r.room_id = e.room_id " +
                "ORDER BY e.exam_date, e.start_time",
                "INSERT INTO exams (unit_id, room_id, exam_date, start_time, end_time) VALUES (?,?,?,?,?)",
                "DELETE FROM exams WHERE exam_id=?", 1,
                Field.lookup("Unit", "SELECT unit_id, CONCAT(unit_code, ' - ', unit_name) FROM units ORDER BY unit_code", false),
                Field.lookup("Room", "SELECT room_id, CONCAT(room_name, ' (capacity ', capacity, ')') FROM rooms ORDER BY room_name", false),
                Field.date("Exam date"),
                Field.time("Start time"),
                Field.time("End time"));
        p.withCleanup("DELETE FROM seat_allocations WHERE exam_id=?");

        p.setValidator(v -> {
            try {
                Time start = (Time) v[3], end = (Time) v[4];
                if (!start.before(end)) return "End time must be after the start time.";

                long clash = Db.count("SELECT COUNT(*) FROM exams WHERE room_id=? AND exam_date=? " +
                        "AND start_time < ? AND end_time > ?", v[1], v[2], end, start);
                if (clash > 0) return "That room is already booked at an overlapping time.";

                long registered = Db.count("SELECT COUNT(*) FROM registrations WHERE unit_id=?", v[0]);
                long capacity = Db.count("SELECT capacity FROM rooms WHERE room_id=?", v[1]);
                if (registered > capacity) {
                    return "Room capacity (" + capacity + ") is smaller than the " + registered
                            + " students registered for this unit.";
                }
                return null;
            } catch (SQLException e) {
                return e.getMessage();
            }
        });

        // Seats are assigned automatically as soon as an exam is scheduled
        p.setOnAdded(() -> showWarnings(seats.allocateUpcoming()));

        p.addAction("Allocate Selected", Theme.PRIMARY, () -> {
            Object[] row = p.selectedRow();
            if (row == null) throw new Exception("Select an exam in the table first.");
            seats.allocate(((Number) row[0]).intValue());
            JOptionPane.showMessageDialog(this, "Seats allocated for " + row[1] + ".");
        });
        p.addAction("Allocate All Upcoming", Theme.SUCCESS, () -> {
            List<String> w = seats.allocateUpcoming();
            if (w.isEmpty()) JOptionPane.showMessageDialog(this, "Seats allocated for all upcoming exams.");
            else showWarnings(w);
        });
        return p;
    }

    // ---------------- Seat allocations (read-only) ----------------
    private JComponent seatList() {
        return new CrudPanel(
                "SELECT s.exam_id, s.student_id, u.unit_code AS Code, rm.room_name AS Room, e.exam_date AS Exam_Date, " +
                "st.username AS Reg_No, st.full_name AS Student, s.seat_number AS Seat " +
                "FROM seat_allocations s JOIN exams e ON e.exam_id = s.exam_id " +
                "JOIN units u ON u.unit_id = e.unit_id JOIN rooms rm ON rm.room_id = e.room_id " +
                "JOIN users st ON st.user_id = s.student_id " +
                "ORDER BY e.exam_date, u.unit_code, s.seat_number",
                null, null, 2);
    }

    // ---------------- Complaints (read-only) ----------------
    private JComponent complaints() {
        return new CrudPanel(
                "SELECT c.complaint_id, st.username AS Reg_No, st.full_name AS Student, u.unit_code AS Code, " +
                "c.message AS Complaint, c.status AS Status, c.created_at AS Submitted " +
                "FROM complaints c JOIN users st ON st.user_id = c.student_id " +
                "JOIN units u ON u.unit_id = c.unit_id ORDER BY c.created_at DESC",
                null, null, 1);
    }
}
