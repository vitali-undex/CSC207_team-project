package interface_adapter.connect_quercus;

import entity.Course;
import org.junit.jupiter.api.Test;
import use_case.connect_quercus.ConnectQuercusOutputData;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectQuercusViewModelTest {
    @Test
    void failedReconnectPreservesPreviouslyConnectedAccount() {
        final ConnectQuercusViewModel viewModel = new ConnectQuercusViewModel();
        final List<Course> courses = List.of(new Course("42", "CSC207", "Software Design"));
        viewModel.showConnected(new ConnectQuercusOutputData("7", "Ada Lovelace", courses));

        viewModel.showConnecting();
        viewModel.showFailure("Canvas returned HTTP 401.");

        assertTrue(viewModel.isConnected());
        assertEquals("Ada Lovelace", viewModel.getStudentName());
        assertEquals(courses, viewModel.getCourses());
        assertEquals("Canvas returned HTTP 401.", viewModel.getStatusMessage());
        assertFalse(viewModel.isConnecting());
    }

    @Test
    void presenterDispatchesViewModelUpdatesToSwingEventThread() throws InterruptedException {
        final ConnectQuercusViewModel viewModel = new ConnectQuercusViewModel();
        final CountDownLatch updated = new CountDownLatch(1);
        final AtomicBoolean updateRanOnSwing = new AtomicBoolean();
        viewModel.addPropertyChangeListener(event -> {
            updateRanOnSwing.set(SwingUtilities.isEventDispatchThread());
            updated.countDown();
        });
        final ConnectQuercusPresenter presenter =
                new ConnectQuercusPresenter(viewModel, SwingUtilities::invokeLater);

        presenter.prepareSuccessView(new ConnectQuercusOutputData("7", "Ada", List.of()));

        assertTrue(updated.await(5, TimeUnit.SECONDS));
        assertTrue(updateRanOnSwing.get());
    }
}