package data_access;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.Announcement;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasAnnouncementsDataAccessObjectTest {
    @Test
    void mapsAnnouncementsForActiveCoursesAndFollowsPages() throws IOException {
        final HttpServer server = announcementServer(false);
        server.start();
        try {
            final List<Announcement> announcements = announcementDataAccess(server)
                    .loadAnnouncements();
            assertEquals(2, announcements.size());
            assertEquals("CSC207", announcements.get(0).getCourseCode());
            assertEquals("Project update", announcements.get(0).getTitle());
            assertEquals("First page", announcements.get(0).getMessage());
            assertEquals(Instant.parse("2026-11-30T12:00:00Z"),
                    announcements.get(0).getPostedAt());
            assertEquals("Exam reminder", announcements.get(1).getTitle());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMalformedAnnouncementDate() throws IOException {
        final HttpServer server = announcementServer(true);
        server.start();
        try {
            assertThrows(IOException.class,
                    () -> announcementDataAccess(server).loadAnnouncements());
        }
        finally {
            server.stop(0);
        }
    }

    private static CanvasAnnouncementsDataAccessObject announcementDataAccess(HttpServer server) {
        final CanvasConnectionManager manager = new CanvasConnectionManager();
        manager.activate(new CanvasHttpTransport(HttpClient.newHttpClient(),
                URI.create("http://127.0.0.1:" + server.getAddress().getPort()), "test-token"));
        return new CanvasAnnouncementsDataAccessObject(manager);
    }

    private static HttpServer announcementServer(boolean malformed) throws IOException {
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
        server.createContext("/api/v1/announcements", exchange -> {
            try {
                assertTrue(exchange.getRequestURI().getRawQuery()
                        .contains("context_codes%5B%5D=course_42"));
                if (malformed) {
                    respond(exchange, 200, "[{\"id\":1,\"title\":\"Missing date\","
                            + "\"message\":\"body\",\"posted_at\":\"not-a-date\"}]");
                }
                else if (exchange.getRequestURI().getQuery().contains("page=2")) {
                    respond(exchange, 200, "[{\"id\":2,\"title\":\"Exam reminder\","
                            + "\"message\":\"Second page\","
                            + "\"posted_at\":\"2026-11-29T12:00:00Z\"}]");
                }
                else {
                    exchange.getResponseHeaders().add("Link",
                            "</api/v1/announcements?context_codes%5B%5D=course_42"
                                    + "&per_page=100&page=2>; rel=next");
                    respond(exchange, 200, "[{\"id\":1,\"title\":\"Project update\","
                            + "\"message\":\"First page\","
                            + "\"posted_at\":\"2026-11-30T12:00:00Z\"}]");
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