package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.AssignmentGroup;
import entity.Course;
import entity.Gradebook;
import entity.GradedAssignment;
import use_case.calculate_grade.CourseOption;
import use_case.calculate_grade.GradeSourceDataAccessInterface;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Loads Canvas assignment groups and scores through the shared account transport. */
public final class CanvasGradeDataAccessObject implements GradeSourceDataAccessInterface {
    private final CanvasConnectionManager connectionManager;

    /** Creates the grade adapter for the active Canvas session. */
    public CanvasGradeDataAccessObject(CanvasConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public List<CourseOption> getCourses() throws IOException {
        final List<CourseOption> options = new ArrayList<>();
        for (Course course : CanvasCourseMapper.loadActiveCourses(
                connectionManager.getActiveTransport())) {
            options.add(new CourseOption(course.getId(), CanvasCourseMapper.displayName(course)));
        }
        return List.copyOf(options);
    }

    @Override
    public Gradebook getGradebook(String courseId) throws IOException {
        final CanvasHttpTransport transport = connectionManager.getActiveTransport();
        Course selected = null;
        for (Course course : CanvasCourseMapper.loadActiveCourses(transport)) {
            if (course.getId().equals(courseId)) {
                selected = course;
                break;
            }
        }
        if (selected == null) {
            throw new IOException("The selected course is not active on this Canvas account.");
        }

        final String encodedId = URLEncoder.encode(courseId, StandardCharsets.UTF_8);
        final String path = "/api/v1/courses/" + encodedId
                + "/assignment_groups?include%5B%5D=assignments"
                + "&include%5B%5D=submission&per_page=100";
        final List<AssignmentGroup> groups = new ArrayList<>();
        for (JsonObject group : transport.getPagedJson(path)) {
            groups.add(mapGroup(group));
        }
        return new Gradebook(courseId, CanvasCourseMapper.displayName(selected), groups);
    }

    private static AssignmentGroup mapGroup(JsonObject group) throws IOException {
        final String id = CanvasJson.requiredText(group, "id");
        final String name = CanvasJson.requiredText(group, "name");
        final List<GradedAssignment> assignments = new ArrayList<>();
        final JsonElement assignmentElements = group.get("assignments");
        if (assignmentElements != null && !assignmentElements.isJsonNull()) {
            if (!assignmentElements.isJsonArray()) {
                throw new IOException("Invalid Canvas assignment group.");
            }
            for (JsonElement element : assignmentElements.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new IOException("Invalid Canvas assignment group.");
                }
                final GradedAssignment assignment = mapAssignment(element.getAsJsonObject());
                if (assignment != null) {
                    assignments.add(assignment);
                }
            }
        }
        return new AssignmentGroup(id, name, assignments);
    }

    private static GradedAssignment mapAssignment(JsonObject assignment) throws IOException {
        final String name = CanvasJson.requiredText(assignment, "name");
        final Double possible = CanvasJson.optionalNumber(assignment, "points_possible");
        if (possible == null || possible <= 0) {
            return null;
        }

        Double earned = null;
        final JsonElement submission = assignment.get("submission");
        if (submission != null && !submission.isJsonNull()) {
            if (!submission.isJsonObject()) {
                throw new IOException("Invalid Canvas assignment submission.");
            }
            earned = CanvasJson.optionalNumber(submission.getAsJsonObject(), "score");
        }
        try {
            return new GradedAssignment(name, earned, possible);
        }
        catch (IllegalArgumentException exception) {
            throw new IOException("Invalid Canvas assignment score.", exception);
        }
    }
}