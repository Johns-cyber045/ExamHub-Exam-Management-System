package dao;

import db.Db;

import java.sql.SQLException;
import java.util.List;

public class StudentDAO {

    public List<Object[]> getResults(int studentId) throws SQLException {
        return Db.query(
                "SELECT u.unit_code, u.unit_name, r.cat_mark, r.exam_mark, r.total_mark, r.grade " +
                "FROM results r JOIN units u ON u.unit_id = r.unit_id " +
                "WHERE r.student_id=? ORDER BY u.unit_code", studentId).rows;
    }

    public List<Object[]> getTimetable(int studentId, boolean upcomingOnly) throws SQLException {
        String sql =
                "SELECT u.unit_code, u.unit_name, e.exam_date, e.start_time, e.end_time, rm.room_name, " +
                "IFNULL(CAST(s.seat_number AS CHAR), 'Pending') AS seat " +
                "FROM registrations reg " +
                "JOIN units u ON u.unit_id = reg.unit_id " +
                "JOIN exams e ON e.unit_id = u.unit_id " +
                "JOIN rooms rm ON rm.room_id = e.room_id " +
                "LEFT JOIN seat_allocations s ON s.exam_id = e.exam_id AND s.student_id = reg.student_id " +
                "WHERE reg.student_id=? " +
                (upcomingOnly ? "AND e.exam_date >= CURDATE() " : "") +
                "ORDER BY e.exam_date, e.start_time " +
                (upcomingOnly ? "LIMIT 5" : "");
        return Db.query(sql, studentId).rows;
    }

    public List<Object[]> getRegisteredUnits(int studentId) throws SQLException {
        return Db.query(
                "SELECT u.unit_id, CONCAT(u.unit_code, ' - ', u.unit_name) " +
                "FROM registrations r JOIN units u ON u.unit_id = r.unit_id " +
                "WHERE r.student_id=? ORDER BY u.unit_code", studentId).rows;
    }

    public void submitComplaint(int studentId, int unitId, String message) throws SQLException {
        Db.update("INSERT INTO complaints (student_id, unit_id, message) VALUES (?,?,?)",
                studentId, unitId, message);
    }

    public List<Object[]> getComplaints(int studentId) throws SQLException {
        return Db.query(
                "SELECT u.unit_code, c.message, c.status, IFNULL(c.response, 'Awaiting response'), c.created_at " +
                "FROM complaints c JOIN units u ON u.unit_id = c.unit_id " +
                "WHERE c.student_id=? ORDER BY c.created_at DESC", studentId).rows;
    }

    public long countRegistered(int studentId) throws SQLException {
        return Db.count("SELECT COUNT(*) FROM registrations WHERE student_id=?", studentId);
    }

    public long countUpcomingExams(int studentId) throws SQLException {
        return Db.count(
                "SELECT COUNT(*) FROM registrations reg JOIN exams e ON e.unit_id = reg.unit_id " +
                "WHERE reg.student_id=? AND e.exam_date >= CURDATE()", studentId);
    }

    public long countPendingComplaints(int studentId) throws SQLException {
        return Db.count("SELECT COUNT(*) FROM complaints WHERE student_id=? AND status='PENDING'", studentId);
    }

    public Object averageMark(int studentId) throws SQLException {
        return Db.scalar("SELECT ROUND(AVG(total_mark), 1) FROM results WHERE student_id=?", studentId);
    }
}
