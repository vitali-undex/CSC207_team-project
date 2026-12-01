package test_support;

import data_access.JsonCalendarDataAccessObject;
import data_access.JsonGradingSchemeDataAccessObject;
import interface_adapter.calculate_grade.GradeCalculatorPresenter;
import interface_adapter.calculate_grade.GradeCalculatorViewModel;
import interface_adapter.connect_quercus.ConnectQuercusViewModel;
import interface_adapter.read_announcements.AnnouncementsViewModel;
import interface_adapter.read_announcements.ReadAnnouncementsPresenter;
import interface_adapter.view_deadlines_calendar.CalendarViewModel;
import interface_adapter.view_deadlines_calendar.ViewDeadlinesCalendarPresenter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.calculate_grade.CalculateGradeInputData;
import use_case.calculate_grade.CalculateGradeInteractor;
import use_case.calculate_grade.GroupWeightInput;
import use_case.connect_quercus.ConnectQuercusInputData;
import use_case.connect_quercus.ConnectQuercusInteractor;
import use_case.connect_quercus.ConnectQuercusOutputBoundary;
import use_case.connect_quercus.ConnectQuercusOutputData;
import use_case.read_announcements.ReadAnnouncementsInputData;
import use_case.read_announcements.ReadAnnouncementsInteractor;
import use_case.read_announcements.ReadAnnouncementsOutputBoundary;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarInputData;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarInteractor;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarOutputBoundary;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntheticStudentEndToEndTest {
    @TempDir
    Path folder;

    @Test
    void oneSyntheticStudentFlowsThroughConnectAndFeatureUseCases() {
        final Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
        final SyntheticStudentFixture fixture = new SyntheticStudentFixture(clock);

        final ConnectQuercusViewModel connectViewModel = new ConnectQuercusViewModel();
        final ConnectQuercusOutputBoundary connectPresenter = new ConnectQuercusOutputBoundary() {
            @Override
            public void prepareSuccessView(ConnectQuercusOutputData outputData) {
                connectViewModel.showConnected(outputData);
            }

            @Override
            public void prepareFailView(String errorMessage) {
                connectViewModel.showFailure(errorMessage);
            }
        };
        new ConnectQuercusInteractor(fixture, connectPresenter).execute(
                new ConnectQuercusInputData("fixture://quercus", "synthetic-token"));
        assertTrue(connectViewModel.isConnected());
        assertEquals(fixture.getStudentName(), connectViewModel.getStudentName());
        assertEquals(2, connectViewModel.getCourses().size());

        final CalendarViewModel calendarViewModel =
                new CalendarViewModel(LocalDate.of(2026, 12, 1));
        final ViewDeadlinesCalendarOutputBoundary calendarPresenter =
                new ViewDeadlinesCalendarPresenter(calendarViewModel, Runnable::run);
        new ViewDeadlinesCalendarInteractor(fixture,
                new JsonCalendarDataAccessObject(folder.resolve("calendar.json")),
                calendarPresenter).execute(new ViewDeadlinesCalendarInputData(
                YearMonth.of(2026, 12), ZoneId.of("America/Toronto")));
        assertEquals("Project Proposal",
                calendarViewModel.getDeadlines(LocalDate.of(2026, 12, 5)).get(0).getTitle());
        assertTrue(calendarViewModel.getStatus().contains("Synced"));

        final GradeCalculatorViewModel gradeViewModel = new GradeCalculatorViewModel();
        final GradeCalculatorPresenter gradePresenter = new GradeCalculatorPresenter(gradeViewModel);
        final CalculateGradeInteractor gradeInteractor = new CalculateGradeInteractor(fixture,
                new JsonGradingSchemeDataAccessObject(folder.resolve("grades.json")),
                gradePresenter);
        gradeInteractor.loadCourses();
        assertEquals(2, gradeViewModel.getState().getCourses().size());
        gradeInteractor.loadCourse("course-207");
        assertEquals("Projects", gradeViewModel.getState().getRows().get(0).getName());
        gradeInteractor.execute(new CalculateGradeInputData("course-207", List.of(
                new GroupWeightInput("projects-207", 60.0, "points", 0, 0, false),
                new GroupWeightInput("quizzes-207", 40.0, "points", 0, 0, false))));
        assertEquals("83.5%", gradeViewModel.getState().getGradeText());
        assertTrue(gradeViewModel.getState().getErrorMessage().isEmpty());

        final AnnouncementsViewModel announcementsViewModel = new AnnouncementsViewModel();
        final ReadAnnouncementsOutputBoundary announcementsPresenter =
                new ReadAnnouncementsPresenter(announcementsViewModel);
        new ReadAnnouncementsInteractor(fixture, announcementsPresenter).execute(
                new ReadAnnouncementsInputData(Instant.parse("2026-11-29T00:00:00Z")));
        assertEquals(2, announcementsViewModel.getAnnouncements().size());
        assertEquals("Project checkpoint",
                announcementsViewModel.getAnnouncements().get(0).getTitle());
        assertTrue(announcementsViewModel.getAnnouncements().get(0).isUnread());
        assertNotNull(announcementsViewModel.getAnnouncements().get(1).getCourse());
    }

}