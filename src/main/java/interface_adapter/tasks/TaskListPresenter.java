package interface_adapter.tasks;

import use_case.tasks.TaskSummary;

import java.util.List;

/**
 * What the four task presenters share. Each of them shows the updated task list
 * in two places: the table on the Tasks page and the student's calendar.
 */
abstract class TaskListPresenter {

    private final TasksViewModel tasksViewModel;
    private final TaskCalendarViewModel taskCalendarViewModel;
    private final TaskRowFormatter formatter = new TaskRowFormatter();

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     */
    TaskListPresenter(TasksViewModel tasksViewModel, TaskCalendarViewModel taskCalendarViewModel) {
        this.tasksViewModel = tasksViewModel;
        this.taskCalendarViewModel = taskCalendarViewModel;
    }

    TasksViewModel getTasksViewModel() {
        return tasksViewModel;
    }

    TaskRowFormatter getFormatter() {
        return formatter;
    }

    /**
     * Puts the tasks in the given state's table rows, and on the calendar. The
     * calendar is told straight away; the caller fires the tasks view model once it
     * has finished changing the state.
     *
     * @param state the Tasks page's state, whose course menu labels the courses
     * @param tasks every task, sorted by due date
     */
    void showTaskList(TasksState state, List<TaskSummary> tasks) {
        state.setRows(formatter.toRows(tasks, state.getCourseOptions()));

        final TaskCalendarState calendar = taskCalendarViewModel.getState();
        calendar.setTasks(formatter.toCalendarTasks(tasks, state.getCourseOptions()));
        taskCalendarViewModel.setState(calendar);
        taskCalendarViewModel.firePropertyChanged();
    }
}
