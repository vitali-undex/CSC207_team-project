package interface_adapter.tasks;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The student's tasks that have a due date, grouped by the day they are due,
 * for the calendar.
 */
public class TaskCalendarState {

    private Map<LocalDate, List<CalendarTask>> tasksByDate = Collections.emptyMap();

    /**
     * Returns the tasks due on a day, in the same order as the task list.
     *
     * @param date the day
     * @return the tasks due that day, or an empty list if there are none
     */
    public List<CalendarTask> getTasksOn(LocalDate date) {
        return tasksByDate.getOrDefault(date, Collections.emptyList());
    }

    /**
     * Replaces every task on the calendar.
     *
     * @param tasks the tasks, grouped by due date
     */
    public void setTasks(Map<LocalDate, List<CalendarTask>> tasks) {
        final Map<LocalDate, List<CalendarTask>> copy = new HashMap<>();
        for (Map.Entry<LocalDate, List<CalendarTask>> entry : tasks.entrySet()) {
            copy.put(entry.getKey(),
                    Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
        }
        tasksByDate = Collections.unmodifiableMap(copy);
    }
}
