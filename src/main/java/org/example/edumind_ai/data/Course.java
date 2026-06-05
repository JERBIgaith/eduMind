package org.example.edumind_ai.data;

import java.time.LocalDateTime;

public class Course {
    private int id;
    private String title;
    private String subject;
    private String contentText;
    private LocalDateTime createdAt;

    public Course() {}

    public Course(int id, String title, String subject, String contentText, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.subject = subject;
        this.contentText = contentText;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getContentText() { return contentText; }
    public void setContentText(String contentText) { this.contentText = contentText; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() { return title + " (" + subject + ")"; }
}
