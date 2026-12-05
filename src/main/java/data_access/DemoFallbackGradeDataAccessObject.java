package data_access;

import entity.Gradebook;
import use_case.calculate_grade.CourseOption;
import use_case.calculate_grade.GradeSourceDataAccessInterface;

import java.io.IOException;
import java.util.List;

/** Uses synthetic grades until a Canvas account has been connected. */
public final class DemoFallbackGradeDataAccessObject implements GradeSourceDataAccessInterface {
    private final CanvasConnectionManager connectionManager;
    private final GradeSourceDataAccessInterface connectedSource;
    private final GradeSourceDataAccessInterface demoSource;

    /** Creates a source that selects live or demo grades from the active connection state. */
    public DemoFallbackGradeDataAccessObject(CanvasConnectionManager connectionManager,
                                             GradeSourceDataAccessInterface connectedSource,
                                             GradeSourceDataAccessInterface demoSource) {
        this.connectionManager = connectionManager;
        this.connectedSource = connectedSource;
        this.demoSource = demoSource;
    }

    @Override
    public List<CourseOption> getCourses() throws IOException {
        return selectedSource().getCourses();
    }

    @Override
    public Gradebook getGradebook(String courseId) throws IOException {
        return selectedSource().getGradebook(courseId);
    }

    private GradeSourceDataAccessInterface selectedSource() {
        return connectionManager.isConnected() ? connectedSource : demoSource;
    }
}