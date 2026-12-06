package data_access;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Validates and normalizes a Canvas server origin before sending credentials. */
public final class CanvasOriginValidator {
    private CanvasOriginValidator() {
    }

    /** Validates and normalizes a server origin before an access token is sent. */
    public static URI normalize(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Enter a valid Canvas server address.");
        }
        final URI uri;
        try {
            uri = URI.create(address);
        }
        catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Enter a valid Canvas server address.", exception);
        }

        final String scheme = uri.getScheme();
        final String host = uri.getHost();
        final boolean secure = "https".equalsIgnoreCase(scheme);
        final boolean localHttp = "http".equalsIgnoreCase(scheme) && isLoopback(host);
        if ((!secure && !localHttp) || host == null || uri.getRawUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null
                || (!uri.getPath().isEmpty() && !"/".equals(uri.getPath()))) {
            throw new IllegalArgumentException("Use an HTTPS Canvas server origin.");
        }

        final int port = uri.getPort() == defaultPort(scheme) ? -1 : uri.getPort();
        try {
            return new URI(scheme.toLowerCase(Locale.ROOT), null,
                    host.toLowerCase(Locale.ROOT), port, null, null, null);
        }
        catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Enter a valid Canvas server address.", exception);
        }
    }

    private static boolean isLoopback(String host) {
        if (host == null) {
            return false;
        }
        final String normalized = host.toLowerCase(Locale.ROOT);
        return "localhost".equals(normalized) || "127.0.0.1".equals(normalized)
                || "::1".equals(normalized) || "[::1]".equals(normalized);
    }

    private static int defaultPort(String scheme) {
        return "https".equalsIgnoreCase(scheme) ? 443 : 80;
    }
}