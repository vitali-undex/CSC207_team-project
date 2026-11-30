package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;

/**
 * Starts the app: one window with a tab per use case.
 */
public class Main {

    private static final int WIDTH = 1240;
    private static final int HEIGHT = 800;
    private static final Dimension MINIMUM_SIZE = new Dimension(980, 680);

    /**
     * Builds the main window and shows it.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.install();

            final AppBuilder appBuilder = new AppBuilder();
            final JFrame application = appBuilder
                    .addCalendarView()
                    .addGradeCalculatorView()
                    .addTasksView()
                    .addAddTaskUseCase()
                    .addCompleteTaskUseCase()
                    .addDeleteTaskUseCase()
                    .addViewTasksUseCase()
                    .addAnnouncementsView()
                    .build();

            application.setMinimumSize(MINIMUM_SIZE);
            application.setSize(WIDTH, HEIGHT);
            application.setLocationRelativeTo(null);
            application.setVisible(true);
        });
    }
}
