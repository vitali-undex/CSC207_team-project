package data_access;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CanvasHttpTransportTest {
    @Test
    void sendsBearerTokenAndFollowsSameOriginPages() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                assertEquals("Bearer test-token",
                        exchange.getRequestHeaders().getFirst("Authorization"));
                if (exchange.getRequestURI().getQuery().contains("page=2")) {
                    respond(exchange, 200, "[{\"id\":2}]");
                }
                else {
                    exchange.getResponseHeaders().add("Link",
                            "</api/v1/courses?page=2>; rel=next");
                    respond(exchange, 200, "[{\"id\":1}]");
                }
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            final CanvasHttpTransport transport = transport(server, "test-token");
            final List<JsonObject> result = transport.getPagedJson("/api/v1/courses?page=1");
            assertEquals(2, result.size());
            assertEquals("1", result.get(0).get("id").getAsString());
            assertEquals("2", result.get(1).get("id").getAsString());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsPaginationOutsideConfiguredOrigin() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                exchange.getResponseHeaders().add("Link",
                        "<https://outside.example/courses>; rel=next");
                respond(exchange, 200, "[]");
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            final CanvasHttpTransport transport = transport(server, "test-token");
            assertEquals("Invalid Canvas pagination link.", assertThrows(IOException.class,
                    () -> transport.getPagedJson("/api/v1/courses")).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsRepeatedPaginationPage() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/courses", exchange -> {
            try {
                exchange.getResponseHeaders().add("Link",
                        "</api/v1/courses>; rel=next");
                respond(exchange, 200, "[]");
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            final CanvasHttpTransport transport = transport(server, "test-token");
            assertEquals("Invalid Canvas pagination link.", assertThrows(IOException.class,
                    () -> transport.getPagedJson("/api/v1/courses")).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void reportsHttpAndMalformedJsonResponses() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/error", exchange -> {
            try {
                respond(exchange, 401, "{}");
            }
            finally {
                exchange.close();
            }
        });
        server.createContext("/api/v1/malformed", exchange -> {
            try {
                respond(exchange, 200, "{\"broken\":");
            }
            finally {
                exchange.close();
            }
        });
        server.start();
        try {
            final CanvasHttpTransport transport = transport(server, "test-token");
            assertEquals("Canvas returned HTTP 401.", assertThrows(IOException.class,
                    () -> transport.getJson("/api/v1/error")).getMessage());
            assertEquals("Invalid Canvas response.", assertThrows(IOException.class,
                    () -> transport.getJson("/api/v1/malformed")).getMessage());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void requiresRedirectsToBeDisabled() {
        final HttpClient redirectingClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
        assertThrows(IllegalArgumentException.class,
                () -> new CanvasHttpTransport(redirectingClient,
                        URI.create("https://canvas.example"), "test-token"));
    }

    private static CanvasHttpTransport transport(HttpServer server, String token) {
        final URI origin = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new CanvasHttpTransport(client, origin, token);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        final byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}