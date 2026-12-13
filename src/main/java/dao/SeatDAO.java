package dao;

import db.DBConnection;
import db.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Automatic examination seat assignment. */
public class SeatDAO {

    /** Assigns seats 1..N to every student registered for the exam's unit. */
    public void allocate(int examId) throws SQLException {
        List<Object[]> info = Db.query(
                "SELECT e.unit_id, r.capacity FROM exams e JOIN rooms r ON r.room_id = e.room_id " +
                "WHERE e.exam_id=?", examId).rows;
        if (info.isEmpty()) throw new SQLException("Exam not found");

        int unitId = ((Number) info.get(0)[0]).intValue();
        int capacity = ((Number) info.get(0)[1]).intValue();

        List<Object[]> students = Db.query(
                "SELECT student_id FROM registrations WHERE unit_id=? ORDER BY student_id", unitId).rows;
        if (students.size() > capacity) {
            throw new SQLException("room capacity (" + capacity + ") is smaller than the number of registered students ("
                    + students.size() + ")");
        }

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement del = c.prepareStatement("DELETE FROM seat_allocations WHERE exam_id=?");
                 PreparedStatement ins = c.prepareStatement(
                         "INSERT INTO seat_allocations (exam_id, student_id, seat_number) VALUES (?,?,?)")) {
                del.setInt(1, examId);
                del.executeUpdate();
                int seat = 1;
                for (Object[] s : students) {
                    ins.setInt(1, examId);
                    ins.setInt(2, ((Number) s[0]).intValue());
                    ins.setInt(3, seat++);
                    ins.addBatch();
                }
                ins.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Re-allocates every exam that has not happened yet. Returns a list of problems (empty = all fine). */
    public List<String> allocateUpcoming() throws SQLException {
        List<String> warnings = new ArrayList<>();
        List<Object[]> exams = Db.query(
                "SELECT e.exam_id, u.unit_code FROM exams e JOIN units u ON u.unit_id = e.unit_id " +
                "WHERE e.exam_date >= CURDATE()").rows;
        for (Object[] row : exams) {
            try {
                allocate(((Number) row[0]).intValue());
            } catch (SQLException ex) {
                warnings.add(row[1] + ": " + ex.getMessage());
            }
        }
        return warnings;
    }
}
