package data_access;

import com.sun.net.httpserver.HttpServer;
import entity.Course;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CanvasApiDataAccessObjectTest {
    @Test
    void rejectsPaginationOutsideCanvasOrigin() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                exchange.getResponseHeaders().add(
                        "Link", "<https://outside.example/courses>; rel=next");
                exchange.sendResponseHeaders(200, 2);
                exchange.getResponseBody().write(new byte[]{'[', ']'});
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            URI origin = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            CanvasApiDataAccessObject dao =
                    new CanvasApiDataAccessObject(HttpClient.newHttpClient(), origin, "test-token",
                        Clock.systemUTC());
            assertEquals("Invalid Canvas pagination link.", assertThrows(IOException.class,
                    dao::loadAssignments).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void getCoursesReadsActiveCoursesAndSkipsOnesClosedByDate() throws IOException {
        final AtomicReference<String> request = new AtomicReference<>();
        final HttpServer server = serve(200, "[{\"id\":1,\"name\":\"Software Design\","
                + "\"course_code\":\"CSC207H1\"},"
                + "{\"id\":9,\"access_restricted_by_date\":true},"
                + "{\"id\":2,\"name\":\"Linear Algebra\",\"course_code\":\"\"}]", request);
        try {
            final List<Course> courses = dao(server).getCourses();

            assertEquals(2, courses.size());
            assertEquals("1", courses.get(0).getId());
            assertEquals("CSC207H1", courses.get(0).getCode());
            assertEquals("Software Design", courses.get(0).getName());
            assertEquals("Linear Algebra", courses.get(1).getCode());
            assertEquals("/api/v1/courses?enrollment_state=active&per_page=100", request.get());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void getCoursesFailsWhenTheTokenIsRejected() throws IOException {
        final HttpServer server = serve(401, "{\"errors\":[]}", new AtomicReference<>());
        try {
            assertEquals("Canvas returned HTTP 401.",
                    assertThrows(IOException.class, dao(server)::getCourses).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void getCoursesFailsOnAResponseThatIsNotAList() throws IOException {
        final HttpServer server = serve(200, "{\"id\":1}", new AtomicReference<>());
        try {
            assertEquals("Invalid Canvas response.",
                    assertThrows(IOException.class, dao(server)::getCourses).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    private static HttpServer serve(int status, String json, AtomicReference<String> request)
            throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                request.set(exchange.getRequestURI().toString());
                final byte[] body = json.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        return server;
    }

    private static CanvasApiDataAccessObject dao(HttpServer server) {
        final URI origin = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        return new CanvasApiDataAccessObject(HttpClient.newHttpClient(), origin, "test-token",
                Clock.systemUTC());
    }
}
