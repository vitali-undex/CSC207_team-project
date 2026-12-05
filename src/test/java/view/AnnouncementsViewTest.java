package view;

import interface_adapter.read_announcements.AnnouncementItem;
import interface_adapter.read_announcements.AnnouncementsViewModel;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnouncementsViewTest {
    @Test
    void rendersSafeFormattedAnnouncementContentAndConnectionHint() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AnnouncementsViewModel viewModel = new AnnouncementsViewModel();
            final AnnouncementsView view = new AnnouncementsView(null, viewModel);
            viewModel.setAnnouncements(List.of(new AnnouncementItem("CSC207", "<Exam>",
                    "<p>Read <strong>this</strong></p><script>window.alert('unsafe')</script>"
                            + "<img src=\"https://example.invalid/pixel.png\">",
                    Instant.parse("2026-12-01T12:00:00Z"), false)));

            final String rendered = view.getBodyPane().getText().toLowerCase();
            assertTrue(rendered.contains("<strong>this</strong>"));
            assertTrue(rendered.contains("&lt;exam&gt;"));
            assertFalse(rendered.contains("window.alert"));
            assertFalse(rendered.contains("<img"));
            assertEquals("Demo data — Connect Quercus to see announcements",
                    view.getConnectionHintLabel().getText());

            view.setConnected(true);
            assertEquals("Connected to Quercus", view.getConnectionHintLabel().getText());
        });
    }
}