package data_access;

import entity.Task;
import use_case.add_task.AddTaskDataAccessInterface;
import use_case.complete_task.CompleteTaskDataAccessInterface;
import use_case.delete_task.DeleteTaskDataAccessInterface;
import use_case.view_tasks.ViewTasksDataAccessInterface;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps tasks in memory only, so they are gone when the app closes. Used by the
 * tests, and by the app until tasks are saved to a JSON file.
 *
 * <p>The methods are synchronized because the task list is read on a background
 * thread while the student's Quercus courses load.
 */
public class InMemoryTaskDataAccessObject implements AddTaskDataAccessInterface,
        CompleteTaskDataAccessInterface, DeleteTaskDataAccessInterface,
        ViewTasksDataAccessInterface {

    private final Map<String, Task> tasks = new LinkedHashMap<>();

    @Override
    public synchronized boolean existsById(String taskId) {
        return tasks.containsKey(taskId);
    }

    @Override
    public synchronized Task getTask(String taskId) {
        return tasks.get(taskId);
    }

    @Override
    public synchronized void save(Task task) {
        tasks.put(task.getId(), task);
    }

    @Override
    public synchronized void delete(String taskId) {
        tasks.remove(taskId);
    }

    @Override
    public synchronized List<Task> getAllTasks() {
        return new ArrayList<>(tasks.values());
    }
}
