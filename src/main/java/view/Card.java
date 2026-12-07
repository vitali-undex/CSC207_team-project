package view;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * A white panel with rounded corners and a thin border, the building block of
 * every page.
 */
public class Card extends JPanel {

    /** The card's fill. */
    public static final Color SURFACE = Color.WHITE;

    /** The card's outline. */
    public static final Color OUTLINE = new Color(0xE6E8EF);

    private static final int ARC = 16;
    private static final int PADDING = 18;

    /**
     * Creates a card with the usual padding.
     *
     * @param layout how the card lays out what goes in it
     */
    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBackground(SURFACE);
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g.setColor(OUTLINE);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g.dispose();
    }
}
