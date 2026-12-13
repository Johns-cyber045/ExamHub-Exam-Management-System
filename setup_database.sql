-- ExamHub: full database setup (tables + sample data). Run the WHOLE file once in MySQL Workbench.
DROP DATABASE IF EXISTS exam_system;
CREATE DATABASE exam_system;
USE exam_system;

CREATE TABLE departments (
  dept_id INT AUTO_INCREMENT PRIMARY KEY,
  dept_name VARCHAR(100) NOT NULL
);

CREATE TABLE users (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  role ENUM('STUDENT','LECTURER','HOD','ADMIN') NOT NULL,
  dept_id INT,
  FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);

CREATE TABLE units (
  unit_id INT AUTO_INCREMENT PRIMARY KEY,
  unit_code VARCHAR(20) UNIQUE NOT NULL,
  unit_name VARCHAR(100) NOT NULL,
  dept_id INT NOT NULL,
  FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);

CREATE TABLE lecturer_units (
  lecturer_id INT, unit_id INT,
  PRIMARY KEY (lecturer_id, unit_id),
  FOREIGN KEY (lecturer_id) REFERENCES users(user_id),
  FOREIGN KEY (unit_id) REFERENCES units(unit_id)
);

CREATE TABLE registrations (
  student_id INT, unit_id INT,
  PRIMARY KEY (student_id, unit_id),
  FOREIGN KEY (student_id) REFERENCES users(user_id),
  FOREIGN KEY (unit_id) REFERENCES units(unit_id)
);

CREATE TABLE results (
  result_id INT AUTO_INCREMENT PRIMARY KEY,
  student_id INT NOT NULL, unit_id INT NOT NULL,
  cat_mark DECIMAL(5,2), exam_mark DECIMAL(5,2),
  total_mark DECIMAL(5,2), grade CHAR(2),
  UNIQUE (student_id, unit_id),
  FOREIGN KEY (student_id) REFERENCES users(user_id),
  FOREIGN KEY (unit_id) REFERENCES units(unit_id)
);

CREATE TABLE rooms (
  room_id INT AUTO_INCREMENT PRIMARY KEY,
  room_name VARCHAR(50) NOT NULL,
  capacity INT NOT NULL
);

CREATE TABLE exams (
  exam_id INT AUTO_INCREMENT PRIMARY KEY,
  unit_id INT NOT NULL, room_id INT NOT NULL,
  exam_date DATE NOT NULL, start_time TIME NOT NULL, end_time TIME NOT NULL,
  FOREIGN KEY (unit_id) REFERENCES units(unit_id),
  FOREIGN KEY (room_id) REFERENCES rooms(room_id)
);

CREATE TABLE seat_allocations (
  exam_id INT, student_id INT, seat_number INT,
  PRIMARY KEY (exam_id, student_id),
  UNIQUE (exam_id, seat_number),
  FOREIGN KEY (exam_id) REFERENCES exams(exam_id),
  FOREIGN KEY (student_id) REFERENCES users(user_id)
);

CREATE TABLE complaints (
  complaint_id INT AUTO_INCREMENT PRIMARY KEY,
  student_id INT NOT NULL, unit_id INT NOT NULL,
  message TEXT NOT NULL,
  status ENUM('PENDING','RESOLVED','REJECTED') DEFAULT 'PENDING',
  response TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (student_id) REFERENCES users(user_id),
  FOREIGN KEY (unit_id) REFERENCES units(unit_id)
);


INSERT INTO departments (dept_name) VALUES ('Computer Science'), ('Business Administration');

INSERT INTO users (username, password_hash, full_name, role, dept_id) VALUES
('admin',       SHA2('admin123',256),    'System Administrator', 'ADMIN',    NULL),
('LEC001',      SHA2('lecturer123',256), 'Dr. Grace Otieno',     'LECTURER', 1),
('HOD001',      SHA2('hod12345',256),    'Prof. James Mwangi',   'HOD',      1),
('CS/001/2024', SHA2('student123',256),  'Brian Kiprono',        'STUDENT',  1),
('CS/002/2024', SHA2('student123',256),  'Faith Nyaboke',        'STUDENT',  1),
('CS/003/2024', SHA2('student123',256),  'Kevin Ondieki',        'STUDENT',  1);

INSERT INTO units (unit_code, unit_name, dept_id) VALUES
('CS101', 'Introduction to Programming', 1),
('CS102', 'Database Systems', 1),
('CS103', 'Computer Networks', 1);

INSERT INTO lecturer_units (lecturer_id, unit_id)
SELECT u.user_id, n.unit_id FROM users u JOIN units n WHERE u.username = 'LEC001';

INSERT INTO registrations (student_id, unit_id)
SELECT u.user_id, n.unit_id FROM users u JOIN units n WHERE u.role = 'STUDENT';

INSERT INTO results (student_id, unit_id, cat_mark, exam_mark, total_mark, grade)
SELECT u.user_id, n.unit_id, m.cat, m.exam, m.cat + m.exam, m.grade
FROM (SELECT 'CS/001/2024' reg, 'CS101' code, 24 cat, 52 exam, 'A' grade
      UNION ALL SELECT 'CS/001/2024', 'CS102', 20, 41, 'B'
      UNION ALL SELECT 'CS/001/2024', 'CS103', 15, 35, 'C'
      UNION ALL SELECT 'CS/002/2024', 'CS101', 18, 30, 'D'
      UNION ALL SELECT 'CS/002/2024', 'CS102', 10, 22, 'F'
      UNION ALL SELECT 'CS/003/2024', 'CS101', 27, 58, 'A') m
JOIN users u ON u.username = m.reg
JOIN units n ON n.unit_code = m.code;

INSERT INTO rooms (room_name, capacity) VALUES ('Hall A', 100), ('Lab 1', 40), ('Room 204', 30);

INSERT INTO exams (unit_id, room_id, exam_date, start_time, end_time)
SELECT n.unit_id, r.room_id, e.d, e.s, e.t
FROM (SELECT 'CS101' code, 'Hall A' room, '2026-12-14' d, '09:00:00' s, '12:00:00' t
      UNION ALL SELECT 'CS102', 'Lab 1',    '2026-12-15', '14:00:00', '17:00:00'
      UNION ALL SELECT 'CS103', 'Room 204', '2026-12-16', '09:00:00', '11:00:00') e
JOIN units n ON n.unit_code = e.code
JOIN rooms r ON r.room_name = e.room;

INSERT INTO complaints (student_id, unit_id, message)
SELECT u.user_id, n.unit_id, 'I believe my exam mark was added up incorrectly. Please recheck my script.'
FROM users u JOIN units n ON n.unit_code = 'CS102' WHERE u.username = 'CS/001/2024';
