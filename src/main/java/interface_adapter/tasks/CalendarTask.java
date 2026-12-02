package interface_adapter.tasks;

/**
 * One of the student's own tasks as the calendar shows it on its due date,
 * already formatted for display.
 */
public class CalendarTask {

    private final String id;
    private final String title;
    private final String course;
    private final boolean done;
    private final boolean overdue;

    /**
     * Creates a calendar entry for a task.
     *
     * @param id      the task's id
     * @param title   the task's title
     * @param course  the course code, or an empty string for no course
     * @param done    whether the task is ticked off
     * @param overdue whether the task is overdue
     */
    public CalendarTask(String id, String title, String course, boolean done, boolean overdue) {
        this.id = id;
        this.title = title;
        this.course = course;
        this.done = done;
        this.overdue = overdue;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCourse() {
        return course;
    }

    public boolean isDone() {
        return done;
    }

    public boolean isOverdue() {
        return overdue;
    }
}
