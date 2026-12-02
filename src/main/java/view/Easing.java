package view;

/**
 * How an animation speeds up and slows down. Each easing turns the share of the
 * animation's time that has passed into how far along it should look, both from
 * 0 to 1. Animations take an easing as a strategy, so a new curve is one new
 * constant and no animation changes.
 */
@FunctionalInterface
public interface Easing {

    /** Moves at the same speed throughout. */
    Easing LINEAR = progress -> progress;

    /** Starts fast and settles gently: for things arriving on screen. */
    Easing EASE_OUT_CUBIC = progress -> 1 - Math.pow(1 - progress, 3);

    /** Starts and ends gently: for things leaving the screen. */
    Easing EASE_IN_OUT_CUBIC = progress -> {
        if (progress < 0.5) {
            return 4 * progress * progress * progress;
        }
        return 1 - Math.pow(-2 * progress + 2, 3) / 2;
    };

    /**
     * Returns how far along the animation should look.
     *
     * @param progress the share of the animation's time that has passed, from 0 to 1
     * @return how far along it should look, 0 at the start and 1 at the end
     */
    double apply(double progress);
}
