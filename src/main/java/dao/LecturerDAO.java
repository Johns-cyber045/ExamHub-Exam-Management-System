package dao;

import db.Db;

import java.sql.SQLException;
import java.util.List;

public class LecturerDAO {

    /** id + "CODE - Name" of every unit this lecturer teaches. */
    public List<Object[]> getUnits(int lecturerId) throws SQLException {
        return Db.query(
                "SELECT u.unit_id, CONCAT(u.unit_code, ' - ', u.unit_name) " +
                "FROM lecturer_units lu JOIN units u ON u.unit_id = lu.unit_id " +
                "WHERE lu.lecturer_id=? ORDER BY u.unit_code", lecturerId).rows;
    }

    /** Every student registered for the unit, with any marks already entered. */
    public List<Object[]> getStudentMarks(int unitId) throws SQLException {
        return Db.query(
                "SELECT st.user_id, st.username, st.full_name, r.cat_mark, r.exam_mark, r.total_mark, r.grade " +
                "FROM registrations reg " +
                "JOIN users st ON st.user_id = reg.student_id " +
                "LEFT JOIN results r ON r.student_id = reg.student_id AND r.unit_id = reg.unit_id " +
                "WHERE reg.unit_id=? ORDER BY st.username", unitId).rows;
    }

    public static double total(double cat, double exam) {
        return cat + exam;
    }

    public static String grade(double total) {
        if (total >= 70) return "A";
        if (total >= 60) return "B";
        if (total >= 50) return "C";
        if (total >= 40) return "D";
        return "F";
    }

    /** Inserts or updates one student's result. CAT is out of 30, exam out of 70. */
    public void saveResult(int studentId, int unitId, double cat, double exam) throws SQLException {
        double total = total(cat, exam);
        String g = grade(total);
        Db.update(
                "INSERT INTO results (student_id, unit_id, cat_mark, exam_mark, total_mark, grade) " +
                "VALUES (?,?,?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE cat_mark=VALUES(cat_mark), exam_mark=VALUES(exam_mark), " +
                "total_mark=VALUES(total_mark), grade=VALUES(grade)",
                studentId, unitId, cat, exam, total, g);
    }

    public List<Object[]> getComplaints(int lecturerId) throws SQLException {
        return Db.query(
                "SELECT c.complaint_id, st.username, st.full_name, u.unit_code, c.message, c.status, " +
                "IFNULL(c.response, ''), c.created_at " +
                "FROM complaints c " +
                "JOIN users st ON st.user_id = c.student_id " +
                "JOIN units u ON u.unit_id = c.unit_id " +
                "JOIN lecturer_units lu ON lu.unit_id = c.unit_id " +
                "WHERE lu.lecturer_id=? " +
                "ORDER BY (c.status = 'PENDING') DESC, c.created_at DESC", lecturerId).rows;
    }

    public void respond(int complaintId, String status, String response) throws SQLException {
        Db.update("UPDATE complaints SET status=?, response=? WHERE complaint_id=?", status, response, complaintId);
    }

    public long countUnits(int lecturerId) throws SQLException {
        return Db.count("SELECT COUNT(*) FROM lecturer_units WHERE lecturer_id=?", lecturerId);
    }

    public long countStudents(int lecturerId) throws SQLException {
        return Db.count(
                "SELECT COUNT(DISTINCT reg.student_id) FROM registrations reg " +
                "JOIN lecturer_units lu ON lu.unit_id = reg.unit_id WHERE lu.lecturer_id=?", lecturerId);
    }

    public long countPendingComplaints(int lecturerId) throws SQLException {
        return Db.count(
                "SELECT COUNT(*) FROM complaints c JOIN lecturer_units lu ON lu.unit_id = c.unit_id " +
                "WHERE lu.lecturer_id=? AND c.status='PENDING'", lecturerId);
    }
}
