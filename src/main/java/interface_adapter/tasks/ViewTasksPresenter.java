package interface_adapter.tasks;

import use_case.view_tasks.ViewTasksOutputBoundary;
import use_case.view_tasks.ViewTasksOutputData;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * The presenter for the view tasks use case. Fills the course menu with the
 * student's Quercus courses, and shows the tasks in the table and on the
 * calendar.
 *
 * <p>The use case may run on a background thread while the courses load, so the
 * view models are updated through the UI executor, as in the calendar's presenter.
 */
public class ViewTasksPresenter extends TaskListPresenter implements ViewTasksOutputBoundary {

    private final Executor uiExecutor;

    /**
     * Creates a presenter that updates only the Tasks page, on the calling thread.
     *
     * @param tasksViewModel the view model this presenter updates
     */
    public ViewTasksPresenter(TasksViewModel tasksViewModel) {
        this(tasksViewModel, new TaskCalendarViewModel(), Runnable::run);
    }

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     * @param uiExecutor            runs view model updates on the UI thread
     */
    public ViewTasksPresenter(TasksViewModel tasksViewModel,
                              TaskCalendarViewModel taskCalendarViewModel, Executor uiExecutor) {
        super(tasksViewModel, taskCalendarViewModel);
        this.uiExecutor = uiExecutor;
    }

    @Override
    public void prepareSuccessView(ViewTasksOutputData outputData) {
        uiExecutor.execute(() -> show(outputData));
    }

    private void show(ViewTasksOutputData outputData) {
        final TasksState state = getTasksViewModel().getState();
        final List<CourseOption> courseOptions =
                getFormatter().toCourseOptions(outputData.getCourses());
        state.setCourseOptions(courseOptions);
        showTaskList(state, outputData.getTasks());
        if (outputData.areCoursesLoaded()) {
            state.setErrorMessage("");
        }
        else {
            state.setErrorMessage(TasksViewModel.COURSES_UNAVAILABLE_MESSAGE);
        }
        state.clearAttention();
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged();
    }
}
