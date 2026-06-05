package org.example.edumind_ai.data;

import java.time.LocalDateTime;

public class ExamResult {
    private int id;
    private int courseId;
    private String courseTitle;
    private String courseSubject;
    private int score;
    private int total;
    private int durationMinutes;
    private LocalDateTime date;

    public ExamResult() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCourseId() { return courseId; }
    public void setCourseId(int courseId) { this.courseId = courseId; }

    public String getCourseTitle() { return courseTitle; }
    public void setCourseTitle(String t) { this.courseTitle = t; }

    public String getCourseSubject() { return courseSubject; }
    public void setCourseSubject(String s) { this.courseSubject = s; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int d) { this.durationMinutes = d; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public double getPercentage() {
        return total > 0 ? (score * 100.0 / total) : 0;
    }
}
