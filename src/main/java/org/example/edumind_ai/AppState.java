package org.example.edumind_ai;

import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.User;

/**
 * Global application state — singleton holding shared data across panels.
 */
public class AppState {

    private static AppState instance;

    private User   currentUser   = null;
    private Course selectedCourse = null;
    private boolean darkMode     = false;

    private AppState() {}

    public static AppState getInstance() {
        if (instance == null) instance = new AppState();
        return instance;
    }

    // ── User ──────────────────────────────────────────────────────────────────
    public User getCurrentUser() { return currentUser; }
    public void setCurrentUser(User user) {
        this.currentUser = user;
        this.darkMode = user != null && "dark".equals(user.getTheme());
    }

    public int getCurrentUserId() {
        return currentUser != null ? currentUser.getId() : 1;
    }

    public String getStudentName() {
        return currentUser != null ? currentUser.getName() : "Étudiant";
    }

    public String getStudentAvatar() {
        return currentUser != null ? currentUser.getAvatar() : "🎓";
    }

    // ── Theme ─────────────────────────────────────────────────────────────────
    public boolean isDarkMode() { return darkMode; }
    public void setDarkMode(boolean dark) { this.darkMode = dark; }

    // ── Course ────────────────────────────────────────────────────────────────
    public Course getSelectedCourse() { return selectedCourse; }
    public void setSelectedCourse(Course course) { this.selectedCourse = course; }
}
