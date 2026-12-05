package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.Course;
import use_case.connect_quercus.ConnectQuercusDataAccessInterface;
import use_case.connect_quercus.ConnectQuercusOutputData;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;

/** Validates a Canvas account before replacing the active in-memory connection. */
public final class CanvasAccountDataAccessObject implements ConnectQuercusDataAccessInterface {

    private final HttpClient client;
    private final CanvasConnectionManager connectionManager;

    /** Creates the Canvas account adapter using the supplied HTTP client and session manager. */
    public CanvasAccountDataAccessObject(HttpClient client,
                                         CanvasConnectionManager connectionManager) {
        this.client = client;
        this.connectionManager = connectionManager;
    }

    @Override
    public ConnectQuercusOutputData connect(String address, String token) throws IOException {
        if (token == null || token.isBlank()) {
            throw new IOException("Enter your Quercus access token.");
        }

        final URI origin;
        try {
            origin = CanvasOriginValidator.normalize(address);
        }
        catch (IllegalArgumentException exception) {
            throw new IOException(exception.getMessage(), exception);
        }

        final CanvasHttpTransport candidate;
        try {
            candidate = new CanvasHttpTransport(client, origin, token);
        }
        catch (IllegalArgumentException exception) {
            throw new IOException("Could not prepare the Canvas connection.", exception);
        }

        final JsonObject profile = asObject(candidate.getJson("/api/v1/users/self"));
        final String userId = CanvasJson.requiredText(profile, "id");
        final String studentName = CanvasJson.requiredText(profile, "name");
        final List<Course> courses = CanvasCourseMapper.loadActiveCourses(candidate);
        final ConnectQuercusOutputData account =
                new ConnectQuercusOutputData(userId, studentName, courses);

        connectionManager.activate(candidate);
        return account;
    }


    private static JsonObject asObject(JsonElement element) throws IOException {
        if (element == null || !element.isJsonObject()) {
            throw new IOException("Invalid Canvas account response.");
        }
        return element.getAsJsonObject();
    }

}