package view;

import app.CalendarAppBuilder;
import data_access.InMemoryTaskDataAccessObject;
import entity.TaskFactory;
import interface_adapter.tasks.AddTaskController;
import interface_adapter.tasks.AddTaskPresenter;
import interface_adapter.tasks.CalendarTask;
import interface_adapter.tasks.CompleteTaskController;
import interface_adapter.tasks.CompleteTaskPresenter;
import interface_adapter.tasks.TaskCalendarViewModel;
import interface_adapter.tasks.TasksViewModel;
import org.junit.jupiter.api.Test;
import use_case.add_task.AddTaskInteractor;
import use_case.complete_task.CompleteTaskInteractor;

import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the student's own tasks show on the calendar (use case 5 with use case 2). */
class CalendarViewTasksTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 11, 20);

    private static void onSwingThread(Runnable test) throws Throwable {
        try {
            SwingUtilities.invokeAndWait(test);
        }
        catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }

    @Test
    void addingATaskShowsItOnTheCalendarAndTickingItStrikesItThrough() throws Throwable {
        onSwingThread(() -> {
            final TaskCalendarViewModel calendarTasks = new TaskCalendarViewModel();
            final CalendarView calendar = new CalendarAppBuilder().buildPreview(CLOCK,
                    calendarTasks);
            final TasksViewModel tasksViewModel = new TasksViewModel();
            final InMemoryTaskDataAccessObject tasks = new InMemoryTaskDataAccessObject();
            final AddTaskController add = new AddTaskController(new AddTaskInteractor(tasks,
                    new AddTaskPresenter(tasksViewModel, calendarTasks),
                    new TaskFactory(() -> "t1"), CLOCK));
            final CompleteTaskController complete = new CompleteTaskController(
                    new CompleteTaskInteractor(tasks,
                            new CompleteTaskPresenter(tasksViewModel, calendarTasks), CLOCK));

            add.execute("Study for the midterm", null, FRIDAY, false);

            final JButton friday = dayCell(calendar, FRIDAY);
            assertTrue(friday.getText().contains("Study for the"));
            assertTrue(friday.getAccessibleContext().getAccessibleName().endsWith("1 tasks"));
            friday.doClick();
            final JList<?> details = find(calendar, JList.class);
            assertEquals(2, details.getModel().getSize());
            final String detail = details.getModel().getElementAt(0).toString();
            assertTrue(detail.contains("Study for the midterm") && detail.contains("My task"));
            assertEquals("Your synced deadlines will appear here.",
                    details.getModel().getElementAt(1));

            complete.execute("t1", true);

            assertTrue(dayCell(calendar, FRIDAY).getText().contains("<s>"));
            assertTrue(details.getModel().getElementAt(0).toString().contains("Done"));
        });
    }

    @Test
    void showsTheCourseAndOverdueTasksAndCountsTheRest() throws Throwable {
        onSwingThread(() -> {
            final TaskCalendarViewModel calendarTasks = new TaskCalendarViewModel();
            final CalendarView calendar = new CalendarAppBuilder().buildPreview(CLOCK,
                    calendarTasks);
            final List<CalendarTask> onFriday = new ArrayList<>();
            onFriday.add(new CalendarTask("t1", "Lab 6", "CSC207H1", false, true));
            onFriday.add(new CalendarTask("t2", "Quiz <3>", "", false, false));
            onFriday.add(new CalendarTask("t3", "Email TA", "", false, false));

            calendarTasks.getState().setTasks(Map.of(FRIDAY, onFriday));
            calendarTasks.firePropertyChanged();

            final JButton friday = dayCell(calendar, FRIDAY);
            assertTrue(friday.getText().contains("+1 more"));
            assertTrue(friday.getText().contains("Quiz &lt;3&gt;"));
            friday.doClick();
            final String lab = find(calendar, JList.class).getModel().getElementAt(0).toString();
            assertTrue(lab.contains("CSC207H1") && lab.contains("Overdue"));
        });
    }

    @Test
    void aReplacedCalendarStopsFollowingTasks() throws Throwable {
        onSwingThread(() -> {
            final TaskCalendarViewModel calendarTasks = new TaskCalendarViewModel();
            final CalendarView calendar = new CalendarAppBuilder().buildPreview(CLOCK,
                    calendarTasks);
            calendar.detach();

            calendarTasks.getState().setTasks(Map.of(FRIDAY,
                    List.of(new CalendarTask("t1", "Lab 6", "", false, false))));
            calendarTasks.firePropertyChanged();

            assertFalse(dayCell(calendar, FRIDAY).getText().contains("Lab 6"));
        });
    }

    private static JButton dayCell(CalendarView calendar, LocalDate date) {
        for (JButton button : components(calendar, JButton.class)) {
            if (date.equals(button.getClientProperty("date"))) {
                return button;
            }
        }
        throw new AssertionError("No cell for " + date);
    }

    private static <T extends Component> T find(Container root, Class<T> type) {
        return components(root, type).get(0);
    }

    private static <T extends Component> List<T> components(Container root, Class<T> type) {
        final List<T> matches = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                matches.add(type.cast(child));
            }
            if (child instanceof Container) {
                matches.addAll(components((Container) child, type));
            }
        }
        return matches;
    }
}
