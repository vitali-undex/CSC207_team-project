package interface_adapter.view_deadlines_calendar;

import use_case.view_deadlines_calendar.DeadlineSummary;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarOutputBoundary;
import use_case.view_deadlines_calendar.ViewDeadlinesCalendarOutputData;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/** Formats calendar results and delivers them to the view model. */
public final class ViewDeadlinesCalendarPresenter implements ViewDeadlinesCalendarOutputBoundary {
    private static final DateTimeFormatter SYNC_TIME =
            DateTimeFormatter.ofPattern("MMM d, uuuu 'at' h:mm a z");

    private final CalendarViewModel viewModel;
    private final Executor uiExecutor;

    /** Creates a presenter that posts view model updates through the UI executor. */
    public ViewDeadlinesCalendarPresenter(CalendarViewModel viewModel, Executor uiExecutor) {
        this.viewModel = viewModel;
        this.uiExecutor = uiExecutor;
    }

    @Override
    public void prepareSuccessView(ViewDeadlinesCalendarOutputData outputData) {
        final String syncTime = SYNC_TIME.format(outputData.getSyncedAt());
        final String sourceMessage;
        switch (outputData.getSource()) {
            case CACHED:
                sourceMessage = "Showing saved deadlines · Last synced " + syncTime;
                break;
            case LIVE_WITHOUT_BACKUP:
                sourceMessage = "Synced " + syncTime + " · Could not save for offline use";
                break;
            default:
                sourceMessage = "Synced " + syncTime;
                break;
        }
        final String message = outputData.getDeadlines().isEmpty()
                ? "No deadlines this month · " + sourceMessage : sourceMessage;
        final Map<LocalDate, List<CalendarDeadline>> deadlines = toCalendarDeadlines(outputData);
        uiExecutor.execute(() -> viewModel.showMonth(outputData.getMonth(), deadlines, message));
    }

    private static Map<LocalDate, List<CalendarDeadline>> toCalendarDeadlines(
            ViewDeadlinesCalendarOutputData outputData) {
        final Map<LocalDate, List<CalendarDeadline>> deadlines = new HashMap<>();
        for (Map.Entry<LocalDate, List<DeadlineSummary>> day
                : outputData.getDeadlines().entrySet()) {
            final List<CalendarDeadline> items = new ArrayList<>();
            for (DeadlineSummary deadline : day.getValue()) {
                items.add(new CalendarDeadline(deadline.getCourse(), deadline.getTitle(),
                        deadline.getDueAt(), deadline.getPointsPossible()));
            }
            deadlines.put(day.getKey(), List.copyOf(items));
        }
        return Map.copyOf(deadlines);
    }

    @Override
    public void prepareFailView(YearMonth month, String message) {
        uiExecutor.execute(() -> viewModel.showMonth(month, Map.of(), message));
    }
}
