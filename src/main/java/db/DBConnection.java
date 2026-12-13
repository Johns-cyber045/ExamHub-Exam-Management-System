package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Single place that knows how to reach MySQL.
 * CHANGE THE PASSWORD below to the one you set when installing MySQL Server.
 */
public class DBConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/exam_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = "your_password";   // <-- CHANGE THIS

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    /** Right-click this file in IntelliJ and choose Run 'DBConnection.main()' to test your setup. */
    public static void main(String[] args) {
        try (Connection c = getConnection()) {
            System.out.println("Connected to MySQL successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
