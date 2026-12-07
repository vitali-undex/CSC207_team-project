package data_access;

import entity.Announcement;
import entity.Gradebook;
import org.junit.jupiter.api.Test;
import use_case.calculate_grade.CourseOption;
import use_case.calculate_grade.GradeSourceDataAccessInterface;
import use_case.read_announcements.ReadAnnouncementsDataAccessInterface;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemoFallbackDataAccessObjectTest {
    @Test
    void gradeSourceUsesDemoUntilAConnectionIsActive() throws IOException {
        final CanvasConnectionManager manager = new CanvasConnectionManager();
        final GradeSourceDataAccessInterface live = new GradeSourceDataAccessInterface() {
            @Override
            public List<CourseOption> getCourses() {
                return List.of(new CourseOption("canvas-1", "Canvas course"));
            }

            @Override
            public Gradebook getGradebook(String courseId) {
                return new Gradebook(courseId, "Canvas course", List.of());
            }
        };
        final DemoFallbackGradeDataAccessObject source = new DemoFallbackGradeDataAccessObject(
                manager, live, new DemoGradeDataAccessObject());

        assertEquals("demo-101", source.getCourses().get(0).getId());
        assertEquals("DEMO101 · Introduction to Demo Studies",
                source.getGradebook("demo-101").getCourseName());

        manager.activate(testTransport());
        assertEquals("canvas-1", source.getCourses().get(0).getId());
        assertEquals("Canvas course", source.getGradebook("canvas-1").getCourseName());
    }

    @Test
    void announcementsUseDemoUntilAConnectionIsActive() throws IOException {
        final CanvasConnectionManager manager = new CanvasConnectionManager();
        final ReadAnnouncementsDataAccessInterface live = () -> List.of(new Announcement(
                "live-1", "CSC207", "Live", "Connected", Instant.EPOCH, false));
        final DemoFallbackAnnouncementsDataAccessObject source =
                new DemoFallbackAnnouncementsDataAccessObject(manager, live,
                        new DemoAnnouncementsDataAccessObject());

        assertEquals("CSC207", source.loadAnnouncements().get(0).getCourseCode());
        assertEquals("1", source.loadAnnouncements().get(0).getId());

        manager.activate(testTransport());
        assertEquals("live-1", source.loadAnnouncements().get(0).getId());
    }

    @Test
    void connectedSourceFailuresAreNotHiddenByDemoData() {
        final CanvasConnectionManager manager = new CanvasConnectionManager();
        manager.activate(testTransport());
        final DemoFallbackAnnouncementsDataAccessObject source =
                new DemoFallbackAnnouncementsDataAccessObject(manager,
                        () -> {
                            throw new IOException("Canvas is unavailable.");
                        }, new DemoAnnouncementsDataAccessObject());

        assertThrows(IOException.class, source::loadAnnouncements);
    }

    private static CanvasHttpTransport testTransport() {
        return new CanvasHttpTransport(HttpClient.newHttpClient(),
                URI.create("https://q.utoronto.ca"), "test-token");
    }
}