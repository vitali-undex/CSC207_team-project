package use_case.view_tasks;

import entity.Course;

import java.io.IOException;
import java.util.List;

/**
 * Where the courses a task can be linked to come from: the student's courses on
 * Quercus. Before Quercus is connected, the app uses a source with no courses.
 */
public interface TaskCourseDataAccessInterface {

    /**
     * Returns the student's current courses.
     *
     * @return the courses, in no particular order
     * @throws IOException if the courses can't be loaded, for example because Quercus
     *                     can't be reached or the token was rejected
     */
    List<Course> getCourses() throws IOException;
}
