package view;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * A short confirmation, such as "Added to your calendar", that rises and fades
 * in, stays for a moment, then fades out.
 */
public class Toast extends JComponent {

    private static final Color FILL = new Color(0x0F172A);
    private static final Color TEXT = Color.WHITE;
    private static final int PADDING_X = 14;
    private static final int PADDING_Y = 8;
    private static final int ARC = 12;
    private static final int RISE = 8;
    private static final int FADE_IN_MILLIS = 240;
    private static final int STAY_MILLIS = 3200;
    private static final int FADE_OUT_MILLIS = 500;

    private final Timer stay = new Timer(STAY_MILLIS, event -> fadeOut());
    private String message = "";
    private double opacity;
    private Animator animator;

    /** Creates a toast with nothing to show yet. */
    public Toast() {
        setOpaque(false);
        setFont(UIManager.getFont("Label.font").deriveFont(Font.BOLD));
        stay.setRepeats(false);
    }

    /**
     * Shows a message, replacing the one on screen. Off screen, for example in
     * tests, it appears at once and stays.
     *
     * @param text the message
     */
    public void showMessage(String text) {
        message = text;
        stopAnimating();
        revalidate();
        if (isShowing()) {
            animator = Animator.play(FADE_IN_MILLIS, Easing.EASE_OUT_CUBIC, value -> {
                opacity = value;
                repaint();
            }, stay::restart);
        }
        else {
            opacity = 1;
            repaint();
        }
    }

    /**
     * Returns the message last shown.
     *
     * @return the message, or an empty string if there was none
     */
    public String getMessage() {
        return message;
    }

    /**
     * Returns how visible the toast is.
     *
     * @return 0 when hidden, 1 when fully shown
     */
    public double getOpacity() {
        return opacity;
    }

    @Override
    public Dimension getPreferredSize() {
        final FontMetrics metrics = getFontMetrics(getFont());
        final int width = message.isEmpty() ? 0 : metrics.stringWidth(message) + PADDING_X * 2;
        return new Dimension(width, metrics.getHeight() + PADDING_Y * 2 + RISE);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (opacity <= 0 || message.isEmpty()) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(AlphaComposite.SrcOver.derive((float) opacity));
        g.translate(0, (int) Math.round((1 - opacity) * RISE));
        final int height = getHeight() - RISE;
        g.setColor(FILL);
        g.fillRoundRect(0, 0, getWidth() - 1, height, ARC, ARC);
        g.setFont(getFont());
        final FontMetrics metrics = g.getFontMetrics();
        g.setColor(TEXT);
        g.drawString(message, PADDING_X, (height - metrics.getHeight()) / 2 + metrics.getAscent());
        g.dispose();
    }

    private void fadeOut() {
        animator = Animator.play(FADE_OUT_MILLIS, Easing.EASE_IN_OUT_CUBIC, value -> {
            opacity = 1 - value;
            repaint();
        });
    }

    private void stopAnimating() {
        stay.stop();
        if (animator != null) {
            animator.cancel();
        }
    }
}
