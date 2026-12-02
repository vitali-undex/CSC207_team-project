package interface_adapter.tasks;

import interface_adapter.ViewModel;

/**
 * The student's own tasks on the calendar. The four task presenters update it
 * whenever the task list changes, and the calendar listens to it, so a task
 * added on the Tasks page shows on the calendar straight away.
 */
public class TaskCalendarViewModel extends ViewModel<TaskCalendarState> {

    public static final String VIEW_NAME = "Calendar tasks";

    /** Creates the view model with no tasks on the calendar. */
    public TaskCalendarViewModel() {
        super(VIEW_NAME);
        setState(new TaskCalendarState());
    }
}
