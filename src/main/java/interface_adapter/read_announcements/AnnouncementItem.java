package interface_adapter.read_announcements;

import java.time.Instant;

/**
 * One announcement as the announcements view shows it. The presenter makes these
 * from the use case's output data, so the view depends only on this layer.
 */
public final class AnnouncementItem {
    private final String course;
    private final String title;
    private final String message;
    private final Instant postedAt;
    private final boolean unread;

    /** Creates the display item for a single announcement. */
    public AnnouncementItem(final String course, final String title, final String message,
                            final Instant postedAt, final boolean unread) {
        this.course = course;
        this.title = title;
        this.message = message;
        this.postedAt = postedAt;
        this.unread = unread;
    }

    public String getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public Instant getPostedAt() {
        return postedAt;
    }

    public boolean isUnread() {
        return unread;
    }
}
