package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.Assignment;
import entity.Course;
import use_case.view_deadlines_calendar.CalendarAssignmentDataAccessInterface;
import use_case.view_deadlines_calendar.CalendarSnapshot;
import use_case.view_tasks.TaskCourseDataAccessInterface;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Reads assignments for all active courses of one Canvas account. */
public final class CanvasApiDataAccessObject implements CalendarAssignmentDataAccessInterface,
        TaskCourseDataAccessInterface {
    private final CanvasConnectionManager connectionManager;
    private final CanvasHttpTransport fixedTransport;
    private final Clock clock;

    /** Creates a standalone Canvas assignment source for the supplied server and token. */
    public CanvasApiDataAccessObject(HttpClient client, URI origin, String token, Clock clock) {
        this.connectionManager = null;
        this.fixedTransport = new CanvasHttpTransport(client, origin, token);
        this.clock = clock;
    }

    /** Creates a calendar source that reads the currently active app connection. */
    public CanvasApiDataAccessObject(CanvasConnectionManager connectionManager, Clock clock) {
        this.connectionManager = connectionManager;
        this.fixedTransport = null;
        this.clock = clock;
    }

    @Override
    public CalendarSnapshot loadAssignments() throws IOException {
        final List<Course> courses = new ArrayList<>();
        final List<Assignment> assignments = new ArrayList<>();
        try {
            final CanvasHttpTransport transport = connectionManager == null
                    ? fixedTransport : connectionManager.getActiveTransport();
            for (Course course : CanvasCourseMapper.loadActiveCourses(transport)) {
                final String id = course.getId();
                courses.add(course);

                final String path =
                        "/api/v1/courses/" + URLEncoder.encode(id, StandardCharsets.UTF_8)
                        + "/assignments?override_assignment_dates=true&per_page=100";
                for (JsonObject assignment : transport.getPagedJson(path)) {
                    final String due = CanvasJson.optionalText(assignment, "due_at");
                    final JsonElement points = assignment.get("points_possible");
                    assignments.add(new Assignment(CanvasJson.requiredText(assignment, "id"), id,
                            CanvasJson.requiredText(assignment, "name"), due == null ? null
                                : Instant.parse(due), points == null || points.isJsonNull() ? null
                                : points.getAsBigDecimal()));
                }
            }
        }
        catch (IllegalStateException | UnsupportedOperationException | DateTimeParseException
                | NumberFormatException exception) {
            throw new IOException("Invalid Canvas response.", exception);
        }
        return new CalendarSnapshot(courses, assignments, clock.instant());
    }

    /**
     * Returns the student's active courses for the task course menu (use case 5).
     *
     * @return the courses, skipping ones Canvas lists without a name
     * @throws IOException if Quercus can't be reached or answers badly
     */
    @Override
    public List<Course> getCourses() throws IOException {
        try {
            final CanvasHttpTransport transport = connectionManager == null
                    ? fixedTransport : connectionManager.getActiveTransport();
            return CanvasCourseMapper.loadActiveCourses(transport);
        }
        catch (IllegalStateException | UnsupportedOperationException exception) {
            throw new IOException("Invalid Canvas response.", exception);
        }
    }
}
