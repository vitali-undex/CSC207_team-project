package data_access;

import com.google.gson.JsonObject;
import entity.Announcement;
import entity.Course;
import use_case.read_announcements.ReadAnnouncementsDataAccessInterface;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Loads announcements for each active course through the shared account transport. */
public final class CanvasAnnouncementsDataAccessObject
        implements ReadAnnouncementsDataAccessInterface {
    private final CanvasConnectionManager connectionManager;

    /** Creates the announcement adapter for the active Canvas session. */
    public CanvasAnnouncementsDataAccessObject(CanvasConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public List<Announcement> loadAnnouncements() throws IOException {
        final CanvasHttpTransport transport = connectionManager.getActiveTransport();
        final List<Announcement> announcements = new ArrayList<>();
        for (Course course : CanvasCourseMapper.loadActiveCourses(transport)) {
            final String context = URLEncoder.encode("course_" + course.getId(),
                    StandardCharsets.UTF_8);
            final String path = "/api/v1/announcements?context_codes%5B%5D="
                    + context + "&per_page=100";
            for (JsonObject announcement : transport.getPagedJson(path)) {
                announcements.add(mapAnnouncement(announcement, course));
            }
        }
        return List.copyOf(announcements);
    }

    private static Announcement mapAnnouncement(JsonObject json, Course course) throws IOException {
        final String id = CanvasJson.requiredText(json, "id");
        final String title = CanvasJson.requiredText(json, "title");
        final String message = CanvasJson.optionalText(json, "message");
        final String postedAt = CanvasJson.requiredText(json, "posted_at");
        try {
            return new Announcement(id, course.getCode(), title,
                    message == null ? "" : message, Instant.parse(postedAt), false);
        }
        catch (DateTimeParseException exception) {
            throw new IOException("Invalid Canvas announcement date.", exception);
        }
    }
}