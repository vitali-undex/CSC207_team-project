package app;

import interface_adapter.tasks.TaskCalendarViewModel;
import interface_adapter.view_deadlines_calendar.CalendarViewModel;
import interface_adapter.view_deadlines_calendar.ViewDeadlinesCalendarController;
import interface_adapter.view_deadlines_calendar.ViewDeadlinesCalendarPresenter;
import use_case.view_deadlines_calendar.CalendarAssignmentDataAccessInterface;
import use_case.view_deadlines_calendar.CalendarCacheDataAccessInterface;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarInteractor;
import view.CalendarView;

import javax.swing.SwingUtilities;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Composes the calendar for either a standalone window or a tab in the main app.
 * In the main app, the calendar also shows the student's own tasks.
 */
public final class CalendarAppBuilder {
    /** Builds a browsable calendar before a Quercus account is connected. */
    public CalendarView buildPreview(Clock clock) {
        return buildPreview(clock, new TaskCalendarViewModel());
    }

    /**
     * Builds a browsable calendar before a Quercus account is connected. It
     * already shows the student's tasks, since tasks don't need Quercus.
     *
     * @param clock gives today's date
     * @param tasks the student's tasks, by due date
     * @return the calendar
     */
    public CalendarView buildPreview(Clock clock, TaskCalendarViewModel tasks) {
        final CalendarViewModel viewModel = new CalendarViewModel(LocalDate.now(clock));
        final ViewDeadlinesCalendarController controller =
                new ViewDeadlinesCalendarController(input -> {}, viewModel, clock.getZone());
        return new CalendarView(viewModel, tasks, controller, clock, false);
    }

    /** Builds a connected calendar using the supplied online source and cache. */
    public CalendarView build(CalendarAssignmentDataAccessInterface online,
                              CalendarCacheDataAccessInterface cache, Clock clock) {
        return build(online, cache, clock, new TaskCalendarViewModel());
    }

    /**
     * Builds a connected calendar using the supplied online source and cache,
     * showing the student's tasks next to the deadlines.
     *
     * @param online the connected Quercus account
     * @param cache  where the last loaded deadlines are saved
     * @param clock  gives today's date
     * @param tasks  the student's tasks, by due date
     * @return the calendar
     */
    public CalendarView build(CalendarAssignmentDataAccessInterface online,
                              CalendarCacheDataAccessInterface cache, Clock clock,
                              TaskCalendarViewModel tasks) {
        final CalendarViewModel viewModel = new CalendarViewModel(LocalDate.now(clock));
        final ViewDeadlinesCalendarPresenter presenter =
                new ViewDeadlinesCalendarPresenter(viewModel, SwingUtilities::invokeLater);
        final ViewDeadlinesCalendarInteractor interactor =
                new ViewDeadlinesCalendarInteractor(online, cache, presenter);
        final ViewDeadlinesCalendarController controller =
                new ViewDeadlinesCalendarController(interactor, viewModel, clock.getZone());
        return new CalendarView(viewModel, tasks, controller, clock, true);
    }
}
