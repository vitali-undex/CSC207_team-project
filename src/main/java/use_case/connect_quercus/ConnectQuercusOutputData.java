package use_case.connect_quercus;

import entity.Course;

import java.util.List;

/** Non-secret account data returned after a successful connection. */
public final class ConnectQuercusOutputData {
    private final String userId;
    private final String studentName;
    private final List<Course> courses;

    /** Creates non-secret account data returned after successful validation. */
    public ConnectQuercusOutputData(String userId, String studentName, List<Course> courses) {
        this.userId = userId;
        this.studentName = studentName;
        this.courses = List.copyOf(courses);
    }

    public String getUserId() {
        return userId;
    }

    public String getStudentName() {
        return studentName;
    }

    public List<Course> getCourses() {
        return courses;
    }
}
