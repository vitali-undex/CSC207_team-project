package app;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.Map;

/**
 * The app's look: FlatLaf with the Inter font, an indigo accent, white surfaces
 * and soft table styling. It only changes how Swing draws things, so no view,
 * presenter or use case changes.
 */
final class AppTheme {

    private static final int ARC = 10;
    private static final int ROW_HEIGHT = 34;
    private static final int HEADER_HEIGHT = 36;
    private static final int SCROLL_BAR_WIDTH = 10;
    private static final Color SURFACE = Color.WHITE;
    private static final Color LINE = new Color(0xEEF0F5);
    private static final Color SELECTION = new Color(0xEEF2FF);
    private static final Color SELECTION_TEXT = new Color(0x1E1B4B);

    private AppTheme() {
    }

    /**
     * Sets the look for every window. Call it before creating any Swing component.
     */
    static void install() {
        FlatInterFont.install();
        FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
        FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
        FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#4F46E5"));
        FlatLightLaf.setup();

        UIManager.put("Panel.background", SURFACE);
        UIManager.put("Component.arc", ARC);
        UIManager.put("Button.arc", ARC);
        UIManager.put("TextComponent.arc", ARC);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.width", SCROLL_BAR_WIDTH);
        UIManager.put("ScrollBar.thumbArc", Integer.MAX_VALUE);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("SplitPane.background", SURFACE);
        UIManager.put("TextArea.inactiveBackground", SURFACE);
        UIManager.put("Table.rowHeight", ROW_HEIGHT);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", LINE);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.selectionBackground", SELECTION);
        UIManager.put("Table.selectionForeground", SELECTION_TEXT);
        UIManager.put("Table.selectionInactiveBackground", SELECTION);
        UIManager.put("Table.selectionInactiveForeground", SELECTION_TEXT);
        UIManager.put("TableHeader.background", SURFACE);
        UIManager.put("TableHeader.height", HEADER_HEIGHT);
        UIManager.put("TableHeader.separatorColor", SURFACE);
        UIManager.put("TableHeader.bottomSeparatorColor", LINE);
        UIManager.put("List.selectionBackground", SELECTION);
        UIManager.put("List.selectionForeground", SELECTION_TEXT);
        UIManager.put("List.selectionInactiveBackground", SELECTION);
        UIManager.put("List.selectionInactiveForeground", SELECTION_TEXT);
    }
}
