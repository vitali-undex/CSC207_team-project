package view;

import data_access.InMemoryTaskDataAccessObject;
import entity.Course;
import entity.TaskFactory;
import interface_adapter.tasks.AddTaskController;
import interface_adapter.tasks.AddTaskPresenter;
import interface_adapter.tasks.TasksViewModel;
import interface_adapter.tasks.ViewTasksPresenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.add_task.AddTaskInputData;
import use_case.add_task.AddTaskInteractor;
import use_case.view_tasks.ViewTasksInteractor;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests due-date validation before a task is sent to the controller. */
class TasksViewTest {

    private final List<AddTaskInputData> requests = new ArrayList<>();
    private TasksViewModel viewModel;
    private JTextField titleField;
    private JCheckBox hasDueDateBox;
    private JSpinner.DateEditor dateEditor;

    @BeforeEach
    void setUp() throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            viewModel = new TasksViewModel();
            final TasksView view = new TasksView(viewModel);
            view.setAddTaskController(new AddTaskController(requests::add));
            titleField = findComponent(view, JTextField.class);
            hasDueDateBox = findComponent(view, JCheckBox.class);
            dateEditor = (JSpinner.DateEditor) findComponent(view, JSpinner.class).getEditor();
            titleField.setText("Read chapter 3");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"not a date", ""})
    void invalidDueDateDoesNotSubmitThePreviousDate(String text)
            throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            hasDueDateBox.doClick();
            dateEditor.getTextField().setText(text);

            titleField.postActionEvent();

            assertTrue(requests.isEmpty());
            assertEquals("Please enter a valid due date.", viewModel.getState().getErrorMessage());
            assertEquals("Read chapter 3", titleField.getText());
        });
    }

    @Test
    void impossibleDateIsNotChangedToAnotherDay()
            throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            hasDueDateBox.doClick();
            final String validDate = dateEditor.getFormat().format(toDate(LocalDate.of(2028, 2, 28)));
            dateEditor.getTextField().setText(validDate.replace("28,", "30,"));

            titleField.postActionEvent();

            assertTrue(requests.isEmpty());
            assertEquals("Please enter a valid due date.", viewModel.getState().getErrorMessage());
        });
    }

    @Test
    void correctedDateIsSubmitted()
            throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            hasDueDateBox.doClick();
            dateEditor.getTextField().setText("not a date");
            titleField.postActionEvent();
            final LocalDate dueDate = LocalDate.of(2028, 2, 28);
            dateEditor.getTextField().setText(dateEditor.getFormat().format(toDate(dueDate)));

            titleField.postActionEvent();

            assertEquals(1, requests.size());
            assertEquals(dueDate, requests.get(0).getDueDate());
            assertEquals("Read chapter 3", requests.get(0).getTitle());
        });
    }

    @Test
    void uncheckedDueDateIgnoresInvalidDateText()
            throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            dateEditor.getTextField().setText("not a date");

            titleField.postActionEvent();

            assertEquals(1, requests.size());
            assertNull(requests.get(0).getDueDate());
        });
    }

    @Test
    void quercusCoursesFillTheMenuAndAnAddedTaskSaysWhereItIsOnTheCalendar()
            throws InvocationTargetException, InterruptedException {
        SwingUtilities.invokeAndWait(() -> {
            final Clock clock = Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"),
                    ZoneOffset.UTC);
            final TasksViewModel model = new TasksViewModel();
            final TasksView view = new TasksView(model);
            final InMemoryTaskDataAccessObject tasks = new InMemoryTaskDataAccessObject();
            view.setAddTaskController(new AddTaskController(new AddTaskInteractor(tasks,
                    new AddTaskPresenter(model), new TaskFactory(), clock)));
            new ViewTasksInteractor(tasks,
                    () -> List.of(new Course("1", "CSC207H1", "Software Design")),
                    new ViewTasksPresenter(model), clock).execute();

            final JComboBox<?> courses = findComponent(view, JComboBox.class);
            assertEquals(2, courses.getItemCount());
            assertEquals("CSC207H1", courses.getItemAt(1).toString());
            courses.setSelectedIndex(1);
            final JTextField title = findComponent(view, JTextField.class);
            title.setText("Study for the final");
            findComponent(view, JCheckBox.class).doClick();
            final JSpinner.DateEditor editor =
                    (JSpinner.DateEditor) findComponent(view, JSpinner.class).getEditor();
            editor.getTextField().setText(editor.getFormat().format(
                    toDate(LocalDate.of(2026, 12, 4))));

            title.postActionEvent();

            assertEquals("Added \"Study for the final\" to your calendar on Fri, Dec 4, 2026.",
                    view.getNotice());
            assertEquals("1", tasks.getAllTasks().get(0).getCourseId());
            assertEquals("", title.getText());
        });
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static <T extends Component> T findComponent(Container parent, Class<T> type) {
        for (Component component : parent.getComponents()) {
            if (type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                final T nested = findComponent((Container) component, type);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}
