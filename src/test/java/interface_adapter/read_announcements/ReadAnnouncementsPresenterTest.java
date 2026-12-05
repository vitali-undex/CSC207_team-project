package interface_adapter.read_announcements;

import org.junit.jupiter.api.Test;
import use_case.read_announcements.AnnouncementSummary;
import use_case.read_announcements.ReadAnnouncementsOutputData;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadAnnouncementsPresenterTest {

    @Test
    void copiesEachAnnouncementIntoTheViewModelOnTheUiExecutor() {
        AnnouncementsViewModel viewModel = new AnnouncementsViewModel();
        Queue<Runnable> ui = new ArrayDeque<>();
        ReadAnnouncementsPresenter presenter = new ReadAnnouncementsPresenter(viewModel, ui::add);
        Instant posted = Instant.parse("2026-12-01T15:00:00Z");

        presenter.prepareSuccessView(new ReadAnnouncementsOutputData(List.of(
                new AnnouncementSummary("DEMO101", "Room change", "<p>Now in BA1130</p>", posted, true))));
        assertTrue(viewModel.getAnnouncements().isEmpty());
        ui.remove().run();

        AnnouncementItem item = viewModel.getAnnouncements().get(0);
        assertEquals("DEMO101", item.getCourse());
        assertEquals("Room change", item.getTitle());
        assertEquals("<p>Now in BA1130</p>", item.getMessage());
        assertEquals(posted, item.getPostedAt());
        assertTrue(item.isUnread());
        assertEquals("", viewModel.getError());
    }

    @Test
    void showsTheFailureMessage() {
        AnnouncementsViewModel viewModel = new AnnouncementsViewModel();
        new ReadAnnouncementsPresenter(viewModel).prepareFailView("Could not load announcements.");
        assertEquals("Could not load announcements.", viewModel.getError());
    }
}
