package use_case.view_tasks;

import entity.Task;

import java.util.List;

/**
 * The task storage the view tasks use case needs. The courses come from
 * {@link TaskCourseDataAccessInterface}.
 */
public interface ViewTasksDataAccessInterface {

    /**
     * Returns every saved task, in no particular order.
     *
     * @return the saved tasks
     */
    List<Task> getAllTasks();
}
