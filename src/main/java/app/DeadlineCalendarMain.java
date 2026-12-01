package app;

import data_access.CanvasAccountDataAccessObject;
import data_access.CanvasApiDataAccessObject;
import data_access.CanvasConnectionManager;
import data_access.CanvasOriginValidator;
import data_access.JsonCalendarDataAccessObject;
import interface_adapter.connect_quercus.ConnectQuercusController;
import interface_adapter.connect_quercus.ConnectQuercusPresenter;
import interface_adapter.connect_quercus.ConnectQuercusViewModel;
import use_case.connect_quercus.ConnectQuercusDataAccessInterface;
import use_case.connect_quercus.ConnectQuercusInputBoundary;
import use_case.connect_quercus.ConnectQuercusInteractor;
import use_case.connect_quercus.ConnectQuercusOutputBoundary;
import use_case.connect_quercus.ConnectQuercusOutputData;
import view.CalendarView;
import view.ConnectQuercusView;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

/** Standalone entry point for the deadline calendar. */
public final class DeadlineCalendarMain {
    private DeadlineCalendarMain() {
    }

    /** Opens the standalone deadline calendar on the Swing event dispatch thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(DeadlineCalendarMain::openWindow);
    }

    private static void openWindow() {
        final JFrame frame = new JFrame("Quercus Course Tracker · Calendar");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(createCalendarPanel());
        frame.setMinimumSize(new Dimension(950, 630));
        frame.setSize(1240, 770);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** Creates the standalone calendar with the shared Quercus connection flow. */
    public static JPanel createCalendarPanel() {
        final Clock clock = Clock.system(ZoneId.of("America/Toronto"));
        final CalendarAppBuilder builder = new CalendarAppBuilder();
        final CanvasConnectionManager connectionManager = new CanvasConnectionManager();
        final JPanel content = new JPanel(new BorderLayout());
        final CalendarView preview = builder.buildPreview(clock);
        final CalendarView[] activeCalendar = {preview};
        content.add(preview, BorderLayout.CENTER);

        final ConnectQuercusViewModel viewModel = new ConnectQuercusViewModel();
        final ConnectQuercusPresenter screenPresenter =
                new ConnectQuercusPresenter(viewModel, SwingUtilities::invokeLater);
        final ConnectQuercusOutputBoundary presenter = new ConnectQuercusOutputBoundary() {
            @Override
            public void prepareSuccessView(ConnectQuercusOutputData account) {
                screenPresenter.prepareSuccessView(account);
                SwingUtilities.invokeLater(() -> {
                    final CalendarView previous = activeCalendar[0];
                    final CalendarView calendar = builder.build(
                            new CanvasApiDataAccessObject(connectionManager, clock),
                            new JsonCalendarDataAccessObject(
                                    calendarCacheFile(account.getUserId())),
                            clock);
                    content.remove(previous);
                    content.add(calendar, BorderLayout.CENTER);
                    activeCalendar[0] = calendar;
                    content.revalidate();
                    content.repaint();
                    calendar.open(previous.getSelectedDate());
                });
            }

            @Override
            public void prepareFailView(String errorMessage) {
                screenPresenter.prepareFailView(errorMessage);
            }
        };
        final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        final ConnectQuercusDataAccessInterface dataAccess =
                new CanvasAccountDataAccessObject(client, connectionManager);
        final ConnectQuercusInputBoundary interactor =
                new ConnectQuercusInteractor(dataAccess, presenter);
        final ConnectQuercusView connectView = new ConnectQuercusView(
                new ConnectQuercusController(interactor), viewModel);
        content.add(connectView, BorderLayout.NORTH);

        final String configuredToken = System.getenv("CANVAS_API_TOKEN");
        if (configuredToken != null && !configuredToken.isBlank()) {
            SwingUtilities.invokeLater(() -> connectView.connectWithCredentials(
                    System.getenv().getOrDefault("CANVAS_BASE_URL", "https://q.utoronto.ca"),
                    configuredToken.strip()));
        }
        return content;
    }

    static URI canvasOrigin(String address) {
        return CanvasOriginValidator.normalize(address);
    }

    private static Path calendarCacheFile(String userId) {
        final String safeId = userId.replaceAll("[^A-Za-z0-9_-]", "_");
        return Path.of(System.getProperty("user.home"), ".quercus-tracker",
                "deadlines-" + safeId + ".json");
    }
}
