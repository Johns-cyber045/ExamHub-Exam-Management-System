package db;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Small helper so the rest of the code can run SQL in one line. */
public class Db {

    /** Result of a SELECT: column labels plus all rows. */
    public static class Table {
        public final String[] columns;
        public final List<Object[]> rows;

        Table(String[] columns, List<Object[]> rows) {
            this.columns = columns;
            this.rows = rows;
        }
    }

    public static Table query(String sql, Object... params) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                String[] cols = new String[n];
                for (int i = 0; i < n; i++) cols[i] = md.getColumnLabel(i + 1);
                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                    rows.add(row);
                }
                return new Table(cols, rows);
            }
        }
    }

    public static int update(String sql, Object... params) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** First column of the first row, or null. */
    public static Object scalar(String sql, Object... params) throws SQLException {
        Table t = query(sql, params);
        return t.rows.isEmpty() ? null : t.rows.get(0)[0];
    }

    public static long count(String sql, Object... params) throws SQLException {
        Object o = scalar(sql, params);
        return o == null ? 0 : ((Number) o).longValue();
    }

    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
    }
}
