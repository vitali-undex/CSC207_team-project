package view;

import javax.swing.Timer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The one Swing timer that moves every running animation. All animations advance on the same
 * tick, so each frame of the window is one paint pass, and the timer stops when nothing is
 * animating.
 */
final class FrameClock {

    /**
     * How often the clock asks to tick. It stays under Windows' 15.6 ms timer tick, so Windows
     * ticks it about 64 times a second; with 16 ms it would wait for two ticks and run at about
     * 32. Systems with finer timers tick it about 83 times a second.
     */
    static final int FRAME_MILLIS = 12;

    private static final FrameClock SHARED = new FrameClock();

    private final Set<Animator> running = new LinkedHashSet<>();
    private final Timer timer = new Timer(FRAME_MILLIS, event -> tick());
    private long tick;

    private FrameClock() {
        timer.setCoalesce(true);
    }

    /**
     * Returns the clock every animation shares.
     *
     * @return the clock
     */
    static FrameClock shared() {
        return SHARED;
    }

    /**
     * Starts moving an animation on every tick, and starts ticking if the clock was idle.
     *
     * @param animator the animation
     */
    void add(Animator animator) {
        running.add(animator);
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    /**
     * Stops moving an animation, and stops ticking when no animation is left.
     *
     * @param animator the animation
     */
    void remove(Animator animator) {
        running.remove(animator);
        if (running.isEmpty()) {
            timer.stop();
        }
    }

    /**
     * Returns whether the clock is ticking.
     *
     * @return true while at least one animation is running
     */
    boolean isTicking() {
        return timer.isRunning();
    }

    /**
     * Returns how many times the clock has ticked, so tests can tell ticks apart.
     *
     * @return the number of ticks so far
     */
    long getTick() {
        return tick;
    }

    /**
     * Moves every running animation to the same moment. It goes through a copy, so an animation
     * may start, finish or cancel others while the clock is ticking.
     */
    private void tick() {
        tick++;
        final long now = System.nanoTime();
        for (Animator animator : new ArrayList<>(running)) {
            animator.advance(now);
        }
    }
}
