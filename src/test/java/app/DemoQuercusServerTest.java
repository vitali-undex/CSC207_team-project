package app;

import data_access.CanvasAccountDataAccessObject;
import data_access.CanvasAnnouncementsDataAccessObject;
import data_access.CanvasApiDataAccessObject;
import data_access.CanvasConnectionManager;
import data_access.CanvasGradeDataAccessObject;
import entity.Announcement;
import entity.Assignment;
import entity.AssignmentGroup;
import entity.Gradebook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.connect_quercus.ConnectQuercusOutputData;
import use_case.view_deadlines_calendar.CalendarSnapshot;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the app's real Canvas data access classes against the demo's stand-in Quercus. */
class DemoQuercusServerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T17:00:00Z");

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final CanvasConnectionManager connection = new CanvasConnectionManager();
    private DemoQuercusServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = DemoQuercusServer.start(0, Clock.fixed(NOW, ZoneId.of("America/Toronto")));
    }

    @AfterEach
    void stopServer() {
        server.close();
    }

    @Test
    void connectsAsTheDemoStudentWithThreeMadeUpCourses() throws IOException {
        ConnectQuercusOutputData account = connect();

        assertEquals("demo-student", account.getUserId());
        assertEquals("Demo Student", account.getStudentName());
        assertEquals(List.of("DEMO101", "DEMO205", "DEMO310"),
                account.getCourses().stream().map(course -> course.getCode()).collect(Collectors.toList()));
    }

    @Test
    void servesDeadlinesAroundTodayForTheCalendar() throws IOException {
        connect();
        CalendarSnapshot snapshot = new CanvasApiDataAccessObject(connection,
                Clock.fixed(NOW, ZoneId.of("America/Toronto"))).loadAssignments();

        assertEquals(3, snapshot.getCourses().size());
        assertEquals(30, snapshot.getAssignments().size());
        long upcoming = snapshot.getAssignments().stream()
                .map(Assignment::getDueAt).filter(due -> due.isAfter(NOW)).count();
        assertEquals(11, upcoming);
    }

    @Test
    void servesMarksForTheGradeCalculator() throws IOException {
        connect();
        Gradebook gradebook = new CanvasGradeDataAccessObject(connection).getGradebook("101");

        assertEquals("DEMO101 · Introduction to Demo Studies", gradebook.getCourseName());
        assertEquals(List.of("Quizzes", "Assignments", "Midterm", "Final exam"),
                gradebook.getGroups().stream().map(AssignmentGroup::getName).collect(Collectors.toList()));
        AssignmentGroup quizzes = gradebook.getGroups().get(0);
        assertEquals(4, quizzes.getGradedCount());
        assertEquals(8.0, quizzes.getAssignments().get(0).getPointsEarned());
    }

    @Test
    void servesOneAnnouncementPerCourse() throws IOException {
        connect();
        List<Announcement> announcements =
                new CanvasAnnouncementsDataAccessObject(connection).loadAnnouncements();

        assertEquals(3, announcements.size());
        assertTrue(announcements.stream()
                .anyMatch(item -> item.getMessage().contains("<strong>online</strong>")));
    }

    @Test
    void refusesRequestsWithoutATokenAndUnknownPaths() throws Exception {
        assertEquals(401, get("/api/v1/users/self", null));
        assertEquals(404, get("/api/v1/nothing-here", "demo"));
        assertEquals(404, get("/api/v1/courses/999/assignments", "demo"));
    }

    private ConnectQuercusOutputData connect() throws IOException {
        return new CanvasAccountDataAccessObject(client, connection)
                .connect(server.getAddress(), "demo");
    }

    private int get(String path, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(server.getAddress() + path));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
