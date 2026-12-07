package interface_adapter.tasks;

import use_case.complete_task.CompleteTaskOutputBoundary;
import use_case.complete_task.CompleteTaskOutputData;

/**
 * The presenter for the complete task use case. The calendar shows the task as
 * done or not done too.
 */
public class CompleteTaskPresenter extends TaskListPresenter
        implements CompleteTaskOutputBoundary {

    /**
     * Creates a presenter that updates only the Tasks page.
     *
     * @param tasksViewModel the view model this presenter updates
     */
    public CompleteTaskPresenter(TasksViewModel tasksViewModel) {
        this(tasksViewModel, new TaskCalendarViewModel());
    }

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     */
    public CompleteTaskPresenter(TasksViewModel tasksViewModel,
                                 TaskCalendarViewModel taskCalendarViewModel) {
        super(tasksViewModel, taskCalendarViewModel);
    }

    @Override
    public void prepareSuccessView(CompleteTaskOutputData outputData) {
        final TasksState state = getTasksViewModel().getState();
        showTaskList(state, outputData.getTasks());
        state.setErrorMessage("");
        state.clearAttention();
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final TasksState state = getTasksViewModel().getState();
        state.setErrorMessage(errorMessage);
        state.clearAttention();
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged();
    }
}
