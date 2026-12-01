package view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The main window's frame: a dark sidebar with one item per page, and the
 * selected page on the right with its title and subtitle above it.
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

    private final CardLayout pages = new CardLayout();
    private final JPanel pageArea = new JPanel(pages);
    private final JPanel contentArea = new JPanel(new BorderLayout());
    private final JPanel nav = new JPanel();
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
        contentArea.add(pageArea, BorderLayout.CENTER);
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
     * Shows a page and highlights its sidebar item.
     *
     * @param name the page's name
     */
    public void showPage(String name) {
        pages.show(pageArea, name);
        currentPage = name;
        for (Map.Entry<String, NavItem> entry : navItems.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(name));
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

    /** One sidebar item: text on a rounded highlight when selected or under the mouse. */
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
            if (selected || getModel().isRollover()) {
                final Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(NAV_SELECTED);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), GAP * 2, GAP * 2);
                if (selected) {
                    g.setColor(ACCENT);
                    g.fillRoundRect(0, GAP, GAP / 2, getHeight() - GAP * 2, GAP / 2, GAP / 2);
                }
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }
}
