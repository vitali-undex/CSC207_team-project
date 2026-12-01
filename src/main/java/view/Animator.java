package view;

import javax.swing.Timer;
import java.util.function.DoubleConsumer;

/**
 * Plays one short animation. A javax.swing.Timer calls the frame about 60 times a
 * second with the eased progress from 0 to 1, so every frame runs on the Swing
 * thread and may change components. Views only say what each frame looks like.
 */
public final class Animator {

    private static final int FRAME_MILLIS = 16;
    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final Timer timer;
    private final long durationNanos;
    private final Easing easing;
    private final DoubleConsumer frame;
    private final Runnable whenDone;
    private final long startNanos;

    private Animator(int durationMillis, Easing easing, DoubleConsumer frame, Runnable whenDone) {
        this.durationNanos = Math.max(1, durationMillis) * NANOS_PER_MILLI;
        this.easing = easing;
        this.frame = frame;
        this.whenDone = whenDone;
        this.startNanos = System.nanoTime();
        timer = new Timer(FRAME_MILLIS, event -> step());
        timer.setCoalesce(true);
    }

    /**
     * Starts an animation. Call it on the Swing thread. The first frame runs
     * straight away with progress 0.
     *
     * @param durationMillis how long the animation lasts
     * @param easing         how it speeds up and slows down
     * @param frame          draws one frame for the given progress, from 0 to 1
     * @return the running animation
     */
    public static Animator play(int durationMillis, Easing easing, DoubleConsumer frame) {
        return play(durationMillis, easing, frame, () -> {});
    }

    /**
     * Starts an animation. Call it on the Swing thread. The first frame runs
     * straight away with progress 0, and the last with progress 1, followed by
     * whenDone.
     *
     * @param durationMillis how long the animation lasts
     * @param easing         how it speeds up and slows down
     * @param frame          draws one frame for the given progress, from 0 to 1
     * @param whenDone       runs once after the last frame
     * @return the running animation
     */
    public static Animator play(int durationMillis, Easing easing, DoubleConsumer frame,
                                Runnable whenDone) {
        final Animator animator = new Animator(durationMillis, easing, frame, whenDone);
        frame.accept(easing.apply(0));
        animator.timer.start();
        return animator;
    }

    /**
     * Returns whether the animation is still playing.
     *
     * @return true until the last frame has run or the animation was stopped
     */
    public boolean isRunning() {
        return timer.isRunning();
    }

    /** Jumps to the end: if the animation is still playing, runs the last frame and whenDone. */
    public void finish() {
        if (timer.isRunning()) {
            timer.stop();
            frame.accept(easing.apply(1));
            whenDone.run();
        }
    }

    /** Stops the animation where it is, without the last frame or whenDone. */
    public void cancel() {
        timer.stop();
    }

    private void step() {
        final double elapsed = (System.nanoTime() - startNanos) / (double) durationNanos;
        if (elapsed >= 1) {
            finish();
        }
        else {
            frame.accept(easing.apply(elapsed));
        }
    }
}
