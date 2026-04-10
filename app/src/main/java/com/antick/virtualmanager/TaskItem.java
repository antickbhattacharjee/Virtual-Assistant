package com.antick.virtualmanager;

public class TaskItem {
    private String title;
    private int progress; // 0-100
    private String dueDate;

    public TaskItem(String title, int progress, String dueDate) {
        this.title = title;
        this.progress = progress;
        this.dueDate = dueDate;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    @Override
    public String toString() {
        return title + " (" + progress + "%) - Due: " + dueDate;
    }
}