# ExamHub: University Examination Management System

A Java desktop application connected to a MySQL database that helps a university manage students' examination results and timetables.

The system has four types of users, each with their own dashboard:

| Role | What they can do |
|---|---|
| **Student** | View results and exam timetables, see their exam seat number, submit complaints about marks |
| **Lecturer** | Enter and update marks for the units they teach (grades are calculated automatically), reply to complaints |
| **Head of Department** | View the department's exam timetable, room allocations and units |
| **Administrator** | Manage users, departments, units, lecturer assignments, rooms, student registrations and exams; trigger seat allocation |

## Key features

- **Automatic seat allocation:** every student registered for a paper is assigned a seat number when an exam is scheduled (or when the administrator clicks *Allocate*).
- **Clash and capacity checks:** a room cannot be double-booked, and it must be large enough for the students registered for the unit.
- **Marks and grading:** CAT (out of 30) and exam (out of 70) marks give a total out of 100 and a grade (A 70+, B 60+, C 50+, D 40+, F below 40).
- **Complaint tracking:** students submit complaints, lecturers respond, and the status is shown to the student.
- **Security:** passwords are stored as SHA-256 hashes, all queries use prepared statements, and every role sees only its own screens.

## Built with

- Java (JDK) and Swing for the user interface
- MySQL Server for the database
- MySQL Connector/J (JDBC driver)
- IntelliJ IDEA (Maven project) and MySQL Workbench

## Project structure

```
src/main/java/
├── Main.java            Starts the program and opens the login screen
├── db/                  DBConnection, Db            (connection and SQL helper)
├── model/               User                        (the signed-in user)
├── util/                Theme, Item, PasswordUtil   (styling, helpers, hashing)
├── dao/                 UserDAO, StudentDAO,
│                        LecturerDAO, SeatDAO        (all SQL queries)
└── ui/                  LoginFrame, DashboardFrame, StudentDashboard,
                         LecturerDashboard, HodDashboard,
                         AdminDashboard, CrudPanel   (all screens)
```

## How to run it

### 1. Install the requirements

JDK, IntelliJ IDEA, MySQL Server, MySQL Workbench and the MySQL Connector/J jar.

### 2. Create the database

1. Open MySQL Workbench and connect to your local server.
2. Choose **File > Open SQL Script**, select `setup_database.sql`, and run the whole file (the plain lightning bolt).
3. Refresh the Schemas list. You should see `exam_system` with 10 tables.

> The script starts with `DROP DATABASE IF EXISTS exam_system`, so it replaces any existing database with that name.

### 3. Open the project

1. In IntelliJ choose **File > Open** and select the folder that contains `pom.xml`.
2. Open **File > Project Structure > Project** and choose your JDK. If your JDK is not version 27, change the two `27` values in `pom.xml` to your version number and reload Maven.
3. Open **Project Structure > Libraries**, click **+ > Java**, and select the `mysql-connector-j` jar.

### 4. Set your MySQL password

Open `src/main/java/db/DBConnection.java` and replace `your_password` with your own MySQL root password.

### 5. Test and run

1. Right-click `DBConnection` and run it. It should print `Connected to MySQL successfully!`.
2. Right-click `Main` and run it. The login screen opens.

## Demo accounts

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `admin123` |
| Lecturer | `LEC001` | `lecturer123` |
| Head of Department | `HOD001` | `hod12345` |
| Student | `CS/001/2024` | `student123` |

These accounts are sample data for demonstration only.

## Troubleshooting

| Problem | Fix |
|---|---|
| `No suitable driver found` | The Connector/J jar is not added under Libraries |
| `Access denied for user 'root'` | The password in `DBConnection.java` is wrong |
| `Communications link failure` or "Cannot reach the database" | MySQL is not running. Start the MySQL80 service in Windows Services |
| `Unknown database 'exam_system'` | `setup_database.sql` has not been run |

## Author

[Your name] · [Registration number] · [University / Course]
