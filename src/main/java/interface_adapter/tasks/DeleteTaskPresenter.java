package interface_adapter.tasks;

import use_case.delete_task.DeleteTaskOutputBoundary;
import use_case.delete_task.DeleteTaskOutputData;

/**
 * The presenter for the delete task use case. A deleted task leaves the
 * calendar too.
 */
public class DeleteTaskPresenter extends TaskListPresenter implements DeleteTaskOutputBoundary {

    /**
     * Creates a presenter that updates only the Tasks page.
     *
     * @param tasksViewModel the view model this presenter updates
     */
    public DeleteTaskPresenter(TasksViewModel tasksViewModel) {
        this(tasksViewModel, new TaskCalendarViewModel());
    }

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     */
    public DeleteTaskPresenter(TasksViewModel tasksViewModel,
                               TaskCalendarViewModel taskCalendarViewModel) {
        super(tasksViewModel, taskCalendarViewModel);
    }

    @Override
    public void prepareSuccessView(DeleteTaskOutputData outputData) {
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
