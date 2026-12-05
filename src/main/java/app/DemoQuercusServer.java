package app;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A stand-in for Quercus (Canvas) that runs on this computer with made-up courses,
 * so every use case can be demonstrated without showing anyone's real courses or
 * grades. It answers the same Canvas REST requests the app makes, with the same
 * JSON fields, and accepts any non-blank access token. Due dates are set relative
 * to today, so the calendar always has upcoming deadlines.
 *
 * <p>Run {@link DemoMain} to start it together with the app, or run this class on
 * its own and connect to the address it prints.
 */
public final class DemoQuercusServer implements AutoCloseable {

    /** The port {@link #main(String[])} and {@link DemoMain} use. */
    public static final int DEFAULT_PORT = 8765;

    private static final ZoneId ZONE = ZoneId.of("America/Toronto");
    private static final LocalTime DUE_TIME = LocalTime.of(23, 59);
    private static final int HTTP_OK = 200;
    private static final int HTTP_UNAUTHORIZED = 401;
    private static final int HTTP_NOT_FOUND = 404;
    private static final int HTTP_BAD_METHOD = 405;
    private static final Pattern COURSE_PATH =
            Pattern.compile("^/api/v1/courses/([^/]+)/(assignments|assignment_groups)$");
    private static final Pattern CONTEXT_CODE =
            Pattern.compile("context_codes\\[\\]=course_([^&]+)");

    private final HttpServer server;
    private final Clock clock;
    private final List<DemoCourse> courses = demoCourses();
    private final Gson gson = new Gson();

    private DemoQuercusServer(HttpServer server, Clock clock) {
        this.server = server;
        this.clock = clock;
    }

    /**
     * Starts the stand-in on this computer only (127.0.0.1).
     *
     * @param port  the port to listen on, or 0 for any free port
     * @param clock where "today" comes from, for the due dates
     * @return the running server
     * @throws IOException if the port can't be opened
     */
    public static DemoQuercusServer start(int port, Clock clock) throws IOException {
        final HttpServer http = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        final DemoQuercusServer demo = new DemoQuercusServer(http, clock);
        http.createContext("/", demo::handle);
        http.start();
        return demo;
    }

    /**
     * Returns the address to type into Connect Quercus.
     *
     * @return the server's address, such as {@code http://127.0.0.1:8765}
     */
    public String getAddress() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Stops the server. */
    @Override
    public void close() {
        server.stop(0);
    }

    /**
     * Starts the stand-in on {@link #DEFAULT_PORT} (or the port given) and keeps
     * it running until the program is stopped.
     *
     * @param args an optional port number
     * @throws IOException if the port can't be opened
     */
    public static void main(String[] args) throws IOException {
        final int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        final DemoQuercusServer demo = start(port, Clock.system(ZONE));
        System.out.println("Demo Quercus is running at " + demo.getAddress());
        System.out.println("In the app: Connect Quercus with that address and any token,"
                + " such as: demo");
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod())) {
                send(exchange, HTTP_BAD_METHOD, error("Only GET is supported."));
                return;
            }
            final String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            if (authorization == null || !authorization.startsWith("Bearer ")
                    || authorization.substring("Bearer ".length()).isBlank()) {
                send(exchange, HTTP_UNAUTHORIZED, error("Invalid access token."));
                return;
            }
            final JsonElement body = route(exchange.getRequestURI().getPath(),
                    exchange.getRequestURI().getRawQuery());
            if (body == null) {
                send(exchange, HTTP_NOT_FOUND, error("The specified resource does not exist."));
            }
            else {
                send(exchange, HTTP_OK, body);
            }
        }
        finally {
            exchange.close();
        }
    }

    private JsonElement route(String path, String rawQuery) {
        final JsonElement result;
        if ("/api/v1/users/self".equals(path)) {
            final JsonObject profile = new JsonObject();
            profile.addProperty("id", "demo-student");
            profile.addProperty("name", "Demo Student");
            result = profile;
        }
        else if ("/api/v1/courses".equals(path)) {
            final JsonArray list = new JsonArray();
            for (DemoCourse course : courses) {
                list.add(course.toJson());
            }
            result = list;
        }
        else if ("/api/v1/announcements".equals(path)) {
            result = announcements(rawQuery);
        }
        else {
            final Matcher matcher = COURSE_PATH.matcher(path);
            final DemoCourse course = matcher.matches() ? find(matcher.group(1)) : null;
            if (course == null) {
                result = null;
            }
            else if ("assignments".equals(matcher.group(2))) {
                result = course.assignmentsJson(today());
            }
            else {
                result = course.groupsJson(today());
            }
        }
        return result;
    }

    private JsonArray announcements(String rawQuery) {
        final String query = rawQuery == null ? ""
                : URLDecoder.decode(rawQuery, StandardCharsets.UTF_8);
        final JsonArray list = new JsonArray();
        final Matcher matcher = CONTEXT_CODE.matcher(query);
        while (matcher.find()) {
            final DemoCourse course = find(matcher.group(1));
            if (course != null) {
                for (DemoAnnouncement announcement : course.announcements) {
                    list.add(announcement.toJson(today()));
                }
            }
        }
        return list;
    }

    private DemoCourse find(String id) {
        for (DemoCourse course : courses) {
            if (course.id.equals(id)) {
                return course;
            }
        }
        return null;
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZONE));
    }

    private void send(HttpExchange exchange, int status, JsonElement body) throws IOException {
        final byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static JsonObject error(String message) {
        final JsonObject detail = new JsonObject();
        detail.addProperty("message", message);
        final JsonArray errors = new JsonArray();
        errors.add(detail);
        final JsonObject body = new JsonObject();
        body.add("errors", errors);
        return body;
    }

    private static String dueAt(LocalDate today, int daysFromToday) {
        return ZonedDateTime.of(today.plusDays(daysFromToday), DUE_TIME, ZONE)
                .toInstant().toString();
    }

    private static List<DemoCourse> demoCourses() {
        final List<DemoCourse> list = new ArrayList<>();
        list.add(new DemoCourse("101", "DEMO101", "Introduction to Demo Studies")
                .group("Quizzes", item("Quiz 1", 10, 8, -28), item("Quiz 2", 5, 3, -21),
                        item("Quiz 3", 20, 18, -14), item("Quiz 4", 10, 10, -7),
                        item("Quiz 5", 10, null, 3))
                .group("Assignments", item("Assignment 1", 20, 18, -24),
                        item("Assignment 2", 25, 21, -10), item("Assignment 3", 25, null, 6))
                .group("Midterm", item("Midterm", 50, 34, -17))
                .group("Final exam", item("Final exam", 100, null, 12))
                .announce("Quiz 5 moves online", "<p>Quiz 5 is now <strong>online</strong>. "
                        + "It opens at 9 a.m. and you have 40 minutes.</p>", -1));
        list.add(new DemoCourse("205", "DEMO205", "Sample Statistics")
                .group("Problem sets", item("Problem set 1", 10, 9, -30),
                        item("Problem set 2", 10, 10, -23), item("Problem set 3", 10, 7, -16),
                        item("Problem set 4", 10, 8, -9), item("Problem set 5", 10, 9, -2),
                        item("Problem set 6", 10, null, 5))
                .group("Labs", item("Lab 1", 2, 2, -26), item("Lab 2", 2, 2, -19),
                        item("Lab 3", 2, 2, -12), item("Lab 4", 2, 2, -5),
                        item("Lab 5 (bonus question)", 2, 3, -3), item("Lab 6", 2, null, 4))
                .group("Term test 1", item("Term test 1", 50, 41, -20))
                .group("Term test 2", item("Term test 2", 50, 38, -6))
                .group("Final exam", item("Final exam", 100, null, 14))
                .announce("Term test 2 marks are out", "<p>Marks are on Quercus. "
                        + "Remark requests close in <em>one week</em>.</p>", -2));
        list.add(new DemoCourse("310", "DEMO310", "Pretend Economics")
                .group("Problem sets", item("Problem set 1", 20, null, 1),
                        item("Problem set 2", 20, null, 8), item("Problem set 3", 20, null, 15))
                .group("Midterm", item("Midterm", 60, null, 9))
                .group("Final exam", item("Final exam", 100, null, 16))
                .announce("Extra office hours", "<p>Extra office hours before the midterm:</p>"
                        + "<ul><li>Tuesday 2-4 p.m.</li><li>Thursday 10-12 a.m.</li></ul>", -3));
        return list;
    }

    private static DemoItem item(String name, int possible, Integer score, int dueInDays) {
        return new DemoItem(name, possible, score, dueInDays);
    }

    /** One made-up course with its assignment groups and announcements. */
    private static final class DemoCourse {
        private final String id;
        private final String code;
        private final String name;
        private final List<String> groupNames = new ArrayList<>();
        private final List<List<DemoItem>> groups = new ArrayList<>();
        private final List<DemoAnnouncement> announcements = new ArrayList<>();

        DemoCourse(String id, String code, String name) {
            this.id = id;
            this.code = code;
            this.name = name;
        }

        DemoCourse group(String groupName, DemoItem... items) {
            groupNames.add(groupName);
            groups.add(List.of(items));
            return this;
        }

        DemoCourse announce(String title, String message, int postedDaysFromToday) {
            announcements.add(new DemoAnnouncement(
                    id + "-" + (announcements.size() + 1), title, message, postedDaysFromToday));
            return this;
        }

        String assignmentId(int group, int index) {
            return id + "-" + group + "-" + index;
        }

        JsonObject toJson() {
            final JsonObject json = new JsonObject();
            json.addProperty("id", id);
            json.addProperty("name", name);
            json.addProperty("course_code", code);
            return json;
        }

        JsonArray assignmentsJson(LocalDate today) {
            final JsonArray list = new JsonArray();
            for (int group = 0; group < groups.size(); group++) {
                final List<DemoItem> items = groups.get(group);
                for (int index = 0; index < items.size(); index++) {
                    list.add(items.get(index).toJson(assignmentId(group, index), today));
                }
            }
            return list;
        }

        JsonArray groupsJson(LocalDate today) {
            final JsonArray list = new JsonArray();
            for (int group = 0; group < groups.size(); group++) {
                final JsonArray assignments = new JsonArray();
                for (int index = 0; index < groups.get(group).size(); index++) {
                    final DemoItem item = groups.get(group).get(index);
                    final JsonObject assignment = item.toJson(assignmentId(group, index), today);
                    final JsonObject submission = new JsonObject();
                    if (item.score == null) {
                        submission.add("score", JsonNull.INSTANCE);
                    }
                    else {
                        submission.addProperty("score", item.score);
                    }
                    assignment.add("submission", submission);
                    assignments.add(assignment);
                }
                final JsonObject json = new JsonObject();
                json.addProperty("id", id + "-group-" + group);
                json.addProperty("name", groupNames.get(group));
                json.add("assignments", assignments);
                list.add(json);
            }
            return list;
        }
    }

    /** One made-up assignment: its marks and when it is due. */
    private static final class DemoItem {
        private final String name;
        private final int possible;
        private final Integer score;
        private final int dueInDays;

        DemoItem(String name, int possible, Integer score, int dueInDays) {
            this.name = name;
            this.possible = possible;
            this.score = score;
            this.dueInDays = dueInDays;
        }

        JsonObject toJson(String assignmentId, LocalDate today) {
            final JsonObject json = new JsonObject();
            json.addProperty("id", assignmentId);
            json.addProperty("name", name);
            json.addProperty("points_possible", possible);
            json.addProperty("due_at", dueAt(today, dueInDays));
            return json;
        }
    }

    /** One made-up announcement. */
    private static final class DemoAnnouncement {
        private final String id;
        private final String title;
        private final String message;
        private final int postedDaysFromToday;

        DemoAnnouncement(String id, String title, String message, int postedDaysFromToday) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.postedDaysFromToday = postedDaysFromToday;
        }

        JsonObject toJson(LocalDate today) {
            final JsonObject json = new JsonObject();
            json.addProperty("id", id);
            json.addProperty("title", title);
            json.addProperty("message", message);
            json.addProperty("posted_at", ZonedDateTime.of(today.plusDays(postedDaysFromToday),
                    LocalTime.of(10, 0), ZONE).toInstant().toString());
            return json;
        }
    }
}
