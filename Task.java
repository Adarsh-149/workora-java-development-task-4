// Task.java: one task on the list. (Done: you do not need to change it.)

import java.time.LocalDate;

public class Task {
    private final int id;
    private final String title;
    private final LocalDate due;
    private final Priority priority;
    private boolean done;

    public Task(int id, String title, LocalDate due, Priority priority, boolean done) {
        this.id = id;
        this.title = title;
        this.due = due;
        this.priority = priority;
        this.done = done;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getDue() {
        return due;
    }

    public Priority getPriority() {
        return priority;
    }

    public boolean isDone() {
        return done;
    }

    public void markDone() {
        done = true;
    }

    // One line of the list, in columns, such as
    // "  3  to do   2026-12-12  MEDIUM    Read chapter 4 of the DBMS notes".
    @Override
    public String toString() {
        return String.format("%3d  %-6s  %-10s  %-8s  %s", id, done ? "done" : "to do", due, priority, title);
    }
}
