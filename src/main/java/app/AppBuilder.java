package app;

import data_access.CanvasAccountDataAccessObject;
import data_access.CanvasAnnouncementsDataAccessObject;
import data_access.CanvasApiDataAccessObject;
import data_access.CanvasConnectionManager;
import data_access.CanvasGradeDataAccessObject;
import data_access.DemoAnnouncementsDataAccessObject;
import data_access.DemoFallbackAnnouncementsDataAccessObject;
import data_access.DemoFallbackGradeDataAccessObject;
import data_access.DemoGradeDataAccessObject;
import data_access.InMemoryTaskDataAccessObject;
import data_access.JsonCalendarDataAccessObject;
import data_access.JsonGradingSchemeDataAccessObject;
import entity.TaskFactory;
import interface_adapter.connect_quercus.ConnectQuercusController;
import interface_adapter.connect_quercus.ConnectQuercusPresenter;
import interface_adapter.connect_quercus.ConnectQuercusViewModel;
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
import use_case.connect_quercus.ConnectQuercusDataAccessInterface;
import use_case.connect_quercus.ConnectQuercusInputBoundary;
import use_case.connect_quercus.ConnectQuercusInteractor;
import use_case.connect_quercus.ConnectQuercusOutputBoundary;
import use_case.connect_quercus.ConnectQuercusOutputData;
import use_case.delete_task.DeleteTaskInputBoundary;
import use_case.delete_task.DeleteTaskInteractor;
import use_case.delete_task.DeleteTaskOutputBoundary;
import use_case.view_tasks.TaskCourseDataAccessInterface;
import use_case.view_tasks.ViewTasksInteractor;
import view.AnnouncementsView;
import view.AppShell;
import view.CalendarView;
import view.ConnectQuercusView;
import view.GradeCalculatorView;
import view.TasksView;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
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
    private final Clock calendarClock = Clock.system(ZoneId.of("America/Toronto"));
    private final CanvasConnectionManager connectionManager = new CanvasConnectionManager();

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
    private CalendarView calendarView;
    private GradeCalculatorView gradeCalculatorView;
    private AnnouncementsView announcementsView;

    /**
     * Adds the "Calendar" page (use case 2) and the app-wide Connect Quercus control
     * (use case 1). The calendar also shows the student's tasks (use case 5), and
     * connecting Quercus fills the Tasks page's course menu.
     *
     * @return this builder
     */
    public AppBuilder addCalendarView() {
        calendarView = new CalendarAppBuilder().buildPreview(calendarClock, taskCalendarViewModel);
        shell.addPage("Calendar", "Every Quercus deadline and your own tasks, day by day",
                calendarView, false);
        addConnectQuercusControl();
        return this;
    }

    private void addConnectQuercusControl() {
        final ConnectQuercusViewModel viewModel = new ConnectQuercusViewModel();
        final ConnectQuercusPresenter screenPresenter =
                new ConnectQuercusPresenter(viewModel, SwingUtilities::invokeLater);
        final ConnectQuercusOutputBoundary presenter = new ConnectQuercusOutputBoundary() {
            @Override
            public void prepareSuccessView(ConnectQuercusOutputData outputData) {
                screenPresenter.prepareSuccessView(outputData);
                SwingUtilities.invokeLater(() -> refreshConnectedFeatures(outputData));
            }

            @Override
            public void prepareFailView(String errorMessage) {
                screenPresenter.prepareFailView(errorMessage);
            }
        };
        final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        final ConnectQuercusDataAccessInterface dataAccess =
                new CanvasAccountDataAccessObject(client, connectionManager);
        final ConnectQuercusInputBoundary interactor =
                new ConnectQuercusInteractor(dataAccess, presenter);
        final ConnectQuercusController controller = new ConnectQuercusController(interactor);
        shell.setConnectionControl(new ConnectQuercusView(controller, viewModel));
    }

    private void refreshConnectedFeatures(ConnectQuercusOutputData account) {
        if (gradeCalculatorView != null) {
            gradeCalculatorView.setConnected(true);
        }
        if (announcementsView != null) {
            announcementsView.setConnected(true);
        }
        if (calendarView != null) {
            final LocalDate selectedDate = calendarView.getSelectedDate();
            calendarView = new CalendarAppBuilder().build(
                    new CanvasApiDataAccessObject(connectionManager, calendarClock),
                    new JsonCalendarDataAccessObject(calendarCacheFile(account.getUserId())),
                    calendarClock, taskCalendarViewModel);
            shell.replacePage("Calendar", calendarView);
            calendarView.open(selectedDate);
        }
        useQuercusCourses(new CanvasApiDataAccessObject(connectionManager, calendarClock));
        if (gradeCalculatorView != null) {
            gradeCalculatorView.open();
        }
        if (announcementsView != null) {
            announcementsView.open();
        }
    }

    private static Path calendarCacheFile(String userId) {
        final String safeId = userId.replaceAll("[^A-Za-z0-9_-]", "_");
        return Path.of(System.getProperty("user.home"), ".quercus-tracker",
                "deadlines-" + safeId + ".json");
    }

    /**
     * Adds the "Grades" page (use case 3), backed by the active Canvas account.
     *
     * @return this builder
     */
    public AppBuilder addGradeCalculatorView() {
        gradeCalculatorView = new GradeCalculatorAppBuilder().buildAsync(
                new DemoFallbackGradeDataAccessObject(connectionManager,
                        new CanvasGradeDataAccessObject(connectionManager),
                        new DemoGradeDataAccessObject()),
                new JsonGradingSchemeDataAccessObject(GradeCalculatorMain.schemeFile()));
        shell.addPage("Grades", "Your current grade from each syllabus",
                gradeCalculatorView, false);
        return this;
    }

    /**
     * Adds the "Announcements" page (use case 4).
     *
     * @return this builder
     */
    public AppBuilder addAnnouncementsView() {
        announcementsView = AnnouncementsAppBuilder.buildAsyncView(
                new DemoFallbackAnnouncementsDataAccessObject(connectionManager,
                        new CanvasAnnouncementsDataAccessObject(connectionManager),
                        new DemoAnnouncementsDataAccessObject()));
        shell.addPage("Announcements", "New posts from all your courses", announcementsView, true);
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
