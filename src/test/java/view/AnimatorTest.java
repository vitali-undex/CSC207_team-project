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
    void animationsStartedTogetherAdvanceOnTheSameTicks() throws Exception {
        final List<Long> ticksSeenByA = new ArrayList<>();
        final List<Long> ticksSeenByB = new ArrayList<>();
        final CountDownLatch done = new CountDownLatch(2);

        SwingUtilities.invokeAndWait(() -> {
            Animator.play(120, Easing.LINEAR,
                value -> ticksSeenByA.add(FrameClock.shared().getTick()), done::countDown);
            Animator.play(120, Easing.LINEAR,
                value -> ticksSeenByB.add(FrameClock.shared().getTick()), done::countDown);
        });

        assertTrue(done.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            // Started microseconds apart, they may end one tick apart; every earlier tick is shared.
            final int shared = Math.min(ticksSeenByA.size(), ticksSeenByB.size()) - 1;
            assertTrue(shared >= 3);
            assertTrue(Math.abs(ticksSeenByA.size() - ticksSeenByB.size()) <= 1);
            assertEquals(ticksSeenByA.subList(0, shared), ticksSeenByB.subList(0, shared));
            assertFalse(FrameClock.shared().isTicking());
        });
    }

    @Test
    void aFrameFitsInOneWindowsTimerTick() {
        // Windows wakes timers every 15.625 ms, so a longer delay waits for two of its ticks
        // and animations drop to about 32 frames a second.
        final double windowsTimerTick = 15.625;

        assertTrue(FrameClock.FRAME_MILLIS < windowsTimerTick,
                "FRAME_MILLIS " + FrameClock.FRAME_MILLIS + " ms needs two Windows timer ticks");
    }

    @Test
    void theClockStopsWhenNoAnimationIsRunning() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Animator cancelled = Animator.play(10_000, Easing.LINEAR, value -> { });
            assertTrue(FrameClock.shared().isTicking());
            cancelled.cancel();
            assertFalse(FrameClock.shared().isTicking());

            final Animator finished = Animator.play(10_000, Easing.LINEAR, value -> { });
            assertTrue(FrameClock.shared().isTicking());
            finished.finish();
            assertFalse(FrameClock.shared().isTicking());
        });
    }

    @Test
    void animationsCanStartAndStopOthersFromInsideAFrame() throws Exception {
        final AtomicInteger framesOfA = new AtomicInteger();
        final AtomicInteger framesOfB = new AtomicInteger();
        final AtomicInteger framesOfBWhenCancelled = new AtomicInteger(-1);
        final AtomicReference<Animator> b = new AtomicReference<>();
        final CountDownLatch c = new CountDownLatch(1);
        final CountDownLatch d = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            // A is added first, so on each tick it runs before B: cancelling B from A's frame
            // must stop B within that same tick.
            Animator.play(100, Easing.LINEAR, value -> {
                if (framesOfA.incrementAndGet() == 2) {
                    b.get().cancel();
                    framesOfBWhenCancelled.set(framesOfB.get());
                    Animator.play(60, Easing.LINEAR, ignored -> { }, c::countDown);
                }
            }, () -> Animator.play(60, Easing.LINEAR, ignored -> { }, d::countDown));
            b.set(Animator.play(10_000, Easing.LINEAR, value -> framesOfB.incrementAndGet()));
        });

        assertTrue(c.await(5, TimeUnit.SECONDS));
        assertTrue(d.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(framesOfBWhenCancelled.get(), framesOfB.get());
            assertFalse(b.get().isRunning());
            assertFalse(FrameClock.shared().isTicking());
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
