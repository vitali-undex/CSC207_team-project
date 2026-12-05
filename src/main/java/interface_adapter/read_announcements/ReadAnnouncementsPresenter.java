package interface_adapter.read_announcements;

import use_case.read_announcements.AnnouncementSummary;
import use_case.read_announcements.ReadAnnouncementsOutputBoundary;
import use_case.read_announcements.ReadAnnouncementsOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/** Passes use case results to the view model. */
public final class ReadAnnouncementsPresenter implements ReadAnnouncementsOutputBoundary {
    private final AnnouncementsViewModel viewModel;
    private final Executor uiExecutor;

    /** Creates a presenter that updates the given view model. */
    public ReadAnnouncementsPresenter(final AnnouncementsViewModel viewModel) {
        this(viewModel, Runnable::run);
    }

    /** Creates a presenter that applies updates through the supplied executor. */
    public ReadAnnouncementsPresenter(final AnnouncementsViewModel viewModel,
                                      final Executor uiExecutor) {
        this.viewModel = viewModel;
        this.uiExecutor = uiExecutor;
    }

    @Override
    public void prepareSuccessView(final ReadAnnouncementsOutputData outputData) {
        final List<AnnouncementItem> items = new ArrayList<>();
        for (final AnnouncementSummary summary : outputData.getAnnouncements()) {
            items.add(new AnnouncementItem(summary.getCourse(), summary.getTitle(),
                    summary.getMessage(), summary.getPostedAt(), summary.isUnread()));
        }
        uiExecutor.execute(() -> viewModel.setAnnouncements(items));
    }

    @Override
    public void prepareFailView(final String message) {
        uiExecutor.execute(() -> viewModel.setError(message));
    }
}
