package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;

/** Small, strict readers for fields shared by Canvas response mappers. */
final class CanvasJson {
    private CanvasJson() {
    }

    static String requiredText(JsonObject object, String key) throws IOException {
        final String value = optionalText(object, key);
        if (value == null || value.isBlank()) {
            throw new IOException("Canvas response is missing " + key + '.');
        }
        return value;
    }

    static String optionalText(JsonObject object, String key) throws IOException {
        final JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        try {
            return value.getAsString();
        }
        catch (IllegalStateException | UnsupportedOperationException exception) {
            throw new IOException("Invalid Canvas response.", exception);
        }
    }


    static Double optionalNumber(JsonObject object, String key) throws IOException {
        final JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        try {
            final double number = value.getAsDouble();
            if (!Double.isFinite(number)) {
                throw new IOException("Invalid Canvas response.");
            }
            return number;
        }
        catch (IllegalStateException | UnsupportedOperationException
                | NumberFormatException exception) {
            throw new IOException("Invalid Canvas response.", exception);
        }
    }
}