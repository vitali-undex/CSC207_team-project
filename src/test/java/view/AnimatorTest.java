package view;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link Animator} and the {@link Easing} curves. */
class AnimatorTest {

    @Test
    void playsFromZeroToOneOnTheSwingThreadThenRunsWhenDone() throws Exception {
        final List<Double> frames = new ArrayList<>();
        final AtomicInteger offSwingThread = new AtomicInteger();
        final CountDownLatch done = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> Animator.play(80, Easing.LINEAR, value -> {
            if (!SwingUtilities.isEventDispatchThread()) {
                offSwingThread.incrementAndGet();
            }
            frames.add(value);
        }, done::countDown));

        assertTrue(done.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0.0, frames.get(0));
            assertEquals(1.0, frames.get(frames.size() - 1));
            for (int index = 1; index < frames.size(); index++) {
                assertTrue(frames.get(index) >= frames.get(index - 1));
            }
        });
        assertEquals(0, offSwingThread.get());
    }

    @Test
    void finishJumpsToTheEndOnceAndCancelStopsWithoutIt() throws Exception {
        final List<Double> frames = new ArrayList<>();
        final AtomicInteger doneCount = new AtomicInteger();
        final AtomicReference<Animator> cancelled = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            final Animator animator = Animator.play(10_000, Easing.EASE_OUT_CUBIC, frames::add,
                    doneCount::incrementAndGet);
            animator.finish();
            animator.finish();
            assertFalse(animator.isRunning());
            assertEquals(1.0, frames.get(frames.size() - 1));
            assertEquals(1, doneCount.get());

            cancelled.set(Animator.play(10_000, Easing.LINEAR, value -> { }));
            assertTrue(cancelled.get().isRunning());
            cancelled.get().cancel();
            assertFalse(cancelled.get().isRunning());
        });
    }

    @Test
    void easingsStartAtZeroAndEndAtOne() {
        for (Easing easing : List.of(Easing.LINEAR, Easing.EASE_OUT_CUBIC,
                Easing.EASE_IN_OUT_CUBIC)) {
            assertEquals(0.0, easing.apply(0), 1e-9);
            assertEquals(1.0, easing.apply(1), 1e-9);
        }
        assertTrue(Easing.EASE_OUT_CUBIC.apply(0.5) > 0.5);
        assertEquals(0.5, Easing.EASE_IN_OUT_CUBIC.apply(0.5), 1e-9);
        assertTrue(Easing.EASE_IN_OUT_CUBIC.apply(0.25) < 0.25);
        assertTrue(Easing.EASE_IN_OUT_CUBIC.apply(0.75) > 0.75);
    }

    @Test
    void toastOffScreenShowsItsMessageAtOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Toast toast = new Toast();
            assertEquals(0, toast.getPreferredSize().width);

            toast.showMessage("Added \"Lab 6\".");

            assertEquals("Added \"Lab 6\".", toast.getMessage());
            assertEquals(1.0, toast.getOpacity());
            assertTrue(toast.getPreferredSize().width > 0);
        });
    }
}
