package view;

import interface_adapter.read_announcements.AnnouncementsViewModel;
import interface_adapter.read_announcements.ReadAnnouncementsController;
import use_case.read_announcements.AnnouncementSummary;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.io.StringReader;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/** The Announcements tab: a list of announcements with the selected one's full text. */
public final class AnnouncementsView extends JPanel {
    private static final String DEMO_CONNECTION_HINT =
            "Demo data — Connect Quercus to see announcements";
    private static final Set<String> FORMATTED_TAGS = Set.of("a", "b", "blockquote", "br",
            "code", "div", "em", "h1", "h2", "h3", "h4", "h5", "h6", "hr", "i",
            "li", "ol", "p", "pre", "s", "span", "strike", "strong", "table", "tbody",
            "td", "th", "tr", "u", "ul");
    private static final Set<String> VOID_TAGS = Set.of("br", "hr");
    private static final Set<String> SUPPRESSED_CONTENT_TAGS = Set.of("embed", "form", "iframe",
            "math", "object", "script", "style", "svg");
    private static final DateTimeFormatter POSTED =
            DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault());

    private final transient ReadAnnouncementsController controller;
    private final AnnouncementsViewModel viewModel;
    private final boolean backgroundDataAccess;
    private final JButton refresh = new JButton("Refresh");
    private final DefaultListModel<AnnouncementSummary> listModel = new DefaultListModel<>();
    private final JList<AnnouncementSummary> list = new JList<>(listModel);
    private final JEditorPane body = new JEditorPane();
    private final JLabel connectionHint = new JLabel(DEMO_CONNECTION_HINT);

    /** Builds the view and wires it to the controller and view model. */
    public AnnouncementsView(final ReadAnnouncementsController controller,
                             final AnnouncementsViewModel viewModel) {
        this(controller, viewModel, false);
    }

    /** Creates the view with optional background loading for network-backed sources. */
    public AnnouncementsView(final ReadAnnouncementsController controller,
                             final AnnouncementsViewModel viewModel,
                             final boolean backgroundDataAccess) {
        this.controller = controller;
        this.viewModel = viewModel;
        this.backgroundDataAccess = backgroundDataAccess;

        setLayout(new BorderLayout());
        buildComponents();

        viewModel.addPropertyChangeListener(event -> refreshFromViewModel());
    }

    private void buildComponents() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new AnnouncementCellRenderer());
        list.addListSelectionListener(event -> showSelectedBody());

        connectionHint.setFont(connectionHint.getFont().deriveFont(Font.BOLD, 11f));
        connectionHint.setForeground(new Color(0x64748B));
        body.setContentType("text/html");
        body.setEditable(false);
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        body.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);

        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(list), new JScrollPane(body));
        split.setDividerLocation(260);

        refresh.addActionListener(event -> loadAnnouncements());

        final JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        toolbar.add(connectionHint, BorderLayout.CENTER);
        toolbar.add(refresh, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    /** Loads the announcements for the current connected account. */
    public void open() {
        loadAnnouncements();
    }

    /** Updates the source note after the shared account connection changes. */
    public void setConnected(boolean connected) {
        connectionHint.setText(connected ? "Connected to Quercus" : DEMO_CONNECTION_HINT);
    }

    private void loadAnnouncements() {
        if (!backgroundDataAccess) {
            controller.load();
            return;
        }
        refresh.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.load();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showPlainMessage("Could not load announcements. Please try again.");
                }
                catch (ExecutionException exception) {
                    showPlainMessage("Could not load announcements. Please try again.");
                }
                finally {
                    refresh.setEnabled(true);
                }
            }
        }.execute();
    }

    private void refreshFromViewModel() {
        if (!viewModel.getError().isEmpty()) {
            showPlainMessage(viewModel.getError());
            listModel.clear();
            return;
        }
        listModel.clear();
        for (final AnnouncementSummary summary : viewModel.getAnnouncements()) {
            listModel.addElement(summary);
        }
        if (!listModel.isEmpty()) {
            list.setSelectedIndex(0);
        }
        else {
            showPlainMessage("No announcements to show.");
        }
    }

    private void showSelectedBody() {
        final AnnouncementSummary selected = list.getSelectedValue();
        if (selected != null) {
            body.setText("<html><body><h2>" + escapeHtml(selected.getCourse()) + " — "
                    + escapeHtml(selected.getTitle()) + "</h2><p><small>"
                    + escapeHtml(POSTED.format(selected.getPostedAt())) + "</small></p><hr>"
                    + formattedMessage(selected.getMessage()) + "</body></html>");
            body.setCaretPosition(0);
        }
    }

    private void showPlainMessage(String message) {
        body.setText("<html><body>" + escapeHtml(message) + "</body></html>");
        body.setCaretPosition(0);
    }

    private static String formattedMessage(String message) {
        final StringBuilder output = new StringBuilder();
        try {
            new ParserDelegator().parse(new StringReader(message),
                    new SafeAnnouncementHtml(output), true);
        }
        catch (IOException exception) {
            final String text = message.replaceAll("(?is)<[^>]*>", " ");
            return escapeHtml(text).replace("\n", "<br>");
        }
        return output.toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static final class SafeAnnouncementHtml extends HTMLEditorKit.ParserCallback {
        private final StringBuilder output;
        private final Deque<String> suppressedTags = new ArrayDeque<>();

        private SafeAnnouncementHtml(StringBuilder output) {
            this.output = output;
        }

        @Override
        public void handleStartTag(HTML.Tag tag, MutableAttributeSet attributes, int position) {
            final String name = tag.toString().toLowerCase(Locale.ROOT);
            if (!suppressedTags.isEmpty()) {
                if (!VOID_TAGS.contains(name)) {
                    suppressedTags.push(name);
                }
                return;
            }
            if (SUPPRESSED_CONTENT_TAGS.contains(name)) {
                suppressedTags.push(name);
            }
            else if (FORMATTED_TAGS.contains(name) && !VOID_TAGS.contains(name)) {
                output.append('<').append(name).append('>');
            }
            else if (VOID_TAGS.contains(name)) {
                output.append('<').append(name).append('>');
            }
        }

        @Override
        public void handleEndTag(HTML.Tag tag, int position) {
            final String name = tag.toString().toLowerCase(Locale.ROOT);
            if (!suppressedTags.isEmpty()) {
                if (suppressedTags.contains(name)) {
                    while (!suppressedTags.isEmpty()) {
                        if (suppressedTags.pop().equals(name)) {
                            break;
                        }
                    }
                }
                return;
            }
            if (FORMATTED_TAGS.contains(name) && !VOID_TAGS.contains(name)) {
                output.append("</").append(name).append('>');
            }
        }

        @Override
        public void handleSimpleTag(HTML.Tag tag, MutableAttributeSet attributes, int position) {
            if (suppressedTags.isEmpty()) {
                final String name = tag.toString().toLowerCase(Locale.ROOT);
                if (VOID_TAGS.contains(name)) {
                    output.append('<').append(name).append('>');
                }
            }
        }

        @Override
        public void handleText(char[] data, int position) {
            if (suppressedTags.isEmpty()) {
                output.append(escapeHtml(new String(data)));
            }
        }
    }

    /** Renders each row as "[NEW] COURSE — title (posted date)". */
    private static final class AnnouncementCellRenderer
            extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(
                final JList<?> list, final Object value, final int index,
                final boolean isSelected, final boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            final AnnouncementSummary summary = (AnnouncementSummary) value;
            final String tag = summary.isUnread() ? "[NEW] " : "";
            setText(tag + summary.getCourse() + " — " + summary.getTitle()
                    + "  (" + POSTED.format(summary.getPostedAt()) + ")");
            return this;
        }
    }

    JLabel getConnectionHintLabel() {
        return connectionHint;
    }

    JEditorPane getBodyPane() {
        return body;
    }
}
