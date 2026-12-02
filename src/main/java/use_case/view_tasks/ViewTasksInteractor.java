package use_case.view_tasks;

import entity.Course;
import use_case.tasks.TaskListMapper;
import use_case.tasks.TaskSummary;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The view tasks use case: loads the saved tasks, sorted by due date, and the
 * student's Quercus courses that a new task can be linked to. Runs when the app
 * opens and again when Quercus is connected.
 *
 * <p>If the courses can't be loaded, the tasks are still shown, the course menu
 * offers no courses, and the output says the courses are unavailable.
 */
public class ViewTasksInteractor implements ViewTasksInputBoundary {

    private static final Comparator<CourseChoice> BY_CODE =
            Comparator.comparing(CourseChoice::getCode, String.CASE_INSENSITIVE_ORDER);

    private final ViewTasksDataAccessInterface taskDataAccessObject;
    private final TaskCourseDataAccessInterface courseDataAccessObject;
    private final ViewTasksOutputBoundary presenter;
    private final Clock clock;
    private final TaskListMapper taskListMapper = new TaskListMapper();

    /**
     * Creates the interactor.
     *
     * @param taskDataAccessObject   where tasks are saved
     * @param courseDataAccessObject where the student's courses come from
     * @param presenter              receives the result
     * @param clock                  gives today's date; tests pass a fixed clock
     */
    public ViewTasksInteractor(ViewTasksDataAccessInterface taskDataAccessObject,
                               TaskCourseDataAccessInterface courseDataAccessObject,
                               ViewTasksOutputBoundary presenter,
                               Clock clock) {
        this.taskDataAccessObject = taskDataAccessObject;
        this.courseDataAccessObject = courseDataAccessObject;
        this.presenter = presenter;
        this.clock = clock;
    }

    @Override
    public void execute() {
        // Courses first: they may come over the network, and the tasks should be as
        // fresh as possible when the result is shown.
        List<CourseChoice> courses;
        boolean coursesLoaded = true;
        try {
            courses = toSortedChoices(courseDataAccessObject.getCourses());
        }
        catch (IOException exception) {
            courses = List.of();
            coursesLoaded = false;
        }

        final List<TaskSummary> tasks = taskListMapper.toSortedSummaries(
                taskDataAccessObject.getAllTasks(), LocalDate.now(clock));
        presenter.prepareSuccessView(new ViewTasksOutputData(tasks, courses, coursesLoaded));
    }

    private static List<CourseChoice> toSortedChoices(List<Course> courses) {
        final List<CourseChoice> choices = new ArrayList<>();
        for (Course course : courses) {
            choices.add(new CourseChoice(course.getId(), course.getCode()));
        }
        choices.sort(BY_CODE);
        return choices;
    }
}
