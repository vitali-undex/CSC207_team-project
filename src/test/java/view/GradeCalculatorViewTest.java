package view;

import app.GradeCalculatorAppBuilder;
import data_access.DemoGradeDataAccessObject;
import data_access.JsonGradingSchemeDataAccessObject;
import interface_adapter.calculate_grade.Choice;
import interface_adapter.calculate_grade.GradeCalculatorController;
import interface_adapter.calculate_grade.GradeCalculatorPresenter;
import interface_adapter.calculate_grade.GradeCalculatorViewModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.calculate_grade.CalculateGradeInteractor;
import use_case.calculate_grade.CourseOption;
import use_case.calculate_grade.GradeSourceDataAccessInterface;

import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.GradeCalculatorView.AVERAGE_COLUMN;
import static view.GradeCalculatorView.AVERAGING_COLUMN;
import static view.GradeCalculatorView.CAP_COLUMN;
import static view.GradeCalculatorView.DROP_COLUMN;
import static view.GradeCalculatorView.GRADED_COLUMN;
import static view.GradeCalculatorView.GROUP_COLUMN;
import static view.GradeCalculatorView.KEEP_BEST_COLUMN;
import static view.GradeCalculatorView.WEIGHT_COLUMN;

/** Drives the real screen with the demo data, the way a student would. */
class GradeCalculatorViewTest {

    @TempDir
    Path folder;

    private GradeCalculatorView openView(GradeSourceDataAccessInterface source) {
        GradeCalculatorView view = new GradeCalculatorAppBuilder()
                .build(source, new JsonGradingSchemeDataAccessObject(folder.resolve("grading-schemes.json")));
        view.open();
        return view;
    }

    private GradeCalculatorView openDemo() {
        return openView(new DemoGradeDataAccessObject());
    }

    private static void typeWeights(GradeCalculatorView view, String... weights) {
        for (int row = 0; row < weights.length; row++) {
            view.getTable().setValueAt(weights[row], row, WEIGHT_COLUMN);
        }
    }

    private static void onSwingThread(Runnable test) throws Throwable {
        try {
            SwingUtilities.invokeAndWait(test);
        }
        catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }

    @Test
    void opensOnTheFirstCourseReadyForWeights() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();

            assertEquals(3, view.getCourseBox().getItemCount());
            assertEquals("DEMO101 · Introduction to Demo Studies", view.getCourseBox().getSelectedItem().toString());
            JTable table = view.getTable();
            assertEquals(4, table.getRowCount());
            assertEquals("Quizzes", table.getValueAt(0, GROUP_COLUMN));
            assertEquals("0", table.getValueAt(0, WEIGHT_COLUMN));
            assertEquals("0", table.getValueAt(0, DROP_COLUMN));
            assertEquals("By points", table.getValueAt(0, AVERAGING_COLUMN).toString());
            assertEquals("86.67%", table.getValueAt(0, AVERAGE_COLUMN));
            assertEquals("4 of 5", table.getValueAt(0, GRADED_COLUMN));
            assertEquals(GradeCalculatorPresenter.NO_AVERAGE, table.getValueAt(3, AVERAGE_COLUMN));
            assertEquals("", table.getValueAt(0, KEEP_BEST_COLUMN));
            assertEquals(false, table.getValueAt(0, CAP_COLUMN));
            assertEquals(Boolean.class, table.getColumnClass(CAP_COLUMN));
            for (int column : new int[] {WEIGHT_COLUMN, AVERAGING_COLUMN, DROP_COLUMN, KEEP_BEST_COLUMN,
                CAP_COLUMN}) {
                assertTrue(table.isCellEditable(0, column), "column " + column);
            }
            assertFalse(table.isCellEditable(0, GROUP_COLUMN));
            assertFalse(table.isCellEditable(0, AVERAGE_COLUMN));
            assertFalse(table.isCellEditable(0, GRADED_COLUMN));
            assertTrue(view.getCalculateButton().isEnabled());
            assertEquals(GradeCalculatorPresenter.ENTER_WEIGHTS_MESSAGE, view.getDetailLabel().getText());
            assertEquals("Demo data — Connect Quercus to see your grades",
                    view.getConnectionHintLabel().getText());
            view.setConnected(true);
            assertEquals("Connected to Quercus", view.getConnectionHintLabel().getText());
        });
    }

    @Test
    void calculatesTheGradeAndRemembersTheSchemeAfterReopening() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            typeWeights(view, "20", "30", "20", "30");
            view.getCalculateButton().doClick();

            assertEquals("81.33%", view.getGradeLabel().getText());
            assertEquals("Based on 70% of the course graded so far. Weights saved.", view.getDetailLabel().getText());
            assertEquals("70%", view.getGradedLabel().getText());
            assertEquals("4 groups · 3 graded", view.getGroupsLabel().getText());

            JTable table = view.getTable();
            table.setValueAt(new Choice("equal", "Equally"), 0, AVERAGING_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals("80.14%", view.getGradeLabel().getText());

            table.setValueAt("1", 0, DROP_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals("82.29%", view.getGradeLabel().getText());
            assertEquals("90%", table.getValueAt(0, AVERAGE_COLUMN));

            GradeCalculatorView reopened = openDemo();
            JTable reopenedTable = reopened.getTable();
            assertEquals("20", reopenedTable.getValueAt(0, WEIGHT_COLUMN));
            assertEquals("1", reopenedTable.getValueAt(0, DROP_COLUMN));
            assertEquals("Equally", reopenedTable.getValueAt(0, AVERAGING_COLUMN).toString());
            assertEquals("82.29%", reopened.getGradeLabel().getText());
            assertEquals("Based on 70% of the course graded so far. Using the weights you saved.",
                    reopened.getDetailLabel().getText());
        });
    }

    @Test
    void countBestLeavesNothingOutUntilMoreAreGradedButDropLowestDoes() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            typeWeights(view, "20", "30", "20", "30");
            JTable table = view.getTable();

            table.setValueAt("4", 0, KEEP_BEST_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals("81.33%", view.getGradeLabel().getText());
            assertEquals("4", table.getValueAt(0, KEEP_BEST_COLUMN));

            table.setValueAt("1", 0, DROP_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals(CalculateGradeInteractor.BOTH_RULES_MESSAGE, view.getErrorLabel().getText());

            table.setValueAt("", 0, KEEP_BEST_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals("82.29%", view.getGradeLabel().getText());
        });
    }

    @Test
    void capStopsTheBonusLabTakingLabsOverOneHundred() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            view.getCourseBox().setSelectedIndex(1);
            JTable table = view.getTable();
            assertEquals("Labs", table.getValueAt(1, GROUP_COLUMN));
            assertEquals("110%", table.getValueAt(1, AVERAGE_COLUMN));

            typeWeights(view, "25", "10", "15", "15", "35");
            view.getCalculateButton().doClick();
            assertEquals("86.46%", view.getGradeLabel().getText());

            table.setValueAt(true, 1, CAP_COLUMN);
            view.getCalculateButton().doClick();
            assertEquals("100%", table.getValueAt(1, AVERAGE_COLUMN));
            assertEquals(true, table.getValueAt(1, CAP_COLUMN));
            assertEquals("84.92%", view.getGradeLabel().getText());
        });
    }

    @Test
    void explainsWhatIsWrongAndKeepsWhatWasTyped() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            typeWeights(view, "20", "30", "20", "25");
            view.getCalculateButton().doClick();

            assertEquals("The weights add up to 95%. They need to add up to 100% (5% missing).",
                    view.getErrorLabel().getText());
            assertEquals("—", view.getGradeLabel().getText());
            assertEquals("25", view.getTable().getValueAt(3, WEIGHT_COLUMN));
        });
    }

    @Test
    void finishesAnEditInProgressBeforeCalculating() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            typeWeights(view, "20", "30", "20", "0");
            JTable table = view.getTable();
            assertTrue(table.editCellAt(3, WEIGHT_COLUMN));
            ((JTextField) table.getEditorComponent()).setText("30");

            view.getCalculateButton().doClick();

            assertFalse(table.isEditing());
            assertEquals("81.33%", view.getGradeLabel().getText());
        });
    }

    @Test
    void pickingAnotherCourseShowsThatCourse() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openDemo();
            view.getTable().editCellAt(0, WEIGHT_COLUMN);

            view.getCourseBox().setSelectedItem(null);
            assertEquals(4, view.getTable().getRowCount());

            view.getCourseBox().setSelectedIndex(2);

            JTable table = view.getTable();
            assertFalse(table.isEditing());
            assertEquals(3, table.getRowCount());
            assertEquals("Problem sets", table.getValueAt(0, GROUP_COLUMN));
            typeWeights(view, "30", "30", "40");
            view.getCalculateButton().doClick();
            assertEquals("—", view.getGradeLabel().getText());
            assertEquals("Nothing with a weight has been graded yet. Weights saved.", view.getDetailLabel().getText());
        });
    }

    @Test
    void saysSoWhenThereAreNoCourses() throws Throwable {
        onSwingThread(() -> {
            GradeCalculatorView view = openView(new GradeSourceDataAccessInterface() {
                @Override
                public List<CourseOption> getCourses() {
                    return List.of();
                }

                @Override
                public entity.Gradebook getGradebook(String courseId) throws IOException {
                    throw new IOException("no courses");
                }
            });

            assertEquals(CalculateGradeInteractor.NO_COURSES_MESSAGE, view.getErrorLabel().getText());
            assertEquals(0, view.getTable().getRowCount());
            assertFalse(view.getCalculateButton().isEnabled());
        });
    }

    @Test
    void backgroundOpenShowsTheFirstCourseWhenTheCourseListArrivesLate() throws Throwable {
        // The presenter's updates are held back and delivered only after the
        // background worker has finished, the order the full app can hit.
        final List<Runnable> held = new CopyOnWriteArrayList<>();
        final GradeCalculatorViewModel viewModel = new GradeCalculatorViewModel();
        final GradeCalculatorController controller = new GradeCalculatorController(
                new CalculateGradeInteractor(new DemoGradeDataAccessObject(),
                        new JsonGradingSchemeDataAccessObject(folder.resolve("grading-schemes.json")),
                        new GradeCalculatorPresenter(viewModel, held::add)));
        final GradeCalculatorView[] view = new GradeCalculatorView[1];
        onSwingThread(() -> {
            view[0] = new GradeCalculatorView(viewModel, controller, true);
            view[0].open();
        });

        final long deadline = System.currentTimeMillis() + 5000;
        final boolean[] workerDone = new boolean[1];
        while (!workerDone[0] && System.currentTimeMillis() < deadline) {
            onSwingThread(() -> workerDone[0] = view[0].getCourseBox().isEnabled() && !held.isEmpty());
            Thread.sleep(10);
        }
        assertTrue(workerDone[0], "the course list should have loaded");

        final int[] rows = new int[1];
        while (rows[0] == 0 && System.currentTimeMillis() < deadline) {
            onSwingThread(() -> {
                final List<Runnable> batch = List.copyOf(held);
                held.removeAll(batch);
                batch.forEach(Runnable::run);
                rows[0] = view[0].getTable().getRowCount();
            });
            Thread.sleep(10);
        }
        assertEquals(4, rows[0]);
        assertEquals("DEMO101 · Introduction to Demo Studies",
                view[0].getCourseBox().getSelectedItem().toString());
    }
}
