package view;

import app.AnnouncementsAppBuilder;
import app.GradeCalculatorAppBuilder;
import data_access.JsonGradingSchemeDataAccessObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.calculate_grade.GradeSourceDataAccessInterface;
import use_case.read_announcements.ReadAnnouncementsDataAccessInterface;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackgroundFeatureLoadingTest {
    @TempDir
    Path folder;

    @Test
    void gradeApiLoadingRunsOutsideSwingEventThread() throws Exception {
        final CountDownLatch requested = new CountDownLatch(1);
        final AtomicBoolean ranOnSwing = new AtomicBoolean(true);
        final GradeSourceDataAccessInterface source = new GradeSourceDataAccessInterface() {
            @Override
            public List<use_case.calculate_grade.CourseOption> getCourses() {
                ranOnSwing.set(SwingUtilities.isEventDispatchThread());
                requested.countDown();
                return List.of();
            }

            @Override
            public entity.Gradebook getGradebook(String courseId) throws IOException {
                throw new IOException("No course selected.");
            }
        };
        final AtomicReference<GradeCalculatorView> view = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            view.set(new GradeCalculatorAppBuilder().buildAsync(source,
                    new JsonGradingSchemeDataAccessObject(folder.resolve("schemes.json"))));
            view.get().open();
        });

        assertTrue(requested.await(5, TimeUnit.SECONDS));
        assertFalse(ranOnSwing.get());
    }

    @Test
    void announcementsApiLoadingRunsOutsideSwingEventThread() throws Exception {
        final CountDownLatch requested = new CountDownLatch(1);
        final AtomicBoolean ranOnSwing = new AtomicBoolean(true);
        final ReadAnnouncementsDataAccessInterface dataAccess = () -> {
            ranOnSwing.set(SwingUtilities.isEventDispatchThread());
            requested.countDown();
            return List.of();
        };
        SwingUtilities.invokeAndWait(() ->
                AnnouncementsAppBuilder.buildAsyncView(dataAccess));

        assertTrue(requested.await(5, TimeUnit.SECONDS));
        assertFalse(ranOnSwing.get());
    }
}