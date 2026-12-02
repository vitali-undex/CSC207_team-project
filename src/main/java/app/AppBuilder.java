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
import interface_adapter.tasks.TaskCalendarViewModel;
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
import use_case.view_tasks.TaskCourseDataAccessInterface;
import use_case.view_tasks.ViewTasksInteractor;
import view.AppShell;
import view.GradeCalculatorView;
import view.TasksView;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.time.Clock;
import java.util.List;

/**
 * Creates every object in the app and connects them, as in the ca-login lab
 * code. Each page of the main window is added with its own add...View method,
 * and each use case with its own add...UseCase method.
 */
public class AppBuilder {

    public static final String WINDOW_TITLE = "Quercus Course Tracker";


    private final AppShell shell = new AppShell("Quercus Tracker", "CSC207 team project");
    private final Clock clock = Clock.systemDefaultZone();

    // Tasks are kept in memory until they are saved to a JSON file.
    private final InMemoryTaskDataAccessObject taskDataAccessObject =
            new InMemoryTaskDataAccessObject();

    // The student's tasks on the calendar. The task presenters update it and the
    // calendar shows it, so it exists before either page is added.
    private final TaskCalendarViewModel taskCalendarViewModel = new TaskCalendarViewModel();

    // Where the course menu's courses come from. There are none until Quercus is
    // connected; then it is the connected account.
    private TaskCourseDataAccessInterface courseDataAccessObject = () -> List.of();

    private TasksViewModel tasksViewModel;
    private TasksView tasksView;
    private ViewTasksPresenter viewTasksPresenter;
    private ViewTasksController viewTasksController;
    private GradeCalculatorView gradeCalculatorView;

    /**
     * Adds the "Calendar" page (use case 2), with its Connect Quercus button. It
     * also shows the student's tasks (use case 5), and connecting Quercus fills the
     * Tasks page's course menu.
     *
     * @return this builder
     */
    public AppBuilder addCalendarView() {
        shell.addPage("Calendar", "Every Quercus deadline and your own tasks, day by day",
                DeadlineCalendarMain.createCalendarPanel(taskCalendarViewModel,
                        this::useQuercusCourses), false);
        return this;
    }

    /**
     * Adds the "Grades" page (use case 3), on made-up demo courses for now.
     *
     * @return this builder
     */
    public AppBuilder addGradeCalculatorView() {
        gradeCalculatorView = new GradeCalculatorAppBuilder().build(new DemoGradeDataAccessObject(),
                new JsonGradingSchemeDataAccessObject(GradeCalculatorMain.schemeFile()));
        shell.addPage("Grades", "Your current grade from each syllabus · demo courses for now",
                gradeCalculatorView, false);
        return this;
    }

    /**
     * Adds the "Announcements" page (use case 4).
     *
     * @return this builder
     */
    public AppBuilder addAnnouncementsView() {
        shell.addPage("Announcements", "New posts from all your courses",
                AnnouncementsAppBuilder.buildView(), true);
        return this;
    }

    /**
     * Adds the "Tasks" page (use case 5).
     *
     * @return this builder
     */
    public AppBuilder addTasksView() {
        tasksViewModel = new TasksViewModel();
        tasksView = new TasksView(tasksViewModel);
        shell.addPage("Tasks", "Your own to-dos next to the Quercus deadlines", tasksView, true);
        return this;
    }

    /**
     * Adds the add task use case. Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addAddTaskUseCase() {
        final AddTaskOutputBoundary presenter =
                new AddTaskPresenter(tasksViewModel, taskCalendarViewModel);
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
        final CompleteTaskOutputBoundary presenter =
                new CompleteTaskPresenter(tasksViewModel, taskCalendarViewModel);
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
        final DeleteTaskOutputBoundary presenter =
                new DeleteTaskPresenter(tasksViewModel, taskCalendarViewModel);
        final DeleteTaskInputBoundary interactor =
                new DeleteTaskInteractor(taskDataAccessObject, presenter, clock);
        tasksView.setDeleteTaskController(new DeleteTaskController(interactor));
        return this;
    }

    /**
     * Adds the view tasks use case, which fills the tab when the app opens and
     * again when Quercus is connected. Call {@link #addTasksView()} first.
     *
     * @return this builder
     */
    public AppBuilder addViewTasksUseCase() {
        viewTasksPresenter = new ViewTasksPresenter(tasksViewModel, taskCalendarViewModel,
                SwingUtilities::invokeLater);
        viewTasksController = createViewTasksController();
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
        application.setContentPane(shell);

        loadTasks();
        if (gradeCalculatorView != null) {
            gradeCalculatorView.open();
        }
        return application;
    }

    /**
     * Called on the Swing thread when Quercus is connected: the course menu on the
     * Tasks page now offers the connected account's courses.
     */
    private void useQuercusCourses(TaskCourseDataAccessInterface quercusCourses) {
        courseDataAccessObject = quercusCourses;
        if (viewTasksPresenter != null) {
            viewTasksController = createViewTasksController();
            loadTasks();
        }
    }

    private ViewTasksController createViewTasksController() {
        return new ViewTasksController(new ViewTasksInteractor(taskDataAccessObject,
                courseDataAccessObject, viewTasksPresenter, clock));
    }

    /**
     * Runs the view tasks use case on a background thread, since the courses may
     * come over the network. Its presenter hands the result back to the Swing
     * thread.
     */
    private void loadTasks() {
        if (viewTasksController != null) {
            final Thread loader = new Thread(viewTasksController::execute, "Load tasks");
            loader.setDaemon(true);
            loader.start();
        }
    }
}
