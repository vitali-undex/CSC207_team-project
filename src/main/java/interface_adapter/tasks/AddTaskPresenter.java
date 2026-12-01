package interface_adapter.tasks;

import use_case.add_task.AddTaskOutputBoundary;
import use_case.add_task.AddTaskOutputData;
import use_case.tasks.TaskSummary;

import java.time.LocalDate;

/**
 * The presenter for the add task use case. A task with a due date also shows on
 * the calendar.
 */
public class AddTaskPresenter extends TaskListPresenter implements AddTaskOutputBoundary {

    /**
     * Creates a presenter that updates only the Tasks page.
     *
     * @param tasksViewModel the view model this presenter updates
     */
    public AddTaskPresenter(TasksViewModel tasksViewModel) {
        this(tasksViewModel, new TaskCalendarViewModel());
    }

    /**
     * Creates the presenter.
     *
     * @param tasksViewModel        the Tasks page's view model
     * @param taskCalendarViewModel the tasks on the calendar
     */
    public AddTaskPresenter(TasksViewModel tasksViewModel,
                            TaskCalendarViewModel taskCalendarViewModel) {
        super(tasksViewModel, taskCalendarViewModel);
    }

    @Override
    public void prepareSuccessView(AddTaskOutputData outputData) {
        final TasksState state = getTasksViewModel().getState();
        showTaskList(state, outputData.getTasks());
        state.setErrorMessage("");
        state.setPastDueQuestion("");
        state.setHighlightedTaskId(outputData.getAddedTaskId());
        state.setNotice(addedNotice(outputData));
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged(TasksViewModel.TASK_ADDED);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final TasksState state = getTasksViewModel().getState();
        state.setErrorMessage(errorMessage);
        state.setPastDueQuestion("");
        state.clearAttention();
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged();
    }

    @Override
    public void preparePastDueConfirmation(String title, LocalDate dueDate) {
        final TasksState state = getTasksViewModel().getState();
        state.setErrorMessage("");
        state.clearAttention();
        state.setPastDueQuestion("\"" + title + "\" was due on "
                + getFormatter().formatDate(dueDate)
                + ", which has already passed. Add it anyway?");
        getTasksViewModel().setState(state);
        getTasksViewModel().firePropertyChanged(TasksViewModel.PAST_DUE_QUESTION);
    }

    private String addedNotice(AddTaskOutputData outputData) {
        for (TaskSummary task : outputData.getTasks()) {
            if (task.getId().equals(outputData.getAddedTaskId())) {
                if (task.getDueDate() == null) {
                    return "Added \"" + task.getTitle() + "\".";
                }
                return "Added \"" + task.getTitle() + "\" to your calendar on "
                        + getFormatter().formatDate(task.getDueDate()) + ".";
            }
        }
        return "";
    }
}
