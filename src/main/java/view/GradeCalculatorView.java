package view;

import interface_adapter.calculate_grade.Choice;
import interface_adapter.calculate_grade.GradeCalculatorController;
import interface_adapter.calculate_grade.GradeCalculatorState;
import interface_adapter.calculate_grade.GradeCalculatorViewModel;
import interface_adapter.calculate_grade.GroupRowState;
import interface_adapter.calculate_grade.WeightEntry;

import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * The grade calculator screen: pick a course, copy each assignment group's
 * weight from the syllabus, and see the current grade.
 */
public class GradeCalculatorView extends JPanel implements PropertyChangeListener {

    static final int GROUP_COLUMN = 0;
    static final int WEIGHT_COLUMN = 1;
    static final int AVERAGING_COLUMN = 2;
    static final int DROP_COLUMN = 3;
    static final int KEEP_BEST_COLUMN = 4;
    static final int CAP_COLUMN = 5;
    static final int AVERAGE_COLUMN = 6;
    static final int GRADED_COLUMN = 7;

    private static final String[] COLUMN_NAMES = {"Group", "Weight (%)", "Items count",
        "Drop lowest", "Count best", "Cap at 100%", "Average", "Graded"};
    private static final int[] COLUMN_WIDTHS = {170, 80, 95, 85, 85, 85, 80, 70};
    private static final boolean[] EDITABLE = {false, true, true, true, true, true, false, false};
    private static final Class<?>[] COLUMN_CLASSES = {Object.class, Object.class, Object.class,
        Object.class, Object.class, Boolean.class, Object.class, Object.class};
    private static final Color TITLE = new Color(0x0F172A);
    private static final Color MUTED = new Color(0x64748B);
    private static final Color ERROR = new Color(0xDC2626);
    private static final String PRIMARY_STYLE = "background: #4F46E5; foreground: #FFFFFF; "
            + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,16,6,16";
    private static final String NO_VALUE = "—";
    private static final String DEMO_CONNECTION_HINT =
            "Demo data — Connect Quercus to see your grades";
    private static final float VALUE_SIZE = 28f;
    private static final float CAPTION_SIZE = 11f;
    private static final int GAP = 8;
    private static final int COURSE_WIDTH = 340;
    private static final Dimension TABLE_SIZE = new Dimension(760, 190);

    private final GradeCalculatorViewModel viewModel;
    private final GradeCalculatorController controller;
    private final boolean backgroundDataAccess;
    private boolean selectFirstCourseWhenShown;
    private final JComboBox<Choice> courseBox = new JComboBox<>();
    private final JComboBox<Choice> averagingBox = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return EDITABLE[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return COLUMN_CLASSES[column];
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton calculateButton = new JButton("Calculate grade");
    private final JLabel gradeLabel = valueLabel();
    private final JLabel gradedLabel = valueLabel();
    private final JLabel groupsLabel = valueLabel();
    private final JLabel connectionHint = new JLabel(DEMO_CONNECTION_HINT);
    private final JLabel detailLabel = new JLabel(" ");
    private final JLabel errorLabel = new JLabel(" ");
    private final List<String> rowGroupIds = new ArrayList<>();
    private boolean updating;

    /**
     * Creates the screen. Call {@link #open()} to load the courses.
     *
     * @param viewModel  the view model this screen shows
     * @param controller receives what the student does
     */
    public GradeCalculatorView(GradeCalculatorViewModel viewModel,
                               GradeCalculatorController controller) {
        this(viewModel, controller, false);
    }

    /** Creates a screen that optionally performs data-access work off the Swing event thread. */
    public GradeCalculatorView(GradeCalculatorViewModel viewModel,
                               GradeCalculatorController controller, boolean backgroundDataAccess) {
        super(new BorderLayout(0, GAP * 2));
        this.viewModel = viewModel;
        this.controller = controller;
        this.backgroundDataAccess = backgroundDataAccess;
        viewModel.addPropertyChangeListener(this);
        setOpaque(false);

        final JPanel top = transparent(new BorderLayout(0, GAP * 2));
        top.add(buildToolbar(), BorderLayout.NORTH);
        top.add(buildKpis(), BorderLayout.CENTER);
        top.add(buildMessages(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);

        courseBox.addActionListener(event -> courseChosen());
        calculateButton.addActionListener(event -> calculate());
        calculateButton.setEnabled(false);
    }

    /**
     * Loads the courses and shows the first one.
     */
    public void open() {
        if (backgroundDataAccess) {
            // The course list reaches this screen through the presenter, which may
            // arrive after the worker finishes, so the first course is picked when
            // the list is shown (see showCourses), not when the worker is done.
            selectFirstCourseWhenShown = true;
            runDataAccess(controller::loadCourses, null);
        }
        else {
            controller.loadCourses();
            final List<Choice> courses = viewModel.getState().getCourses();
            if (!courses.isEmpty()) {
                controller.selectCourse(courses.get(0).getId());
            }
        }
    }

    /** Updates the source note after the shared account connection changes. */
    public void setConnected(boolean connected) {
        connectionHint.setText(connected ? "Connected to Quercus" : DEMO_CONNECTION_HINT);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        final GradeCalculatorState state = viewModel.getState();
        if (GradeCalculatorViewModel.COURSES_PROPERTY.equals(event.getPropertyName())) {
            showCourses(state);
        }
        else if (GradeCalculatorViewModel.ERROR_PROPERTY.equals(event.getPropertyName())) {
            showMessages(state);
        }
        else {
            showBreakdown(state);
            showMessages(state);
        }
    }

    private JComponent buildToolbar() {
        final JLabel courseLabel = caption("Course");
        courseLabel.setLabelFor(courseBox);
        courseBox.getAccessibleContext().setAccessibleName("Course");
        courseBox.setPreferredSize(
                new Dimension(COURSE_WIDTH, courseBox.getPreferredSize().height));
        final JPanel course = transparent(new FlowLayout(FlowLayout.LEADING, GAP, 0));
        course.add(courseLabel);
        course.add(courseBox);

        calculateButton.putClientProperty("FlatLaf.style", PRIMARY_STYLE);
        final Card toolbar = new Card(new BorderLayout());
        toolbar.add(course, BorderLayout.WEST);
        toolbar.add(calculateButton, BorderLayout.EAST);
        return toolbar;
    }

    private JComponent buildKpis() {
        final JPanel kpis = transparent(new GridLayout(1, 3, GAP * 2, 0));
        kpis.add(kpi("CURRENT GRADE", gradeLabel));
        kpis.add(kpi("COURSE GRADED SO FAR", gradedLabel));
        kpis.add(kpi("ASSIGNMENT GROUPS", groupsLabel));
        return kpis;
    }

    private JComponent buildMessages() {
        connectionHint.setForeground(MUTED);
        connectionHint.setFont(connectionHint.getFont().deriveFont(Font.BOLD, CAPTION_SIZE));
        detailLabel.setForeground(MUTED);
        errorLabel.setForeground(ERROR);
        final JPanel messages = transparent(new GridLayout(3, 1));
        messages.add(connectionHint);
        messages.add(errorLabel);
        messages.add(detailLabel);
        return messages;
    }

    private JComponent buildTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setPreferredScrollableViewportSize(TABLE_SIZE);
        table.getTableHeader().setReorderingAllowed(false);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.getColumnModel().getColumn(AVERAGING_COLUMN)
                .setCellEditor(new DefaultCellEditor(averagingBox));
        for (int column = 0; column < COLUMN_WIDTHS.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(COLUMN_WIDTHS[column]);
        }
        table.getAccessibleContext().setAccessibleName("Assignment groups");

        final JLabel title = new JLabel("Grading scheme");
        title.setFont(title.getFont().deriveFont(Font.BOLD, VALUE_SIZE / 2));
        title.setForeground(TITLE);
        final JLabel hint = new JLabel("<html>Copy each group's weight and rules from the "
                + "syllabus. Items count by points or equally.<br>Drop lowest removes your lowest "
                + "marks as soon as they're graded, count best keeps your best N, and cap at 100% "
                + "stops bonus marks going over.</html>");
        hint.setForeground(MUTED);
        final JPanel heading = transparent(new BorderLayout(0, GAP / 2));
        heading.add(title, BorderLayout.NORTH);
        heading.add(hint, BorderLayout.CENTER);

        final Card card = new Card(new BorderLayout(0, GAP * 2));
        card.add(heading, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private static JComponent kpi(String name, JLabel value) {
        final Card card = new Card(new BorderLayout(0, GAP / 2));
        card.add(caption(name), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private static JLabel caption(String text) {
        final JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(Font.BOLD, CAPTION_SIZE));
        return label;
    }

    private static JLabel valueLabel() {
        final JLabel label = new JLabel(NO_VALUE);
        label.setForeground(TITLE);
        label.setFont(label.getFont().deriveFont(Font.BOLD, VALUE_SIZE));
        return label;
    }

    private static JPanel transparent(LayoutManager layout) {
        final JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private void courseChosen() {
        final Choice course = (Choice) courseBox.getSelectedItem();
        if (!updating && course != null) {
            if (backgroundDataAccess) {
                selectCourse(course.getId());
            }
            else {
                controller.selectCourse(course.getId());
            }
        }
    }

    private void selectCourse(String courseId) {
        runDataAccess(() -> controller.selectCourse(courseId), null);
    }

    private void runDataAccess(Runnable request, Runnable after) {
        courseBox.setEnabled(false);
        calculateButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                request.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showUnexpectedLoadFailure();
                }
                catch (ExecutionException exception) {
                    showUnexpectedLoadFailure();
                }
                finally {
                    courseBox.setEnabled(true);
                    calculateButton.setEnabled(tableModel.getRowCount() > 0);
                }
                if (after != null) {
                    after.run();
                }
            }
        }.execute();
    }

    private void showUnexpectedLoadFailure() {
        final GradeCalculatorState state = viewModel.getState();
        state.setErrorMessage("Couldn't load your grades. Please try again.");
        viewModel.setState(state);
        viewModel.firePropertyChanged(GradeCalculatorViewModel.ERROR_PROPERTY);
    }

    private void calculate() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        final List<WeightEntry> entries = new ArrayList<>();
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            final Choice averaging = (Choice) tableModel.getValueAt(row, AVERAGING_COLUMN);
            entries.add(new WeightEntry(rowGroupIds.get(row), cellText(row, WEIGHT_COLUMN),
                    averaging.getId(), cellText(row, DROP_COLUMN), cellText(row, KEEP_BEST_COLUMN),
                    Boolean.TRUE.equals(tableModel.getValueAt(row, CAP_COLUMN))));
        }
        final Runnable request = () ->
                controller.calculate(viewModel.getState().getCourseId(), entries);
        if (backgroundDataAccess) {
            runDataAccess(request, null);
        }
        else {
            request.run();
        }
    }

    private String cellText(int row, int column) {
        return Objects.toString(tableModel.getValueAt(row, column), "");
    }

    private void showCourses(GradeCalculatorState state) {
        updating = true;
        courseBox.setModel(new DefaultComboBoxModel<>(state.getCourses().toArray(new Choice[0])));
        updating = false;
        showMessages(state);
        if (selectFirstCourseWhenShown && !state.getCourses().isEmpty()) {
            selectFirstCourseWhenShown = false;
            selectCourse(state.getCourses().get(0).getId());
        }
    }

    private void showBreakdown(GradeCalculatorState state) {
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
        updating = true;
        for (int index = 0; index < courseBox.getItemCount(); index++) {
            if (courseBox.getItemAt(index).getId().equals(state.getCourseId())) {
                courseBox.setSelectedIndex(index);
            }
        }
        averagingBox.setModel(
                new DefaultComboBoxModel<>(state.getAveragingChoices().toArray(new Choice[0])));
        updating = false;

        tableModel.setRowCount(0);
        rowGroupIds.clear();
        for (GroupRowState row : state.getRows()) {
            rowGroupIds.add(row.getGroupId());
            tableModel.addRow(new Object[] {row.getName(), row.getWeightText(), row.getAveraging(),
                    row.getDropText(), row.getKeepBestText(), row.isCapAtFullMarks(),
                    row.getAverageText(), row.getGradedText()});
        }
        calculateButton.setEnabled(!state.getRows().isEmpty());
    }

    private void showMessages(GradeCalculatorState state) {
        gradeLabel.setText(orDefault(state.getGradeText(), NO_VALUE));
        gradedLabel.setText(orDefault(state.getGradedText(), NO_VALUE));
        groupsLabel.setText(orDefault(state.getGroupsText(), NO_VALUE));
        detailLabel.setText(orDefault(state.getDetailText(), " "));
        errorLabel.setText(orDefault(state.getErrorMessage(), " "));
    }

    /**
     * Returns the text, or the fallback if it is empty, so labels keep their height.
     */
    private static String orDefault(String text, String fallback) {
        if (text.isEmpty()) {
            return fallback;
        }
        return text;
    }

    JComboBox<Choice> getCourseBox() {
        return courseBox;
    }

    JTable getTable() {
        return table;
    }

    JButton getCalculateButton() {
        return calculateButton;
    }

    JLabel getGradeLabel() {
        return gradeLabel;
    }

    JLabel getGradedLabel() {
        return gradedLabel;
    }

    JLabel getGroupsLabel() {
        return groupsLabel;
    }

    JLabel getDetailLabel() {
        return detailLabel;
    }

    JLabel getErrorLabel() {
        return errorLabel;
    }

    JLabel getConnectionHintLabel() {
        return connectionHint;
    }
}
