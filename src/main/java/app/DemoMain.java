package app;

import java.io.IOException;
import java.time.Clock;
import java.time.ZoneId;

/**
 * Starts the demo: a stand-in Quercus with made-up courses on this computer, then
 * the app with Connect Quercus already pointing at it. Connect with any token,
 * such as "demo". No real Quercus account or personal data is involved.
 */
public final class DemoMain {

    /** The setting Connect Quercus reads its pre-filled server address from. */
    public static final String ADDRESS_PROPERTY = "quercus.address";

    private DemoMain() {
    }

    /**
     * Starts the stand-in Quercus and the app.
     *
     * @param args an optional port number for the stand-in
     * @throws IOException if the stand-in's port can't be opened
     */
    public static void main(String[] args) throws IOException {
        final int port = args.length > 0
                ? Integer.parseInt(args[0]) : DemoQuercusServer.DEFAULT_PORT;
        final DemoQuercusServer server =
                DemoQuercusServer.start(port, Clock.system(ZoneId.of("America/Toronto")));
        System.setProperty(ADDRESS_PROPERTY, server.getAddress());
        System.out.println("Demo Quercus is running at " + server.getAddress()
                + ". Connect Quercus with any token, such as: demo");
        Main.main(new String[0]);
    }
}
