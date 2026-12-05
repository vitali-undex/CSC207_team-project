package view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayer;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.plaf.LayerUI;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The main window's frame: a dark sidebar with one item per page, and the
 * selected page on the right with its title and subtitle above it.
 *
 * <p>Changing page is animated: the sidebar's highlight slides to the new item,
 * the old page fades out, and the new page fades in while rising into place.
 */
public class AppShell extends JPanel {

    /** The grey behind the pages. */
    public static final Color PAGE = new Color(0xF6F7FB);

    private static final Color SIDEBAR = new Color(0x0F172A);
    private static final Color NAV_TEXT = new Color(0x94A3B8);
    private static final Color NAV_SELECTED = new Color(0x1E293B);
    private static final Color ACCENT = new Color(0x6366F1);
    private static final Color TITLE = new Color(0x0F172A);
    private static final Color MUTED = new Color(0x64748B);
    private static final int SIDEBAR_WIDTH = 236;
    private static final int GAP = 8;
    private static final int PAGE_PADDING = 28;
    private static final int NAV_HEIGHT = 40;
    private static final int LOGO_SIZE = 34;
    private static final float TITLE_SIZE = 26f;
    private static final float APP_NAME_SIZE = 15f;
    private static final float SMALL_SIZE = 12f;
    private static final int HIGHLIGHT_SLIDE_MILLIS = 220;

    private final CardLayout pages = new CardLayout();
    private final JPanel pageArea = new JPanel(pages);
    private final PageTransition transition = new PageTransition();
    private final JLayer<JComponent> pageLayer = new JLayer<>(pageArea, transition);
    private final NavPanel nav = new NavPanel();
    private final JPanel contentArea = new JPanel(new BorderLayout());
    private final Map<String, NavItem> navItems = new LinkedHashMap<>();
    private final Map<String, JPanel> pageBodies = new LinkedHashMap<>();
    private String currentPage;

    /**
     * Creates the frame with no pages yet.
     *
     * @param appName the name at the top of the sidebar
     * @param footer  a short line at the bottom of the sidebar
     */
    public AppShell(String appName, String footer) {
        super(new BorderLayout());
        pageArea.setBackground(PAGE);
        contentArea.setBackground(PAGE);
        contentArea.add(pageLayer, BorderLayout.CENTER);
        add(sidebar(appName, footer), BorderLayout.WEST);
        add(contentArea, BorderLayout.CENTER);
    }

    /** Adds the account action above every page, independent of navigation. */
    public void setConnectionControl(JComponent control) {
        contentArea.add(control, BorderLayout.NORTH);
        contentArea.revalidate();
        contentArea.repaint();
    }

    /**
     * Adds a page and its sidebar item. The first page added is shown first.
     *
     * @param name     the page's name, shown in the sidebar and as its title
     * @param subtitle one line under the title saying what the page is for
     * @param body     what the page shows
     * @param inCard   true to put the body on a white card, false if it draws its own surface
     */
    public void addPage(String name, String subtitle, JComponent body, boolean inCard) {
        final JLabel title = new JLabel(name);
        title.setFont(title.getFont().deriveFont(Font.BOLD, TITLE_SIZE));
        title.setForeground(TITLE);
        final JLabel caption = new JLabel(subtitle);
        caption.setForeground(MUTED);
        final JPanel header = new JPanel(new BorderLayout(0, GAP / 2));
        header.setOpaque(false);
        header.add(title, BorderLayout.NORTH);
        header.add(caption, BorderLayout.CENTER);

        final JPanel page = new JPanel(new BorderLayout(0, PAGE_PADDING * 2 / 3));
        page.setBackground(PAGE);
        page.setBorder(BorderFactory.createEmptyBorder(PAGE_PADDING, PAGE_PADDING + GAP,
                PAGE_PADDING, PAGE_PADDING + GAP));
        page.add(header, BorderLayout.NORTH);
        final JPanel bodyArea;
        if (inCard) {
            bodyArea = new Card(new BorderLayout());
        }
        else {
            bodyArea = new JPanel(new BorderLayout());
            bodyArea.setOpaque(false);
        }
        bodyArea.add(body, BorderLayout.CENTER);
        page.add(bodyArea, BorderLayout.CENTER);
        pageBodies.put(name, bodyArea);
        pageArea.add(page, name);

        final NavItem item = new NavItem(name);
        item.addActionListener(event -> showPage(name));
        navItems.put(name, item);
        nav.add(item);
        nav.add(Box.createVerticalStrut(GAP / 2));
        if (currentPage == null) {
            showPage(name);
        }
    }

    /**
     * Shows a page and highlights its sidebar item. When the window is on screen,
     * the change is animated.
     *
     * @param name the page's name
     */
    public void showPage(String name) {
        final boolean animate = currentPage != null && !currentPage.equals(name)
                && pageArea.isShowing() && pageArea.getWidth() > 0 && pageArea.getHeight() > 0;
        if (animate) {
            transition.captureOutgoing(pageArea);
        }
        pages.show(pageArea, name);
        currentPage = name;
        for (Map.Entry<String, NavItem> entry : navItems.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(name));
        }
        nav.highlight(navItems.get(name));
        if (animate) {
            transition.play(pageArea);
        }
        repaint();
    }

    /** Replaces a page's body while retaining its title and navigation entry. */
    public void replacePage(String name, JComponent body) {
        final JPanel bodyArea = pageBodies.get(name);
        if (bodyArea == null) {
            throw new IllegalArgumentException("No page named " + name + '.');
        }
        bodyArea.removeAll();
        bodyArea.add(body, BorderLayout.CENTER);
        bodyArea.revalidate();
        bodyArea.repaint();
    }

    /**
     * Returns the page on screen.
     *
     * @return its name, or null if no page was added
     */
    public String getCurrentPage() {
        return currentPage;
    }

    JButton getNavItem(String name) {
        return navItems.get(name);
    }

    private JComponent sidebar(String appName, String footer) {
        final JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(PAGE_PADDING - GAP, GAP * 2,
                PAGE_PADDING - GAP, GAP * 2));

        final JLabel logo = new JLabel("Q", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics graphics) {
                final Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(ACCENT);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), GAP * 2, GAP * 2);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, APP_NAME_SIZE + 2));
        final Dimension logoSize = new Dimension(LOGO_SIZE, LOGO_SIZE);
        logo.setPreferredSize(logoSize);
        logo.setMaximumSize(logoSize);
        final JLabel name = new JLabel(appName);
        name.setForeground(Color.WHITE);
        name.setFont(name.getFont().deriveFont(Font.BOLD, APP_NAME_SIZE));
        final JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));
        brand.add(logo);
        brand.add(Box.createHorizontalStrut(GAP + 2));
        brand.add(name);
        brand.setBorder(BorderFactory.createEmptyBorder(0, GAP / 2, PAGE_PADDING, 0));

        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        final JLabel menu = new JLabel("MENU");
        menu.setForeground(NAV_TEXT);
        menu.setFont(menu.getFont().deriveFont(Font.BOLD, SMALL_SIZE - 1));
        menu.setBorder(BorderFactory.createEmptyBorder(0, GAP + 4, GAP, 0));
        nav.add(menu);

        final JLabel footnote = new JLabel(footer);
        footnote.setForeground(NAV_TEXT);
        footnote.setFont(footnote.getFont().deriveFont(SMALL_SIZE));
        footnote.setBorder(BorderFactory.createEmptyBorder(0, GAP + 4, 0, 0));

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(nav, BorderLayout.CENTER);
        sidebar.add(footnote, BorderLayout.SOUTH);
        return sidebar;
    }

    /**
     * Returns how many device pixels the component's screen uses per Swing pixel, so
     * snapshots stay sharp on scaled displays.
     */
    private static AffineTransform deviceScale(GraphicsConfiguration configuration) {
        if (configuration == null) {
            return new AffineTransform();
        }
        final AffineTransform transform = configuration.getDefaultTransform();
        return AffineTransform.getScaleInstance(transform.getScaleX(), transform.getScaleY());
    }

    /** Returns how many device pixels a length of Swing pixels covers, rounded up. */
    private static int deviceSize(int size, double scale) {
        return Math.max(1, (int) Math.ceil(size * scale));
    }

    /**
     * Takes a picture of a component at its screen's resolution, so drawing it back at 1:1
     * device pixels looks exactly like the component itself.
     */
    private static BufferedImage snapshot(JComponent area) {
        final AffineTransform scale = deviceScale(area.getGraphicsConfiguration());
        final BufferedImage picture = new BufferedImage(
                deviceSize(area.getWidth(), scale.getScaleX()),
                deviceSize(area.getHeight(), scale.getScaleY()), BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = picture.createGraphics();
        g.transform(scale);
        area.paint(g);
        g.dispose();
        return picture;
    }

    /**
     * Draws one transition frame on graphics that work in device pixels: the page background,
     * then the frame's picture at its opacity and offset.
     *
     * @param g            graphics in device pixels, with no scale
     * @param deviceWidth  the width to fill, in device pixels
     * @param deviceHeight the height to fill, in device pixels
     * @param frame        which picture to draw, how opaque and how far below its place
     * @param outgoing     the picture of the old page
     * @param incoming     the picture of the new page
     */
    static void drawFrame(Graphics2D g, int deviceWidth, int deviceHeight, FadeThrough frame,
                          BufferedImage outgoing, BufferedImage incoming) {
        g.setColor(PAGE);
        g.fillRect(0, 0, deviceWidth, deviceHeight);
        g.setComposite(AlphaComposite.SrcOver.derive(frame.getOpacity()));
        g.drawImage(frame.showsIncoming() ? incoming : outgoing, 0, frame.getOffsetY(), null);
    }

    /**
     * Fades the old page out, then the new page in while it rises into place (see
     * {@link FadeThrough}). Both pages are pictures taken once, and each frame draws one of them
     * at 1:1 device pixels without painting the live page, so a frame costs one blend. A JLayer
     * paints over the whole page area, so the pages themselves don't know about the animation.
     */
    private final class PageTransition extends LayerUI<JComponent> {

        private BufferedImage outgoing;
        private BufferedImage incoming;
        private double progress = 1;
        private Animator animator;

        /**
         * Takes a picture of what is on screen before the page changes. If a transition is still
         * playing, that is its current frame, so a fast second click doesn't jump.
         */
        void captureOutgoing(JComponent area) {
            if (animator != null && animator.isRunning() && outgoing != null && incoming != null) {
                final BufferedImage current = new BufferedImage(outgoing.getWidth(),
                        outgoing.getHeight(), BufferedImage.TYPE_INT_RGB);
                final Graphics2D g = current.createGraphics();
                drawFrame(g, current.getWidth(), current.getHeight(), FadeThrough.at(progress,
                        deviceScale(area.getGraphicsConfiguration()).getScaleY()), outgoing,
                        incoming);
                g.dispose();
                animator.cancel();
                outgoing = current;
            }
            else {
                outgoing = snapshot(area);
            }
        }

        /** Takes a picture of the page now showing and plays the fade-through to it. */
        void play(JComponent area) {
            // The new card may not be laid out yet; the picture must match the live page.
            area.validate();
            incoming = snapshot(area);
            progress = 0;
            animator = Animator.play(FadeThrough.DURATION_MILLIS, Easing.LINEAR, value -> {
                progress = value;
                pageLayer.repaint();
            }, () -> {
                outgoing = null;
                incoming = null;
                progress = 1;
                pageLayer.repaint();
            });
        }

        @Override
        public void paint(Graphics graphics, JComponent layer) {
            if (outgoing == null || incoming == null) {
                super.paint(graphics, layer);
                return;
            }
            final AffineTransform transform = ((Graphics2D) graphics).getTransform();
            final FadeThrough frame = FadeThrough.at(progress, transform.getScaleY());
            final Graphics2D g = (Graphics2D) graphics.create();
            // Keep the position, drop the scale: the pictures are already at device resolution.
            g.setTransform(AffineTransform.getTranslateInstance(transform.getTranslateX(),
                    transform.getTranslateY()));
            drawFrame(g, deviceSize(layer.getWidth(), transform.getScaleX()),
                    deviceSize(layer.getHeight(), transform.getScaleY()), frame, outgoing,
                    incoming);
            g.dispose();
        }
    }

    /**
     * The sidebar's list of items. It draws the highlight behind the selected item
     * itself, so the highlight can slide from one item to the next.
     */
    private static final class NavPanel extends JPanel {

        private NavItem target;
        private double fromY;
        private double progress = 1;
        private Animator animator;

        /** Moves the highlight to the item, sliding it there if the sidebar is on screen. */
        void highlight(NavItem item) {
            if (item == target) {
                return;
            }
            final boolean slide = target != null && isShowing();
            if (target != null) {
                fromY = currentY();
            }
            target = item;
            if (animator != null) {
                animator.cancel();
            }
            if (slide) {
                animator = Animator.play(HIGHLIGHT_SLIDE_MILLIS, Easing.EASE_OUT_CUBIC, value -> {
                    progress = value;
                    repaint();
                });
            }
            else {
                progress = 1;
                repaint();
            }
        }

        private double currentY() {
            return fromY + (target.getY() - fromY) * progress;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (target == null) {
                return;
            }
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Pure strokes keep the fractional position instead of snapping it to a pixel.
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            final double x = target.getX();
            final double y = currentY();
            final double width = target.getWidth();
            final double height = target.getHeight();
            g.setColor(NAV_SELECTED);
            g.fill(new RoundRectangle2D.Double(x, y, width, height, GAP * 2, GAP * 2));
            g.setColor(ACCENT);
            g.fill(new RoundRectangle2D.Double(x, y + GAP, GAP / 2, height - GAP * 2,
                    GAP / 2, GAP / 2));
            g.dispose();
        }
    }

    /** One sidebar item: text on a rounded highlight when under the mouse. */
    private static final class NavItem extends JButton {

        private boolean selected;

        NavItem(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(NAV_TEXT);
            setFont(getFont().deriveFont(Font.BOLD, APP_NAME_SIZE - 1));
            setBorder(BorderFactory.createEmptyBorder(0, GAP + 4, 0, GAP));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, NAV_HEIGHT));
            setPreferredSize(new Dimension(SIDEBAR_WIDTH - GAP * 4, NAV_HEIGHT));
        }

        @Override
        public void setSelected(boolean isSelected) {
            selected = isSelected;
            setForeground(isSelected ? Color.WHITE : NAV_TEXT);
        }

        @Override
        public boolean isSelected() {
            return selected;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            // The selected item's highlight is drawn by the NavPanel, so it can slide.
            if (!selected && getModel().isRollover()) {
                final Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(NAV_SELECTED);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), GAP * 2, GAP * 2);
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }
}
