package data_access;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import use_case.connect_quercus.ConnectQuercusOutputData;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasAccountDataAccessObjectTest {
    @Test
    void loadsProfileAndActiveCoursesBeforeActivatingConnection() throws IOException {
        final HttpServer server = accountServer(200,
                "[{\"id\":42,\"name\":\"CSC 207\",\"course_code\":\"CSC207\"}]");
        server.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            final ConnectQuercusOutputData account = dao(manager).connect(origin(server), "token");
            assertEquals("7", account.getUserId());
            assertEquals("Ada Lovelace", account.getStudentName());
            assertEquals(1, account.getCourses().size());
            assertEquals("42", account.getCourses().get(0).getId());
            assertEquals("CSC207", account.getCourses().get(0).getCode());
            assertTrue(manager.isConnected());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void skipsCoursesWithoutNamesAndKeepsNamedCourses() throws IOException {
        final HttpServer server = accountServer(200,
                "[{\"id\":41,\"course_code\":\"CLOSED\"},"
                        + "{\"id\":42,\"name\":\"Software Design\","
                        + "\"course_code\":\"CSC207\"}]");
        server.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            final ConnectQuercusOutputData account = dao(manager).connect(origin(server), "token");
            assertEquals(1, account.getCourses().size());
            assertEquals("42", account.getCourses().get(0).getId());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void acceptsAnAccountWithNoActiveCourses() throws IOException {
        final HttpServer server = accountServer(200, "[]");
        server.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            final ConnectQuercusOutputData account = dao(manager).connect(origin(server), "token");
            assertTrue(account.getCourses().isEmpty());
            assertTrue(manager.isConnected());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void failedReconnectDoesNotReplacePreviouslyActiveTransport() throws IOException {
        final HttpServer workingServer = accountServer(200, "[]");
        final HttpServer rejectedServer = accountServer(401, "{\"errors\":[]}");
        workingServer.start();
        rejectedServer.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            final CanvasAccountDataAccessObject dataAccess = dao(manager);
            dataAccess.connect(origin(workingServer), "first-token");
            final CanvasHttpTransport previous = manager.getActiveTransport();
            assertThrows(IOException.class,
                    () -> dataAccess.connect(origin(rejectedServer), "bad-token"));
            assertSame(previous, manager.getActiveTransport());
        }
        finally {
            workingServer.stop(0);
            rejectedServer.stop(0);
        }
    }

    @Test
    void malformedAccountResponseDoesNotActivateConnection() throws IOException {
        final HttpServer server = accountServer(200, "[]");
        server.removeContext("/api/v1/users/self");
        server.createContext("/api/v1/users/self", exchange -> {
            try {
                respond(exchange, 200, "{\"name\":\"No id\"}");
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            final CanvasConnectionManager manager = new CanvasConnectionManager();
            assertThrows(IOException.class, () -> dao(manager).connect(origin(server), "token"));
            assertFalse(manager.isConnected());
        }
        finally {
            server.stop(0);
        }
    }

    private static CanvasAccountDataAccessObject dao(CanvasConnectionManager manager) {
        final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new CanvasAccountDataAccessObject(client, manager);
    }

    private static HttpServer accountServer(int courseStatus, String coursesBody)
            throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/users/self", exchange -> {
            try {
                respond(exchange, 200, "{\"id\":7,\"name\":\"Ada Lovelace\"}");
            }
            finally {
                exchange.close();
            }
        });
        server.createContext("/api/v1/courses", exchange -> {
            try {
                respond(exchange, courseStatus, coursesBody);
            }
            finally {
                exchange.close();
            }
        });
        return server;
    }

    private static String origin(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort()).toString();
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        final byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}