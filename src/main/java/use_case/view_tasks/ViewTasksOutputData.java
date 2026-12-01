package use_case.view_tasks;

import use_case.tasks.TaskSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the tasks tab shows when it opens: every task, sorted by due date, and
 * the courses a new task can be linked to.
 */
public class ViewTasksOutputData {

    private final List<TaskSummary> tasks;
    private final List<CourseChoice> courses;
    private final boolean coursesLoaded;

    /**
     * Creates the output for opening the tasks tab when the courses loaded.
     *
     * @param tasks   every task, sorted by due date
     * @param courses the courses a task can be linked to
     */
    public ViewTasksOutputData(List<TaskSummary> tasks, List<CourseChoice> courses) {
        this(tasks, courses, true);
    }

    /**
     * Creates the output for opening the tasks tab.
     *
     * @param tasks         every task, sorted by due date
     * @param courses       the courses a task can be linked to, sorted by code
     * @param coursesLoaded false if the courses couldn't be loaded, so the list is empty
     */
    public ViewTasksOutputData(List<TaskSummary> tasks, List<CourseChoice> courses,
                               boolean coursesLoaded) {
        this.tasks = Collections.unmodifiableList(new ArrayList<>(tasks));
        this.courses = Collections.unmodifiableList(new ArrayList<>(courses));
        this.coursesLoaded = coursesLoaded;
    }

    public List<TaskSummary> getTasks() {
        return tasks;
    }

    public List<CourseChoice> getCourses() {
        return courses;
    }

    /**
     * Returns whether the courses loaded.
     *
     * @return false if Quercus couldn't be reached, so no courses could be offered
     */
    public boolean areCoursesLoaded() {
        return coursesLoaded;
    }
}
