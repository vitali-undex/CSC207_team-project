package app;

import data_access.CanvasApiDataAccessObject;
import data_access.JsonCalendarDataAccessObject;
import interface_adapter.tasks.TaskCalendarViewModel;
import use_case.view_tasks.TaskCourseDataAccessInterface;
import view.CalendarView;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.function.Consumer;

/** Standalone entry point until the shared account and main window are integrated. */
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

    /**
     * Creates the calendar with its Connect Quercus button, ready for a window or a tab.
     * If CANVAS_API_TOKEN is set, it connects straight away.
     *
     * @return the calendar panel
     */
    public static JPanel createCalendarPanel() {
        return createCalendarPanel(new TaskCalendarViewModel(), courses -> {});
    }

    /**
     * Creates the calendar with its Connect Quercus button, showing the student's
     * tasks next to the deadlines. If CANVAS_API_TOKEN is set, it connects straight
     * away.
     *
     * @param tasks     the student's tasks, by due date
     * @param onConnect told about the connected account's courses, so the Tasks page
     *                  can offer them
     * @return the calendar panel
     */
    public static JPanel createCalendarPanel(TaskCalendarViewModel tasks,
                                             Consumer<TaskCourseDataAccessInterface> onConnect) {
        final Clock clock = Clock.system(ZoneId.of("America/Toronto"));
        final JPanel content = new JPanel(new BorderLayout());
        final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(10, 22, 0, 22));
        final JButton connect = new JButton("Connect Quercus");
        connect.putClientProperty("FlatLaf.style", "background: #4F46E5; foreground: #FFFFFF; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,16,6,16");
        content.setOpaque(false);
        toolbar.setOpaque(false);
        toolbar.add(connect);
        content.add(toolbar, BorderLayout.NORTH);
        content.add(new CalendarAppBuilder().buildPreview(clock, tasks), BorderLayout.CENTER);
        connect.addActionListener(event -> {
            final String token = promptForToken(content);
            if (token != null && !token.isBlank()) {
                connectCalendar(content, clock, tasks, onConnect, token);
            }
        });

        final String configuredToken = System.getenv("CANVAS_API_TOKEN");
        if (configuredToken != null && !configuredToken.isBlank()) {
            SwingUtilities.invokeLater(() -> connectCalendar(content, clock, tasks, onConnect,
                    configuredToken.strip()));
        }
        return content;
    }

    /**
     * Replaces the calendar in the panel with one connected to the account, and
     * tells onConnect about the account's courses.
     */
    private static void connectCalendar(JPanel content, Clock clock, TaskCalendarViewModel tasks,
                                        Consumer<TaskCourseDataAccessInterface> onConnect,
                                        String token) {
        final Component frame = content;
        final URI origin;
        try {
            final String address = System.getenv().getOrDefault(
                    "CANVAS_BASE_URL", "https://q.utoronto.ca");
            origin = canvasOrigin(address);
        }
        catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(frame,
                    "CANVAS_BASE_URL must be an HTTPS Canvas server address.",
                    "Quercus Calendar", JOptionPane.ERROR_MESSAGE);
            return;
        }

        final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        final CanvasApiDataAccessObject online =
                new CanvasApiDataAccessObject(client, origin, token, clock);
        final Path cacheFile = Path.of(System.getProperty("user.home"), ".quercus-tracker",
                "deadlines-" + cacheKey(origin, token) + ".json");
        final CalendarView calendar = new CalendarAppBuilder().build(online,
                new JsonCalendarDataAccessObject(cacheFile), clock, tasks);
        final BorderLayout layout = (BorderLayout) content.getLayout();
        final CalendarView previous = (CalendarView) layout.getLayoutComponent(BorderLayout.CENTER);
        previous.detach();
        content.remove(previous);
        content.add(calendar, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
        calendar.open(previous.getSelectedDate());
        onConnect.accept(online);
    }

    private static String promptForToken(Component frame) {
        final JPasswordField field = new JPasswordField(28);
        field.getAccessibleContext().setAccessibleName("Quercus access token");
        final int answer = JOptionPane.showConfirmDialog(frame,
                new Object[]{"Paste your Quercus personal access token.", field},
                "Connect Quercus", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        final char[] password = field.getPassword();
        try {
            return answer == JOptionPane.OK_OPTION ? new String(password).strip() : null;
        }
        finally {
            Arrays.fill(password, '\0');
            field.setText("");
        }
    }

    static URI canvasOrigin(String address) {
        final URI uri = URI.create(address);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null
                || (!uri.getPath().isEmpty() && !"/".equals(uri.getPath()))) {
            throw new IllegalArgumentException("Expected an HTTPS origin");
        }
        final String host = uri.getHost().toLowerCase(Locale.ROOT);
        final int port = uri.getPort();
        return URI.create("https://" + host + (port == -1 || port == 443 ? "" : ":" + port));
    }

    private static String cacheKey(URI origin, String token) {
        try {
            final byte[] identity = (origin + "\n" + token).getBytes(StandardCharsets.UTF_8);
            final byte[] digest = MessageDigest.getInstance("SHA-256").digest(identity);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        }
        catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
