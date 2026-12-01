package view;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppShellTest {

    private static void onSwingThread(Runnable test) throws Throwable {
        try {
            SwingUtilities.invokeAndWait(test);
        }
        catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }

    @Test
    void showsTheFirstPageAndSwitchesFromTheSidebar() throws Throwable {
        onSwingThread(() -> {
            AppShell shell = new AppShell("Quercus Tracker", "CSC207 team project");
            assertNull(shell.getCurrentPage());

            shell.addPage("Calendar", "Every deadline", new JLabel("calendar"), false);
            shell.addPage("Grades", "Your grades", new JLabel("grades"), true);
            assertEquals("Calendar", shell.getCurrentPage());
            assertTrue(shell.getNavItem("Calendar").isSelected());

            JButton grades = shell.getNavItem("Grades");
            grades.doClick();
            assertEquals("Grades", shell.getCurrentPage());
            assertTrue(grades.isSelected());
            assertFalse(shell.getNavItem("Calendar").isSelected());
        });
    }

    @Test
    void paintsTheSidebarCardsAndHighlights() throws Throwable {
        onSwingThread(() -> {
            AppShell shell = new AppShell("Quercus Tracker", "CSC207 team project");
            shell.addPage("Calendar", "Every deadline", new JLabel("calendar"), true);
            shell.addPage("Grades", "Your grades", new JLabel("grades"), true);
            shell.getNavItem("Grades").getModel().setRollover(true);
            shell.setSize(1000, 700);
            shell.doLayout();
            layoutAll(shell);

            BufferedImage image = new BufferedImage(1000, 700, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            shell.printAll(g);
            g.dispose();

            assertEquals(AppShell.PAGE.getRGB(), image.getRGB(990, 690));
        });
    }

    @Test
    void drawFrameFadesTheOldPageOverThePageBackground() {
        final BufferedImage target = new BufferedImage(4, 40, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = target.createGraphics();

        AppShell.drawFrame(g, 4, 40, FadeThrough.at(0.15, 1.0), filled(Color.RED), filled(Color.BLUE));
        g.dispose();

        assertCloseTo(mix(Color.RED, AppShell.PAGE, 0.5), target.getRGB(0, 0));
        assertCloseTo(mix(Color.RED, AppShell.PAGE, 0.5), target.getRGB(3, 39));
    }

    @Test
    void drawFrameShowsTheNewPageBelowItsPlace() {
        // At 65%, the new page is 87.5% opaque and 2 pixels below its place at scale 1.
        final BufferedImage target = new BufferedImage(4, 40, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = target.createGraphics();

        AppShell.drawFrame(g, 4, 40, FadeThrough.at(0.65, 1.0), filled(Color.RED), filled(Color.BLUE));
        g.dispose();

        assertCloseTo(AppShell.PAGE, target.getRGB(0, 1));
        assertCloseTo(mix(Color.BLUE, AppShell.PAGE, 0.875), target.getRGB(0, 2));
    }

    private static BufferedImage filled(Color color) {
        final BufferedImage image = new BufferedImage(4, 40, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 4, 40);
        g.dispose();
        return image;
    }

    private static Color mix(Color top, Color bottom, double opacity) {
        return new Color((int) Math.round(top.getRed() * opacity + bottom.getRed() * (1 - opacity)),
                (int) Math.round(top.getGreen() * opacity + bottom.getGreen() * (1 - opacity)),
                (int) Math.round(top.getBlue() * opacity + bottom.getBlue() * (1 - opacity)));
    }

    private static void assertCloseTo(Color expected, int actualRgb) {
        final Color actual = new Color(actualRgb);
        assertTrue(Math.abs(expected.getRed() - actual.getRed()) <= 2
                && Math.abs(expected.getGreen() - actual.getGreen()) <= 2
                && Math.abs(expected.getBlue() - actual.getBlue()) <= 2,
                "expected " + expected + " but was " + actual);
    }

    private static void layoutAll(java.awt.Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof java.awt.Container) {
                layoutAll((java.awt.Container) child);
            }
        }
    }
}
