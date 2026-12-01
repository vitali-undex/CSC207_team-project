package interface_adapter.tasks;

import use_case.view_tasks.ViewTasksOutputBoundary;
import use_case.view_tasks.ViewTasksOutputData;

import java.util.List;

/**
 * The presenter for the view tasks use case. Fills the course menu, and shows
 * the tasks in the table and on the calendar.
 */
public class ViewTasksPresenter extends TaskListPresenter implements ViewTasksOutputBoundary {

    /**
     * Creates a presenter that updates only the Tasks page.
     *
     * @param tasksViewModel the view model this presenter updates
     */
    public ViewTasksPresenter(TasksViewModel tasksViewModel) {
        this(tasksViewModel, new TaskCalendarViewModel());
    }

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     */
    public ViewTasksPresenter(TasksViewModel tasksViewModel,
                              TaskCalendarViewModel taskCalendarViewModel) {
        super(tasksViewModel, taskCalendarViewModel);
    }

    @Override
    public void prepareSuccessView(ViewTasksOutputData outputData) {
        final TasksState state = getTasksViewModel().getState();
        final List<CourseOption> courseOptions =
                getFormatter().toCourseOptions(outputData.getCourses());
        state.setCourseOptions(courseOptions);
        showTaskList(state, outputData.getTasks());
        state.setErrorMessage("");
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged();
    }
}
