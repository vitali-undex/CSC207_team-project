package view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the frames of the page fade-through, at Henry's 150% display scale unless noted. */
class FadeThroughTest {

    private static final double SCALE = 1.5;
    private static final float CLOSE = 1e-6f;

    @Test
    void startsWithTheOldPageFullyShown() {
        final FadeThrough frame = FadeThrough.at(0, SCALE);

        assertFalse(frame.showsIncoming());
        assertEquals(1.0f, frame.getOpacity(), CLOSE);
        assertEquals(0, frame.getOffsetY());
    }

    @Test
    void oldPageFadesOutLinearly() {
        final FadeThrough frame = FadeThrough.at(0.15, SCALE);

        assertFalse(frame.showsIncoming());
        assertEquals(0.5f, frame.getOpacity(), CLOSE);
        assertEquals(0, frame.getOffsetY());
    }

    @Test
    void newPageStartsInvisibleAndLowered() {
        final FadeThrough frame = FadeThrough.at(0.3, SCALE);

        assertTrue(frame.showsIncoming());
        assertEquals(0.0f, frame.getOpacity(), CLOSE);
        assertEquals(21, frame.getOffsetY());
    }

    @Test
    void newPageRisesWithEaseOut() {
        final FadeThrough frame = FadeThrough.at(0.65, SCALE);

        assertTrue(frame.showsIncoming());
        assertEquals(0.875f, frame.getOpacity(), CLOSE);
        assertEquals(3, frame.getOffsetY());
    }

    @Test
    void endsWithTheNewPageInPlace() {
        final FadeThrough frame = FadeThrough.at(1, SCALE);

        assertTrue(frame.showsIncoming());
        assertEquals(1.0f, frame.getOpacity(), CLOSE);
        assertEquals(0, frame.getOffsetY());
    }

    @Test
    void progressOutsideZeroToOneIsClamped() {
        assertSameFrame(FadeThrough.at(0, SCALE), FadeThrough.at(-0.5, SCALE));
        assertSameFrame(FadeThrough.at(1, SCALE), FadeThrough.at(1.7, SCALE));
    }

    @Test
    void offsetsAreWholeDevicePixelsAtFractionalScales() {
        for (double scale : new double[]{1.25, 1.75}) {
            final int highest = (int) Math.round(FadeThrough.RISE * scale);
            int previous = highest;
            for (int step = 30; step <= 100; step++) {
                final int offset = FadeThrough.at(step / 100.0, scale).getOffsetY();
                assertTrue(offset >= 0 && offset <= highest,
                        "offset " + offset + " at scale " + scale);
                assertTrue(offset <= previous, "moved back down at step " + step);
                previous = offset;
            }
        }
        assertEquals(18, Math.round(FadeThrough.RISE * 1.25));
        assertEquals(25, Math.round(FadeThrough.RISE * 1.75));
    }

    @Test
    void riseScalesWithTheDisplay() {
        assertEquals(28, FadeThrough.at(0.3, 2.0).getOffsetY());
    }

    private static void assertSameFrame(FadeThrough expected, FadeThrough actual) {
        assertEquals(expected.showsIncoming(), actual.showsIncoming());
        assertEquals(expected.getOpacity(), actual.getOpacity(), CLOSE);
        assertEquals(expected.getOffsetY(), actual.getOffsetY());
    }
}
