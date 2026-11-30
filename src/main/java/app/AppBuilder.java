package app;

import data_access.DemoGradeDataAccessObject;
import data_access.InMemoryTaskDataAccessObject;
import data_access.JsonGradingSchemeDataAccessObject;
import entity.TaskFactory;
import interface_adapter.tasks.AddTaskController;
import interface_adapter.tasks.AddTaskPresenter;
import interface_adapter.tasks.CompleteTaskController;
import interface_adapter.tasks.CompleteTaskPresenter;
import interface_adapter.tasks.DeleteTaskController;
import interface_adapter.tasks.DeleteTaskPresenter;
import interface_adapter.tasks.TasksViewModel;
import interface_adapter.tasks.ViewTasksController;
import interface_adapter.tasks.ViewTasksPresenter;
import use_case.add_task.AddTaskInputBoundary;
import use_case.add_task.AddTaskInteractor;
import use_case.add_task.AddTaskOutputBoundary;
import use_case.complete_task.CompleteTaskInputBoundary;
import use_case.complete_task.CompleteTaskInteractor;
import use_case.complete_task.CompleteTaskOutputBoundary;
import use_case.delete_task.DeleteTaskInputBoundary;
import use_case.delete_task.DeleteTaskInteractor;
import use_case.delete_task.DeleteTaskOutputBoundary;
import use_case.view_tasks.ViewTasksInputBoundary;
import use_case.view_tasks.ViewTasksInteractor;
import use_case.view_tasks.ViewTasksOutputBoundary;
import view.GradeCalculatorView;
import view.TasksView;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.time.Clock;

/**
 * Creates every object in the app and connects them, as in the ca-login lab
 * code. Each tab of the main window is added with its own add...View method,
 * and each use case with its own add...UseCase method.
 */
public class AppBuilder {

    public static final String WINDOW_TITLE = "Quercus Course Tracker";

    private static final Color MUTED = new Color(0x495E76);
    private static final float TITLE_SIZE = 22f;
    private static final int PADDING = 8;

    private final JTabbedPane tabs = new JTabbedPane();
    private final Clock clock = Clock.systemDefaultZone();

    // Tasks are kept in memory until they are saved to a JSON file.
    private final InMemoryTaskDataAccessObject taskDataAccessObject =
            new InMemoryTaskDataAccessObject();

    private TasksViewModel tasksViewModel;
    private TasksView tasksView;
    private ViewTasksController viewTasksController;
    private GradeCalculatorView gradeCalculatorView;

    /**
     * Adds the "Calendar" tab (use case 2), with its Connect Quercus button.
     *
     * @return this builder
     */
    public AppBuilder addCalendarView() {
        tabs.addTab("Calendar", DeadlineCalendarMain.createCalendarPanel());
        return this;
    }

    /**
     * Adds the "Grades" tab (use case 3), on made-up demo courses for now.
     *
     * @return this builder
     */
    public AppBuilder addGradeCalculatorView() {
        gradeCalculatorView = new GradeCalculatorAppBuilder().build(new DemoGradeDataAccessObject(),
                new JsonGradingSchemeDataAccessObject(GradeCalculatorMain.schemeFile()));
        final JLabel note = new JLabel("Demo data: these courses and marks are made up.");
        note.setForeground(MUTED);
        note.setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING * 2, 0, PADDING * 2));
        final JPanel tab = new JPanel(new BorderLayout());
        tab.add(note, BorderLayout.NORTH);
        tab.add(gradeCalculatorView, BorderLayout.CENTER);
        tabs.addTab("Grades", tab);
        return this;
    }

    /**
     * Adds the "Announcements" tab (use case 4).
     *
     * @return this builder
     */
    public AppBuilder addAnnouncementsView() {
        tabs.addTab("Announcements", padded(AnnouncementsAppBuilder.buildView()));
        return this;
    }

    /**
     * Adds the "My tasks" tab (use case 5).
     *
     * @return this builder
     */
    public AppBuilder addTasksView() {
        tasksViewModel = new TasksViewModel();
        tasksView = new TasksView(tasksViewModel);
        tabs.addTab(tasksView.getViewName(), padded(tasksView));
        return this;
    }

    /**
     * Adds the add task use case. Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addAddTaskUseCase() {
        final AddTaskOutputBoundary presenter = new AddTaskPresenter(tasksViewModel);
        final AddTaskInputBoundary interactor = new AddTaskInteractor(taskDataAccessObject,
                presenter, new TaskFactory(), clock);
        tasksView.setAddTaskController(new AddTaskController(interactor));
        return this;
    }

    /**
     * Adds the complete task use case. Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addCompleteTaskUseCase() {
        final CompleteTaskOutputBoundary presenter = new CompleteTaskPresenter(tasksViewModel);
        final CompleteTaskInputBoundary interactor =
                new CompleteTaskInteractor(taskDataAccessObject, presenter, clock);
        tasksView.setCompleteTaskController(new CompleteTaskController(interactor));
        return this;
    }

    /**
     * Adds the delete task use case. Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addDeleteTaskUseCase() {
        final DeleteTaskOutputBoundary presenter = new DeleteTaskPresenter(tasksViewModel);
        final DeleteTaskInputBoundary interactor =
                new DeleteTaskInteractor(taskDataAccessObject, presenter, clock);
        tasksView.setDeleteTaskController(new DeleteTaskController(interactor));
        return this;
    }

    /**
     * Adds the view tasks use case, which fills the tab when the app opens.
     * Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addViewTasksUseCase() {
        final ViewTasksOutputBoundary presenter = new ViewTasksPresenter(tasksViewModel);
        final ViewTasksInputBoundary interactor =
                new ViewTasksInteractor(taskDataAccessObject, presenter, clock);
        viewTasksController = new ViewTasksController(interactor);
        return this;
    }

    /**
     * Creates the main window with every tab that was added, and loads the
     * saved tasks.
     *
     * @return the main window, not yet visible
     */
    public JFrame build() {
        final JFrame application = new JFrame(WINDOW_TITLE);
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        final JPanel content = new JPanel(new BorderLayout());
        content.add(header(), BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);
        application.setContentPane(content);

        if (viewTasksController != null) {
            viewTasksController.execute();
        }
        if (gradeCalculatorView != null) {
            gradeCalculatorView.open();
        }
        return application;
    }

    /** Puts a screen inside the same margins as the other tabs. */
    private static JPanel padded(JComponent screen) {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(PADDING * 2, PADDING * 3, PADDING * 2,
                PADDING * 3));
        panel.add(screen, BorderLayout.CENTER);
        return panel;
    }

    /** The bar above the tabs: the app's name and what it does. */
    private static JPanel header() {
        final JLabel title = new JLabel(WINDOW_TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, TITLE_SIZE));
        final JLabel subtitle =
                new JLabel("Deadlines, grades, tasks and announcements in one place");
        subtitle.setForeground(MUTED);
        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(PADDING * 2, PADDING * 2, PADDING,
                PADDING * 2));
        header.add(title);
        header.add(subtitle);
        return header;
    }
}
