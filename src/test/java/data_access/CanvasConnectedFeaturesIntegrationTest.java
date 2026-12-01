package data_access;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.Gradebook;
import org.junit.jupiter.api.Test;
import use_case.connect_quercus.ConnectQuercusOutputData;
import use_case.view_deadlines_calendar.CalendarSnapshot;
import use_case.calculate_grade.CourseOption;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CanvasConnectedFeaturesIntegrationTest {
    @Test
    void validatedAccountLoadsCalendarGradesAndAnnouncementsFromOneSession() throws IOException {
        final HttpServer server = canvasServer();
        server.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            final HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
            final String origin = "http://127.0.0.1:" + server.getAddress().getPort();
            final ConnectQuercusOutputData account =
                    new CanvasAccountDataAccessObject(client, manager).connect(origin, "test-token");
            assertEquals("Ada Lovelace", account.getStudentName());
            assertEquals("42", account.getCourses().get(0).getId());

            final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"),
                    ZoneOffset.UTC);
            final CalendarSnapshot calendar =
                    new CanvasApiDataAccessObject(manager, clock).loadAssignments();
            assertEquals("Lab report", calendar.getAssignments().get(0).getName());
            assertEquals(Instant.parse("2026-12-01T18:00:00Z"),
                    calendar.getAssignments().get(0).getDueAt());

            final CanvasGradeDataAccessObject gradeDataAccess =
                    new CanvasGradeDataAccessObject(manager);
            final List<CourseOption> courses = gradeDataAccess.getCourses();
            assertEquals("CSC207 · Software Design", courses.get(0).getName());
            final Gradebook gradebook = gradeDataAccess.getGradebook("42");
            assertEquals("Project", gradebook.getGroups().get(0).getAssignments().get(0).getName());
            assertEquals(18.0, gradebook.getGroups().get(0).getAssignments().get(0)
                    .getPointsEarned());

            final List<entity.Announcement> announcements =
                    new CanvasAnnouncementsDataAccessObject(manager).loadAnnouncements();
            assertEquals("CSC207", announcements.get(0).getCourseCode());
            assertEquals("Room change", announcements.get(0).getTitle());
        }
        finally {
            server.stop(0);
        }
    }

    private static HttpServer canvasServer() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/users/self", exchange -> respondAndClose(exchange, 200,
                "{\"id\":7,\"name\":\"Ada Lovelace\"}"));
        server.createContext("/api/v1/courses/42/assignments", exchange ->
                respondAndClose(exchange, 200, "[{\"id\":91,\"name\":\"Lab report\","
                        + "\"due_at\":\"2026-12-01T18:00:00Z\",\"points_possible\":20}]"));
        server.createContext("/api/v1/courses/42/assignment_groups", exchange ->
                respondAndClose(exchange, 200, "[{\"id\":5,\"name\":\"Projects\","
                        + "\"assignments\":[{\"name\":\"Project\","
                        + "\"points_possible\":20,\"submission\":{\"score\":18}}]}]"));
        server.createContext("/api/v1/announcements", exchange ->
                respondAndClose(exchange, 200, "[{\"id\":13,\"title\":\"Room change\","
                        + "\"message\":\"Lecture is in room 101\","
                        + "\"posted_at\":\"2026-11-30T10:00:00Z\"}]"));
        server.createContext("/api/v1/courses", exchange -> respondAndClose(exchange, 200,
                "[{\"id\":42,\"name\":\"Software Design\","
                        + "\"course_code\":\"CSC207\"}]"));
        return server;
    }

    private static void respondAndClose(HttpExchange exchange, int status, String body)
            throws IOException {
        try {
            final byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
        finally {
            exchange.close();
        }
    }
}