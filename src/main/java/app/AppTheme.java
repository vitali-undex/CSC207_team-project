package app;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.UIManager;
import java.awt.Dimension;
import java.util.Map;

/**
 * The app's look: FlatLaf with rounded corners and a blue accent. It only
 * changes how Swing draws things, so no view, presenter or use case changes.
 */
final class AppTheme {

    private static final int ARC = 10;
    private static final int TAB_HEIGHT = 38;

    private AppTheme() {
    }

    /**
     * Sets the look for every window. Call it before creating any Swing component.
     */
    static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#2459A8"));
        FlatMacLightLaf.setup();
        UIManager.put("Component.arc", ARC);
        UIManager.put("Button.arc", ARC);
        UIManager.put("TextComponent.arc", ARC);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("TabbedPane.tabHeight", TAB_HEIGHT);
        UIManager.put("TabbedPane.showTabSeparators", false);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
    }
}
