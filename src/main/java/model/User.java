package model;

public class User {
    private final int id;
    private final String username;
    private final String fullName;
    private final String role;      // STUDENT, LECTURER, HOD, ADMIN
    private final Integer deptId;   // may be null

    public User(int id, String username, String fullName, String role, Integer deptId) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.deptId = deptId;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public Integer getDeptId() { return deptId; }
}
