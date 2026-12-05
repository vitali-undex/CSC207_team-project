package data_access;

import com.google.gson.JsonObject;
import entity.Course;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Maps the active-course endpoint into the app's course entity. */
final class CanvasCourseMapper {
    private static final String ACTIVE_COURSES =
            "/api/v1/courses?enrollment_state=active&per_page=100";

    private CanvasCourseMapper() {
    }

    static List<Course> loadActiveCourses(CanvasHttpTransport transport) throws IOException {
        final List<Course> courses = new ArrayList<>();
        for (JsonObject course : transport.getPagedJson(ACTIVE_COURSES)) {
            final String name = CanvasJson.optionalText(course, "name");
            if (name != null && !name.isBlank()) {
                courses.add(map(course));
            }
        }
        return List.copyOf(courses);
    }

    static Course map(JsonObject course) throws IOException {
        final String id = CanvasJson.requiredText(course, "id");
        final String name = CanvasJson.requiredText(course, "name");
        final String code = CanvasJson.optionalText(course, "course_code");
        return new Course(id, code == null || code.isBlank() ? name : code, name);
    }

    static String displayName(Course course) {
        return course.getCode().equals(course.getName())
                ? course.getName() : course.getCode() + " · " + course.getName();
    }
}