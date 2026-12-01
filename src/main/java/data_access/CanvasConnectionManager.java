package data_access;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

/** Holds the active Canvas transport in memory only. */
public final class CanvasConnectionManager {
    private final AtomicReference<CanvasHttpTransport> active = new AtomicReference<>();

    /** Atomically activates a fully validated Canvas transport. */
    public void activate(CanvasHttpTransport transport) {
        if (transport == null) {
            throw new IllegalArgumentException("A Canvas transport is required.");
        }
        active.set(transport);
    }

    /** Returns the current account transport, or reports that no account is active. */
    public CanvasHttpTransport getActiveTransport() throws IOException {
        final CanvasHttpTransport transport = active.get();
        if (transport == null) {
            throw new IOException("Connect a Quercus account first.");
        }
        return transport;
    }

    /** Returns whether the app has an active Canvas session. */
    public boolean isConnected() {
        return active.get() != null;
    }
}