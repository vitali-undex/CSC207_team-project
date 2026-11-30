package view;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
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

    private static void layoutAll(java.awt.Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof java.awt.Container) {
                layoutAll((java.awt.Container) child);
            }
        }
    }
}
