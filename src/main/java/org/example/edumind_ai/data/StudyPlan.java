package org.example.edumind_ai.data;

import java.time.LocalDate;

public class StudyPlan {
    private int id;
    private int courseId;
    private String courseTitle;
    private LocalDate plannedDate;
    private int durationMinutes;
    private boolean completed;
    private String focus;

    public StudyPlan() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCourseId() { return courseId; }
    public void setCourseId(int courseId) { this.courseId = courseId; }

    public String getCourseTitle() { return courseTitle; }
    public void setCourseTitle(String t) { this.courseTitle = t; }

    public LocalDate getPlannedDate() { return plannedDate; }
    public void setPlannedDate(LocalDate plannedDate) { this.plannedDate = plannedDate; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int d) { this.durationMinutes = d; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public String getFocus() { return focus; }
    public void setFocus(String focus) { this.focus = focus; }
}
