package dao;

import db.Db;
import model.User;
import util.PasswordUtil;

import java.sql.SQLException;

public class UserDAO {

    /** Returns the logged-in user, or null if the username/password is wrong. */
    public User login(String username, String password) throws SQLException {
        Db.Table t = Db.query(
                "SELECT user_id, username, full_name, role, dept_id FROM users " +
                "WHERE username=? AND password_hash=?",
                username, PasswordUtil.hash(password));
        if (t.rows.isEmpty()) return null;
        Object[] r = t.rows.get(0);
        return new User(((Number) r[0]).intValue(), (String) r[1], (String) r[2], (String) r[3],
                r[4] == null ? null : ((Number) r[4]).intValue());
    }
}
