package use_case.view_tasks;

import data_access.InMemoryTaskDataAccessObject;
import entity.Course;
import entity.Task;
import org.junit.jupiter.api.Test;
import use_case.tasks.TaskSummary;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link ViewTasksInteractor}. */
public class ViewTasksInteractorTest {
    /** Every test runs on the fixed date: Monday, November 16, 2026. */
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 16);
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneOffset.UTC);
    private static final TaskCourseDataAccessInterface NO_COURSES = () -> List.of();

    private final RecordingPresenter presenter = new RecordingPresenter();
    private final InMemoryTaskDataAccessObject taskDataAccessObject =
            new InMemoryTaskDataAccessObject();

    @Test
    void noSavedTasksOrCoursesGivesEmptyLists() {
        new ViewTasksInteractor(taskDataAccessObject, NO_COURSES, presenter, FIXED_CLOCK)
                .execute();

        assertTrue(presenter.outputData.getTasks().isEmpty());
        assertTrue(presenter.outputData.getCourses().isEmpty());
        assertTrue(presenter.outputData.areCoursesLoaded());
        assertEquals(1, presenter.calls);
    }

    @Test
    void savedTasksAreShownSortedWithOverdueMarked() {
        taskDataAccessObject.save(new Task("undated", "Someday", null, null, false));
        taskDataAccessObject.save(new Task("soon", "Soon", "c1", TODAY.plusDays(2), false));
        taskDataAccessObject.save(new Task("late", "Late", null, TODAY.minusDays(1), false));
        taskDataAccessObject.save(new Task("done", "Done late", null, TODAY.minusDays(3), true));

        new ViewTasksInteractor(taskDataAccessObject, NO_COURSES, presenter, FIXED_CLOCK)
                .execute();

        List<TaskSummary> shown = presenter.outputData.getTasks();
        assertEquals(4, shown.size());
        assertEquals("done", shown.get(0).getId());
        assertFalse(shown.get(0).isOverdue());
        assertEquals("late", shown.get(1).getId());
        assertTrue(shown.get(1).isOverdue());
        assertEquals("soon", shown.get(2).getId());
        assertEquals("c1", shown.get(2).getCourseId());
        assertEquals("undated", shown.get(3).getId());
    }

    @Test
    void quercusCoursesAreOfferedSortedByCode() {
        TaskCourseDataAccessInterface quercus = () -> List.of(
                new Course("2", "MAT237Y1", "Multivariable Calculus"),
                new Course("1", "csc207H1", "Software Design"),
                new Course("3", "STA238H1", "Probability, Statistics and Data Analysis II"));

        new ViewTasksInteractor(taskDataAccessObject, quercus, presenter, FIXED_CLOCK).execute();

        List<CourseChoice> courses = presenter.outputData.getCourses();
        assertEquals(3, courses.size());
        assertEquals("1", courses.get(0).getId());
        assertEquals("csc207H1", courses.get(0).getCode());
        assertEquals("MAT237Y1", courses.get(1).getCode());
        assertEquals("STA238H1", courses.get(2).getCode());
        assertTrue(presenter.outputData.areCoursesLoaded());
    }

    @Test
    void tasksStillShowWhenTheCoursesCantBeLoaded() {
        taskDataAccessObject.save(new Task("t1", "Read chapter 3", "c1", TODAY, false));
        TaskCourseDataAccessInterface offline = () -> {
            throw new IOException("Quercus can't be reached");
        };

        new ViewTasksInteractor(taskDataAccessObject, offline, presenter, FIXED_CLOCK).execute();

        assertEquals(1, presenter.outputData.getTasks().size());
        assertTrue(presenter.outputData.getCourses().isEmpty());
        assertFalse(presenter.outputData.areCoursesLoaded());
        assertEquals(1, presenter.calls);
    }

    /** Records what the interactor sent, so the tests can check it. */
    private static class RecordingPresenter implements ViewTasksOutputBoundary {
        private ViewTasksOutputData outputData;
        private int calls;

        @Override
        public void prepareSuccessView(ViewTasksOutputData data) {
            assertNotNull(data);
            outputData = data;
            calls++;
        }
    }
}
