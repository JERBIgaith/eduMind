package org.example.edumind_ai.data;

import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Handles all MySQL database operations for EduMind AI.
 * Credentials are loaded from config.properties.
 */
public class DatabaseManager {

    private static String URL;
    private static String USER;
    private static String PASSWORD;

    static {
        try (InputStream in = DatabaseManager.class.getResourceAsStream("/config.properties")) {
            Properties props = new Properties();
            props.load(in);
            URL      = props.getProperty("db.url");
            USER     = props.getProperty("db.user");
            PASSWORD = props.getProperty("db.password");
        } catch (Exception e) {
            System.err.println("Could not load config.properties: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // ─── Schema Init ──────────────────────────────────────────────────────────

    public static void initDatabase() {
        String[] ddl = {
            """
            CREATE TABLE IF NOT EXISTS users (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                name       VARCHAR(100) NOT NULL,
                avatar     VARCHAR(20)  DEFAULT 'Etudiant',
                theme      VARCHAR(10)  DEFAULT 'light',
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS courses (
                id           INT AUTO_INCREMENT PRIMARY KEY,
                user_id      INT DEFAULT 1,
                title        VARCHAR(255) NOT NULL,
                subject      VARCHAR(100),
                content_text TEXT,
                created_at   DATETIME DEFAULT CURRENT_TIMESTAMP
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS summaries (
                id           INT AUTO_INCREMENT PRIMARY KEY,
                course_id    INT,
                summary_json TEXT,
                FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS quiz_results (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                course_id  INT,
                score      INT,
                total      INT,
                difficulty VARCHAR(20),
                date       DATETIME DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS exam_results (
                id               INT AUTO_INCREMENT PRIMARY KEY,
                course_id        INT,
                score            INT,
                total            INT,
                duration_minutes INT,
                date             DATETIME DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS notes (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                course_id  INT,
                content    TEXT,
                updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS study_plan (
                id               INT AUTO_INCREMENT PRIMARY KEY,
                course_id        INT,
                planned_date     DATE,
                duration_minutes INT,
                completed        BOOLEAN DEFAULT 0,
                focus            VARCHAR(255),
                FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """
        };

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String sql : ddl) {
                stmt.execute(sql);
            }

            // Add user_id column to courses if it doesn't exist (migration)
            try {
                stmt.execute("ALTER TABLE courses ADD COLUMN user_id INT DEFAULT 1");
                System.out.println("Migration: added user_id to courses.");
            } catch (SQLException ignored) {
                // Column already exists — ignore
            }

            System.out.println("Database initialized successfully.");
        } catch (SQLException e) {
            System.err.println("Database init error: " + e.getMessage());
        }
    }

    // ─── Users ────────────────────────────────────────────────────────────────

    public static int createUser(String name, String avatar) {
        String sql = "INSERT INTO users (name, avatar) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, avatar != null ? avatar : "🎓");
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("createUser error: " + e.getMessage());
        }
        return -1;
    }

    public static List<org.example.edumind_ai.data.User> getAllUsers() {
        List<org.example.edumind_ai.data.User> list = new ArrayList<>();
        String sql = "SELECT id, name, avatar, theme FROM users ORDER BY created_at ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                org.example.edumind_ai.data.User u = new org.example.edumind_ai.data.User();
                u.setId(rs.getInt("id"));
                u.setName(rs.getString("name"));
                u.setAvatar(rs.getString("avatar"));
                u.setTheme(rs.getString("theme"));
                list.add(u);
            }
        } catch (SQLException e) {
            System.err.println("getAllUsers error: " + e.getMessage());
        }
        return list;
    }

    public static void updateUserTheme(int userId, String theme) {
        String sql = "UPDATE users SET theme = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, theme); ps.setInt(2, userId); ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("updateUserTheme error: " + e.getMessage());
        }
    }

    public static void deleteUser(int userId) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId); ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("deleteUser error: " + e.getMessage());
        }
    }

    // ─── Search ───────────────────────────────────────────────────────────────

    public static List<SearchResult> search(String query, int userId) {
        List<SearchResult> results = new ArrayList<>();
        String q = "%" + query.toLowerCase() + "%";

        // Search courses
        String sqlCourses = "SELECT id, title, subject, 'course' as type FROM courses WHERE user_id = ? AND (LOWER(title) LIKE ? OR LOWER(subject) LIKE ? OR LOWER(content_text) LIKE ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sqlCourses)) {
            ps.setInt(1, userId); ps.setString(2, q); ps.setString(3, q); ps.setString(4, q);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                results.add(new SearchResult(rs.getInt("id"), rs.getString("title"),
                    rs.getString("subject"), "course", "📚"));
            }
        } catch (SQLException e) { System.err.println("search courses error: " + e.getMessage()); }

        // Search notes
        String sqlNotes = "SELECT n.id, c.title, n.content, 'note' as type FROM notes n JOIN courses c ON n.course_id = c.id WHERE c.user_id = ? AND LOWER(n.content) LIKE ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sqlNotes)) {
            ps.setInt(1, userId); ps.setString(2, q);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String preview = rs.getString("content");
                if (preview != null && preview.length() > 60) preview = preview.substring(0, 60) + "...";
                results.add(new SearchResult(rs.getInt("id"), rs.getString("title"),
                    preview, "note", "🗒️"));
            }
        } catch (SQLException e) { System.err.println("search notes error: " + e.getMessage()); }

        return results;
    }

    public static List<Course> getCoursesByUser(int userId) {
        List<Course> list = new ArrayList<>();
        String sql = "SELECT id, title, subject, content_text, created_at FROM courses WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Course c = new Course();
                c.setId(rs.getInt("id"));
                c.setTitle(rs.getString("title"));
                c.setSubject(rs.getString("subject"));
                c.setContentText(rs.getString("content_text"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) c.setCreatedAt(ts.toLocalDateTime());
                list.add(c);
            }
        } catch (SQLException e) { System.err.println("getCoursesByUser error: " + e.getMessage()); }
        return list;
    }

    public static int saveCourseForUser(int userId, String title, String subject, String content) {
        String sql = "INSERT INTO courses (user_id, title, subject, content_text) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId); ps.setString(2, title);
            ps.setString(3, subject); ps.setString(4, content);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { System.err.println("saveCourseForUser error: " + e.getMessage()); }
        return -1;
    }

    // ─── Courses ──────────────────────────────────────────────────────────────

    public static int saveCourse(String title, String subject, String content) {
        String sql = "INSERT INTO courses (title, subject, content_text) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, subject);
            ps.setString(3, content);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("saveCourse error: " + e.getMessage());
        }
        return -1;
    }

    public static List<Course> getAllCourses() {
        List<Course> list = new ArrayList<>();
        String sql = "SELECT id, title, subject, content_text, created_at FROM courses ORDER BY created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Course c = new Course();
                c.setId(rs.getInt("id"));
                c.setTitle(rs.getString("title"));
                c.setSubject(rs.getString("subject"));
                c.setContentText(rs.getString("content_text"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) c.setCreatedAt(ts.toLocalDateTime());
                list.add(c);
            }
        } catch (SQLException e) {
            System.err.println("getAllCourses error: " + e.getMessage());
        }
        return list;
    }

    public static void deleteCourse(int courseId) {
        String sql = "DELETE FROM courses WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("deleteCourse error: " + e.getMessage());
        }
    }

    // ─── Summaries ────────────────────────────────────────────────────────────

    public static void saveSummary(int courseId, String summaryJson) {
        // Upsert: delete old then insert
        String del = "DELETE FROM summaries WHERE course_id = ?";
        String ins = "INSERT INTO summaries (course_id, summary_json) VALUES (?, ?)";
        try (Connection conn = getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(del)) {
                ps.setInt(1, courseId); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(ins)) {
                ps.setInt(1, courseId); ps.setString(2, summaryJson); ps.executeUpdate();
            }
        } catch (SQLException e) {
            System.err.println("saveSummary error: " + e.getMessage());
        }
    }

    public static String getSummary(int courseId) {
        String sql = "SELECT summary_json FROM summaries WHERE course_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("summary_json");
        } catch (SQLException e) {
            System.err.println("getSummary error: " + e.getMessage());
        }
        return null;
    }

    // ─── Quiz Results ─────────────────────────────────────────────────────────

    public static void saveQuizResult(int courseId, int score, int total, String difficulty) {
        String sql = "INSERT INTO quiz_results (course_id, score, total, difficulty) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId); ps.setInt(2, score);
            ps.setInt(3, total);    ps.setString(4, difficulty);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("saveQuizResult error: " + e.getMessage());
        }
    }

    public static List<QuizResult> getAllQuizResults() {
        List<QuizResult> list = new ArrayList<>();
        String sql = """
            SELECT qr.id, qr.course_id, c.title, c.subject, qr.score, qr.total, qr.difficulty, qr.date
            FROM quiz_results qr
            LEFT JOIN courses c ON qr.course_id = c.id
            WHERE c.user_id = ?
            ORDER BY qr.date DESC
            """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                QuizResult r = new QuizResult();
                r.setId(rs.getInt("id"));
                r.setCourseId(rs.getInt("course_id"));
                r.setCourseTitle(rs.getString("title"));
                r.setCourseSubject(rs.getString("subject"));
                r.setScore(rs.getInt("score"));
                r.setTotal(rs.getInt("total"));
                r.setDifficulty(rs.getString("difficulty"));
                Timestamp ts = rs.getTimestamp("date");
                if (ts != null) r.setDate(ts.toLocalDateTime());
                list.add(r);
            }
        } catch (SQLException e) { System.err.println("getAllQuizResults error: " + e.getMessage()); }
        return list;
    }

    // ─── Exam Results ─────────────────────────────────────────────────────────

    public static void saveExamResult(int courseId, int score, int total, int durationMinutes) {
        String sql = "INSERT INTO exam_results (course_id, score, total, duration_minutes) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId); ps.setInt(2, score);
            ps.setInt(3, total);    ps.setInt(4, durationMinutes);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("saveExamResult error: " + e.getMessage());
        }
    }

    public static List<ExamResult> getAllExamResults() {
        List<ExamResult> list = new ArrayList<>();
        String sql = """
            SELECT er.id, er.course_id, c.title, c.subject, er.score, er.total, er.duration_minutes, er.date
            FROM exam_results er
            LEFT JOIN courses c ON er.course_id = c.id
            ORDER BY er.date DESC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ExamResult r = new ExamResult();
                r.setId(rs.getInt("id"));
                r.setCourseId(rs.getInt("course_id"));
                r.setCourseTitle(rs.getString("title"));
                r.setCourseSubject(rs.getString("subject"));
                r.setScore(rs.getInt("score"));
                r.setTotal(rs.getInt("total"));
                r.setDurationMinutes(rs.getInt("duration_minutes"));
                Timestamp ts = rs.getTimestamp("date");
                if (ts != null) r.setDate(ts.toLocalDateTime());
                list.add(r);
            }
        } catch (SQLException e) {
            System.err.println("getAllExamResults error: " + e.getMessage());
        }
        return list;
    }

    // ─── Notes ────────────────────────────────────────────────────────────────

    public static void saveNote(int courseId, String content) {
        String check = "SELECT id FROM notes WHERE course_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(check)) {
            ps.setInt(1, courseId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String upd = "UPDATE notes SET content = ? WHERE course_id = ?";
                try (PreparedStatement ps2 = conn.prepareStatement(upd)) {
                    ps2.setString(1, content); ps2.setInt(2, courseId); ps2.executeUpdate();
                }
            } else {
                String ins = "INSERT INTO notes (course_id, content) VALUES (?, ?)";
                try (PreparedStatement ps2 = conn.prepareStatement(ins)) {
                    ps2.setInt(1, courseId); ps2.setString(2, content); ps2.executeUpdate();
                }
            }
        } catch (SQLException e) {
            System.err.println("saveNote error: " + e.getMessage());
        }
    }

    public static String getNote(int courseId) {
        String sql = "SELECT content FROM notes WHERE course_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("content");
        } catch (SQLException e) {
            System.err.println("getNote error: " + e.getMessage());
        }
        return "";
    }

    // ─── Study Plan ───────────────────────────────────────────────────────────

    public static void saveStudyPlanEntry(int courseId, LocalDate date, int durationMinutes, String focus) {
        String sql = "INSERT INTO study_plan (course_id, planned_date, duration_minutes, focus) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, durationMinutes);
            ps.setString(4, focus);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("saveStudyPlanEntry error: " + e.getMessage());
        }
    }

    public static void markStudyPlanCompleted(int planId, boolean completed) {
        String sql = "UPDATE study_plan SET completed = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, completed); ps.setInt(2, planId); ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("markStudyPlanCompleted error: " + e.getMessage());
        }
    }

    public static List<StudyPlan> getAllStudyPlans() {
        List<StudyPlan> list = new ArrayList<>();
        String sql = """
            SELECT sp.id, sp.course_id, c.title, sp.planned_date, sp.duration_minutes, sp.completed, sp.focus
            FROM study_plan sp
            LEFT JOIN courses c ON sp.course_id = c.id
            WHERE c.user_id = ?
            ORDER BY sp.planned_date ASC
            """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                StudyPlan sp = new StudyPlan();
                sp.setId(rs.getInt("id"));
                sp.setCourseId(rs.getInt("course_id"));
                sp.setCourseTitle(rs.getString("title"));
                Date d = rs.getDate("planned_date");
                if (d != null) sp.setPlannedDate(d.toLocalDate());
                sp.setDurationMinutes(rs.getInt("duration_minutes"));
                sp.setCompleted(rs.getBoolean("completed"));
                sp.setFocus(rs.getString("focus"));
                list.add(sp);
            }
        } catch (SQLException e) { System.err.println("getAllStudyPlans error: " + e.getMessage()); }
        return list;
    }

    public static void deleteStudyPlan(int planId) {
        String sql = "DELETE FROM study_plan WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, planId); ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("deleteStudyPlan error: " + e.getMessage());
        }
    }

    // ─── Dashboard Stats ──────────────────────────────────────────────────────

    public static int countCourses() {
        return countQueryForUser("SELECT COUNT(*) FROM courses WHERE user_id = ?",
            org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
    }

    public static int countExams() {
        return countQueryForUser("""
            SELECT COUNT(*) FROM exam_results er
            JOIN courses c ON er.course_id = c.id
            WHERE c.user_id = ?
            """, org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
    }

    public static double avgScore() {
        String sql = """
            SELECT AVG(qr.score * 100.0 / qr.total)
            FROM quiz_results qr
            JOIN courses c ON qr.course_id = c.id
            WHERE c.user_id = ? AND qr.total > 0
            """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { System.err.println("avgScore error: " + e.getMessage()); }
        return 0;
    }

    public static int totalStudyMinutes() {
        String sql = """
            SELECT COALESCE(SUM(sp.duration_minutes), 0)
            FROM study_plan sp
            JOIN courses c ON sp.course_id = c.id
            WHERE c.user_id = ? AND sp.completed = 1
            """;
        return countQueryForUser(sql,
            org.example.edumind_ai.AppState.getInstance().getCurrentUserId());
    }

    private static int countQuery(String sql) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { System.err.println("countQuery error: " + e.getMessage()); }
        return 0;
    }

    private static int countQueryForUser(String sql, int userId) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { System.err.println("countQueryForUser error: " + e.getMessage()); }
        return 0;
    }
}
