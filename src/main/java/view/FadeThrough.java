package view;

/**
 * One frame of the page fade-through. The old page fades out over the plain page background
 * during the first part of the transition; then the new page fades in and rises into place. Only
 * one page's picture shows in any frame, so each frame blends one picture, and the rise is counted
 * in whole device pixels so it doesn't jitter on scaled displays.
 */
final class FadeThrough {

    /** How long a page switch takes. */
    static final int DURATION_MILLIS = 280;

    /** The share of the transition during which the old page fades out. */
    static final double OUTGOING_SHARE = 0.3;

    /** How far below its place the new page starts, in logical pixels. */
    static final int RISE = 14;

    private final boolean incoming;
    private final float opacity;
    private final int offsetY;

    private FadeThrough(boolean incoming, float opacity, int offsetY) {
        this.incoming = incoming;
        this.opacity = opacity;
        this.offsetY = offsetY;
    }

    /**
     * Returns the frame at a point in the transition.
     *
     * @param progress    how much of the transition's time has passed, from 0 to 1; values outside
     *                    that range are treated as 0 or 1
     * @param deviceScale device pixels per logical pixel, such as 1.5 at 150% display scale
     * @return the frame
     */
    static FadeThrough at(double progress, double deviceScale) {
        final double time = Math.min(1, Math.max(0, progress));
        if (time < OUTGOING_SHARE) {
            return new FadeThrough(false, (float) (1 - time / OUTGOING_SHARE), 0);
        }
        final double eased = Easing.EASE_OUT_CUBIC.apply(
                (time - OUTGOING_SHARE) / (1 - OUTGOING_SHARE));
        return new FadeThrough(true, (float) eased,
                (int) Math.round((1 - eased) * RISE * deviceScale));
    }

    /**
     * Returns which page's picture this frame shows.
     *
     * @return true for the new page, false for the old one
     */
    boolean showsIncoming() {
        return incoming;
    }

    /**
     * Returns how opaque the picture is.
     *
     * @return 0 for invisible, 1 for fully shown
     */
    float getOpacity() {
        return opacity;
    }

    /**
     * Returns how far below its place the picture is drawn.
     *
     * @return the distance in device pixels
     */
    int getOffsetY() {
        return offsetY;
    }
}
