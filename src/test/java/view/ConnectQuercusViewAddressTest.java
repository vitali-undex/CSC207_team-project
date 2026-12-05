package view;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which server address the Connect Quercus dialog fills in. */
class ConnectQuercusViewAddressTest {

    @AfterEach
    void clearDemoAddress() {
        System.clearProperty("quercus.address");
    }

    @Test
    void fillsInTheDemoServerWhenTheDemoIsRunning() {
        System.setProperty("quercus.address", "http://127.0.0.1:8765");

        assertEquals("http://127.0.0.1:8765", ConnectQuercusView.defaultAddress());
    }

    @Test
    void otherwiseFillsInTheConfiguredOrUsualAddress() {
        System.setProperty("quercus.address", " ");

        assertEquals(System.getenv().getOrDefault("CANVAS_BASE_URL", "https://q.utoronto.ca"),
                ConnectQuercusView.defaultAddress());
    }
}
