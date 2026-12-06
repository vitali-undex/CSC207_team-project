package data_access;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.Gradebook;
import org.junit.jupiter.api.Test;
import use_case.calculate_grade.CourseOption;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasGradeDataAccessObjectTest {
    @Test
    void mapsPaginatedAssignmentGroupsAndScores() throws IOException {
        final AtomicReference<String> requestQuery = new AtomicReference<>();
        final HttpServer server = gradeServer(false, requestQuery);
        server.start();
        try {
            final CanvasGradeDataAccessObject dataAccess = gradeDataAccess(server);
            final List<CourseOption> courses = dataAccess.getCourses();
            assertEquals(1, courses.size());
            assertEquals("CSC207 · Software Design", courses.get(0).getName());

            final Gradebook gradebook = dataAccess.getGradebook("42");
            assertEquals("CSC207 · Software Design", gradebook.getCourseName());
            assertEquals(2, gradebook.getGroups().size());
            assertEquals(2, gradebook.getGroups().get(0).getAssignments().size());
            assertTrue(gradebook.getGroups().get(0).getAssignments().get(0).isGraded());
            assertEquals(35.0, gradebook.getGroups().get(0).getAssignments().get(0)
                    .getPointsEarned());
            assertFalse(gradebook.getGroups().get(0).getAssignments().get(1).isGraded());
            assertEquals(1, gradebook.getGroups().get(1).getAssignments().size());
            assertTrue(requestQuery.get().contains("include%5B%5D=assignments"));
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMalformedGroupPayloadAndInactiveCourse() throws IOException {
        final HttpServer server = gradeServer(true, new AtomicReference<>());
        server.start();
        try {
            final CanvasGradeDataAccessObject dataAccess = gradeDataAccess(server);
            assertThrows(IOException.class, () -> dataAccess.getGradebook("42"));
            assertThrows(IOException.class, () -> dataAccess.getGradebook("999"));
        }
        finally {
            server.stop(0);
        }
    }

    private static CanvasGradeDataAccessObject gradeDataAccess(HttpServer server) {
        final CanvasConnectionManager manager = new CanvasConnectionManager();
        final CanvasHttpTransport transport = new CanvasHttpTransport(HttpClient.newHttpClient(),
                URI.create("http://127.0.0.1:" + server.getAddress().getPort()), "test-token");
        manager.activate(transport);
        return new CanvasGradeDataAccessObject(manager);
    }

    private static HttpServer gradeServer(boolean malformed, AtomicReference<String> requestQuery)
            throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                respond(exchange, 200,
                        "[{\"id\":42,\"name\":\"Software Design\","
                                + "\"course_code\":\"CSC207\"}]");
            }
            finally {
                exchange.close();
            }
        });
        server.createContext("/api/v1/courses/42/assignment_groups", exchange -> {
            try {
                requestQuery.set(exchange.getRequestURI().getRawQuery());
                if (malformed) {
                    respond(exchange, 200, "[{\"id\":1,\"name\":\"Homework\","
                            + "\"assignments\":{}}]");
                }
                else if (exchange.getRequestURI().getQuery().contains("page=2")) {
                    respond(exchange, 200, "[{\"id\":2,\"name\":\"Exam\","
                            + "\"assignments\":[{\"name\":\"Midterm\","
                            + "\"points_possible\":50,\"submission\":{\"score\":40}}]}]");
                }
                else {
                    exchange.getResponseHeaders().add("Link",
                            "</api/v1/courses/42/assignment_groups?include%5B%5D=assignments"
                                    + "&include%5B%5D=submission&per_page=100&page=2>; rel=next");
                    respond(exchange, 200, "[{\"id\":1,\"name\":\"Homework\","
                            + "\"assignments\":[{\"name\":\"Project\","
                            + "\"points_possible\":40,\"submission\":{\"score\":35}},"
                            + "{\"name\":\"Exam\",\"points_possible\":60,"
                            + "\"submission\":{\"score\":null}},{\"name\":\"Practice\","
                            + "\"points_possible\":null}]}]");
                }
            }
            finally {
                exchange.close();
            }
        });
        return server;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        final byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}