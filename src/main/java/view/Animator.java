package view;

import java.util.function.DoubleConsumer;

/**
 * Plays one short animation. The shared {@link FrameClock} calls the frame about 60 times a
 * second with the eased progress from 0 to 1, so every frame runs on the Swing thread, may change
 * components, and lands on the same tick as every other running animation. Views only say what
 * each frame looks like.
 */
public final class Animator {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final long durationNanos;
    private final Easing easing;
    private final DoubleConsumer frame;
    private final Runnable whenDone;
    private final long startNanos;
    private boolean running;

    private Animator(int durationMillis, Easing easing, DoubleConsumer frame, Runnable whenDone) {
        this.durationNanos = Math.max(1, durationMillis) * NANOS_PER_MILLI;
        this.easing = easing;
        this.frame = frame;
        this.whenDone = whenDone;
        this.startNanos = System.nanoTime();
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
        animator.running = true;
        FrameClock.shared().add(animator);
        return animator;
    }

    /**
     * Returns whether the animation is still playing.
     *
     * @return true until the last frame has run or the animation was stopped
     */
    public boolean isRunning() {
        return running;
    }

    /** Jumps to the end: if the animation is still playing, runs the last frame and whenDone. */
    public void finish() {
        if (running) {
            stop();
            frame.accept(easing.apply(1));
            whenDone.run();
        }
    }

    /** Stops the animation where it is, without the last frame or whenDone. */
    public void cancel() {
        stop();
    }

    /**
     * Moves the animation to the given moment. The frame clock calls this once per tick.
     *
     * @param nowNanos the tick's time, from System.nanoTime()
     */
    void advance(long nowNanos) {
        if (!running) {
            return;
        }
        final double elapsed = Math.max(0, nowNanos - startNanos) / (double) durationNanos;
        if (elapsed >= 1) {
            finish();
        }
        else {
            frame.accept(easing.apply(elapsed));
        }
    }

    private void stop() {
        running = false;
        FrameClock.shared().remove(this);
    }
}
