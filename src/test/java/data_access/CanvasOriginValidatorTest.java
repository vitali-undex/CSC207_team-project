package data_access;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CanvasOriginValidatorTest {
    @Test
    void normalizesHttpsOriginAndDefaultPort() {
        assertEquals(URI.create("https://q.utoronto.ca"),
                CanvasOriginValidator.normalize("HTTPS://Q.UTORONTO.CA:443/"));
    }

    @Test
    void allowsLocalHttpForIsolatedApiTests() {
        assertEquals(URI.create("http://127.0.0.1:8080"),
                CanvasOriginValidator.normalize("http://127.0.0.1:8080"));
    }

    @Test
    void rejectsInsecureRemoteAndNonOriginAddresses() {
        assertThrows(IllegalArgumentException.class,
                () -> CanvasOriginValidator.normalize("http://canvas.example"));
        assertThrows(IllegalArgumentException.class,
                () -> CanvasOriginValidator.normalize("https://user@canvas.example"));
        assertThrows(IllegalArgumentException.class,
                () -> CanvasOriginValidator.normalize("https://canvas.example/api"));
        assertThrows(IllegalArgumentException.class,
                () -> CanvasOriginValidator.normalize("https://canvas.example?token=value"));
        assertThrows(IllegalArgumentException.class,
                () -> CanvasOriginValidator.normalize("https://canvas.example/#section"));
    }
}