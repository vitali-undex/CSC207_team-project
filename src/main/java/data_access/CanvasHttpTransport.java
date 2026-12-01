package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Authenticated Canvas GET transport with bounded requests and safe pagination. */
public final class CanvasHttpTransport {
    private static final Pattern NEXT_LINK =
            Pattern.compile("<([^>]+)>\\s*;\\s*rel=\"?next\"?(?=\\s*[,;]|\\s*$)");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client;
    private final URI origin;
    private final String token;

    /** Creates an authenticated transport for a validated Canvas origin. */
    CanvasHttpTransport(HttpClient client, URI origin, String token) {
        if (client == null || origin == null || token == null || token.isBlank()) {
            throw new IllegalArgumentException("A Canvas client and access token are required.");
        }
        if (client.followRedirects() != HttpClient.Redirect.NEVER) {
            throw new IllegalArgumentException("Canvas requests must not follow redirects.");
        }
        this.client = client;
        this.origin = CanvasOriginValidator.normalize(origin.toString());
        this.token = token;
    }

    /** Fetches and parses a single JSON response from this origin. */
    public JsonElement getJson(String path) throws IOException {
        final URI target = requestUri(origin.resolve(path));
        final HttpResponse<String> response = send(target);
        return parseJson(response.body());
    }

    /** Fetches all JSON object pages from a Canvas list endpoint. */
    public List<JsonObject> getPagedJson(String path) throws IOException {
        final List<JsonObject> items = new ArrayList<>();
        final Set<URI> visited = new HashSet<>();
        URI page = origin.resolve(path);
        while (page != null) {
            page = requestUri(page);
            if (!visited.add(page)) {
                throw new IOException("Invalid Canvas pagination link.");
            }
            final HttpResponse<String> response = send(page);
            final JsonElement parsed = parseJson(response.body());
            if (!parsed.isJsonArray()) {
                throw new IOException("Invalid Canvas response.");
            }
            final JsonArray body = parsed.getAsJsonArray();
            for (JsonElement element : body) {
                if (!element.isJsonObject()) {
                    throw new IOException("Invalid Canvas response.");
                }
                items.add(element.getAsJsonObject());
            }
            page = nextPage(page, response.headers().allValues("Link"));
        }
        return List.copyOf(items);
    }

    private URI requestUri(URI page) throws IOException {
        if (page.getHost() == null || page.getUserInfo() != null || page.getFragment() != null
                || !origin.getScheme().equalsIgnoreCase(page.getScheme())
                || !origin.getHost().equalsIgnoreCase(page.getHost())
                || effectivePort(origin) != effectivePort(page)) {
            throw new IOException("Invalid Canvas pagination link.");
        }
        return page;
    }

    private HttpResponse<String> send(URI page) throws IOException {
        final HttpRequest request = HttpRequest.newBuilder(page)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .timeout(TIMEOUT)
                .GET()
                .build();
        try {
            final HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IOException("Canvas returned HTTP " + response.statusCode() + '.');
            }
            return response;
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Canvas request interrupted.", exception);
        }
    }

    private static JsonElement parseJson(String body) throws IOException {
        try {
            return JsonParser.parseString(body);
        }
        catch (JsonParseException exception) {
            throw new IOException("Invalid Canvas response.", exception);
        }
    }

    private static URI nextPage(URI current, List<String> links) throws IOException {
        for (String link : links) {
            final Matcher matcher = NEXT_LINK.matcher(link);
            if (matcher.find()) {
                try {
                    final String target = matcher.group(1);
                    return current.resolve(target.startsWith("?")
                            ? current.getRawPath() + target : target);
                }
                catch (IllegalArgumentException exception) {
                    throw new IOException("Malformed Canvas pagination link.", exception);
                }
            }
        }
        return null;
    }

    private static int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }
}