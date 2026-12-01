package interface_adapter.tasks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the tasks tab shows: the task rows, the course menu, an error message,
 * and the question to ask when a due date has passed.
 */
public class TasksState {

    private List<TaskRow> rows = Collections.emptyList();
    private List<CourseOption> courseOptions = Collections.singletonList(CourseOption.NONE);
    private String errorMessage = "";
    private String pastDueQuestion = "";
    private String highlightedTaskId = "";
    private String notice = "";

    public List<TaskRow> getRows() {
        return rows;
    }

    public void setRows(List<TaskRow> rows) {
        this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
    }

    /**
     * Returns the entries of the course menu. The first one is always
     * {@link CourseOption#NONE}.
     *
     * @return the course menu entries
     */
    public List<CourseOption> getCourseOptions() {
        return courseOptions;
    }

    public void setCourseOptions(List<CourseOption> courseOptions) {
        this.courseOptions = Collections.unmodifiableList(new ArrayList<>(courseOptions));
    }

    /**
     * Returns the error to show under the form.
     *
     * @return the error message, or an empty string if there is none
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Returns the question to ask before adding a task whose due date has
     * passed (extension 1a).
     *
     * @return the question, or an empty string if there is none
     */
    public String getPastDueQuestion() {
        return pastDueQuestion;
    }

    public void setPastDueQuestion(String pastDueQuestion) {
        this.pastDueQuestion = pastDueQuestion;
    }

    /**
     * Returns the task to draw the student's eye to: the one just added.
     *
     * @return the task's id, or an empty string if there is none
     */
    public String getHighlightedTaskId() {
        return highlightedTaskId;
    }

    public void setHighlightedTaskId(String highlightedTaskId) {
        this.highlightedTaskId = highlightedTaskId;
    }

    /**
     * Returns a short confirmation to show after a task was added, such as where
     * it is on the calendar.
     *
     * @return the notice, or an empty string if there is none
     */
    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    /** Clears the highlighted task and the notice, once they have been shown. */
    public void clearAttention() {
        highlightedTaskId = "";
        notice = "";
    }
}
