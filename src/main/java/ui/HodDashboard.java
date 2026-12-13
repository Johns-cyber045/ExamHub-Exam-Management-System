package ui;

import db.Db;
import model.User;
import util.Theme;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

/** Head of Department: read-only view of the department's timetable and room use. */
public class HodDashboard extends DashboardFrame {

    private final int dept;   // safe to put in SQL: it is an int

    public HodDashboard(User user) {
        super(user, "Head of Department");
        this.dept = user.getDeptId() == null ? 0 : user.getDeptId();
        addPage("Overview", this::overview);
        addPage("Department Timetable", this::timetable);
        addPage("Room Allocations", this::rooms);
        addPage("Department Units", this::units);
        open();
    }

    private static JPanel transparent(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    // ---------------- Overview ----------------
    private JComponent overview() throws SQLException {
        String deptName = String.valueOf(Db.scalar("SELECT IFNULL(MAX(dept_name), 'Unassigned') FROM departments WHERE dept_id=?", dept));

        JPanel root = transparent(new BorderLayout(0, 20));
        JPanel welcome = transparent(new BorderLayout(0, 4));
        welcome.add(Theme.label("Welcome, " + user.getFullName(), Theme.H1, Theme.TEXT), BorderLayout.NORTH);
        welcome.add(Theme.label("Department: " + deptName, Theme.FONT, Theme.MUTED), BorderLayout.CENTER);

        JPanel stats = transparent(new GridLayout(1, 4, 16, 0));
        stats.add(new Theme.StatCard("Department units", String.valueOf(
                Db.count("SELECT COUNT(*) FROM units WHERE dept_id=?", dept)), Theme.PRIMARY));
        stats.add(new Theme.StatCard("Students registered", String.valueOf(
                Db.count("SELECT COUNT(DISTINCT rg.student_id) FROM registrations rg " +
                         "JOIN units u ON u.unit_id = rg.unit_id WHERE u.dept_id=?", dept)), Theme.SUCCESS));
        stats.add(new Theme.StatCard("Upcoming exams", String.valueOf(
                Db.count("SELECT COUNT(*) FROM exams e JOIN units u ON u.unit_id = e.unit_id " +
                         "WHERE u.dept_id=? AND e.exam_date >= CURDATE()", dept)), Theme.WARNING));
        stats.add(new Theme.StatCard("Rooms in use", String.valueOf(
                Db.count("SELECT COUNT(DISTINCT e.room_id) FROM exams e JOIN units u ON u.unit_id = e.unit_id " +
                         "WHERE u.dept_id=?", dept)), new Color(124, 58, 237)));

        JPanel north = transparent(new BorderLayout(0, 18));
        north.add(welcome, BorderLayout.NORTH);
        north.add(stats, BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("Next examinations in my department", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.simpleTable(
                new String[]{"Code", "Unit Name", "Room", "Date", "Start", "End"},
                Db.query("SELECT u.unit_code, u.unit_name, r.room_name, e.exam_date, e.start_time, e.end_time " +
                         "FROM exams e JOIN units u ON u.unit_id = e.unit_id JOIN rooms r ON r.room_id = e.room_id " +
                         "WHERE u.dept_id=? AND e.exam_date >= CURDATE() " +
                         "ORDER BY e.exam_date, e.start_time LIMIT 8", dept).rows), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // ---------------- Department timetable ----------------
    private JComponent timetable() {
        return new CrudPanel(
                "SELECT e.exam_id, u.unit_code AS Code, u.unit_name AS Unit_Name, r.room_name AS Room, " +
                "e.exam_date AS Exam_Date, e.start_time AS Start_Time, e.end_time AS End_Time, " +
                "(SELECT COUNT(*) FROM registrations rg WHERE rg.unit_id = u.unit_id) AS Students " +
                "FROM exams e JOIN units u ON u.unit_id = e.unit_id JOIN rooms r ON r.room_id = e.room_id " +
                "WHERE u.dept_id=" + dept + " ORDER BY e.exam_date, e.start_time",
                null, null, 1);
    }

    // ---------------- Room allocations ----------------
    private JComponent rooms() {
        return new CrudPanel(
                "SELECT e.exam_id, r.room_name AS Room, r.capacity AS Capacity, e.exam_date AS Exam_Date, " +
                "e.start_time AS Start_Time, e.end_time AS End_Time, u.unit_code AS Code, " +
                "(SELECT COUNT(*) FROM seat_allocations s WHERE s.exam_id = e.exam_id) AS Seated, " +
                "CONCAT(ROUND(100 * (SELECT COUNT(*) FROM seat_allocations s WHERE s.exam_id = e.exam_id) / r.capacity), '%') AS Room_Usage " +
                "FROM exams e JOIN units u ON u.unit_id = e.unit_id JOIN rooms r ON r.room_id = e.room_id " +
                "WHERE u.dept_id=" + dept + " ORDER BY r.room_name, e.exam_date, e.start_time",
                null, null, 1);
    }

    // ---------------- Department units ----------------
    private JComponent units() {
        return new CrudPanel(
                "SELECT u.unit_id, u.unit_code AS Code, u.unit_name AS Unit_Name, " +
                "IFNULL((SELECT GROUP_CONCAT(l.full_name SEPARATOR ', ') FROM lecturer_units lu " +
                "JOIN users l ON l.user_id = lu.lecturer_id WHERE lu.unit_id = u.unit_id), 'Unassigned') AS Lecturers, " +
                "(SELECT COUNT(*) FROM registrations rg WHERE rg.unit_id = u.unit_id) AS Students " +
                "FROM units u WHERE u.dept_id=" + dept + " ORDER BY u.unit_code",
                null, null, 1);
    }
}
