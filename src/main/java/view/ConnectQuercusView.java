package view;

import interface_adapter.connect_quercus.ConnectQuercusController;
import interface_adapter.connect_quercus.ConnectQuercusViewModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

/** Connection controls shown independently of the selected application page. */
public final class ConnectQuercusView extends JPanel {
    private final ConnectQuercusController controller;
    private final ConnectQuercusViewModel viewModel;
    private final JButton connect = new JButton("Connect Quercus");
    private final JLabel account = new JLabel("Not connected");
    private final JLabel status = new JLabel(" ");

    /** Creates the shared connection control for the supplied controller and state. */
    public ConnectQuercusView(ConnectQuercusController controller,
                              ConnectQuercusViewModel viewModel) {
        this.controller = controller;
        this.viewModel = viewModel;
        setLayout(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(12, 28, 8, 28));
        setBackground(new Color(0xF6F7FB));

        final JPanel labels = new JPanel(new BorderLayout(0, 3));
        labels.setOpaque(false);
        account.setFont(account.getFont().deriveFont(Font.BOLD, 14f));
        account.setForeground(new Color(0x0F172A));
        account.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));
        status.setFont(status.getFont().deriveFont(12f));
        status.setForeground(new Color(0x64748B));
        labels.add(account, BorderLayout.NORTH);
        labels.add(status, BorderLayout.CENTER);
        add(labels, BorderLayout.CENTER);

        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        actions.setOpaque(false);
        connect.putClientProperty("FlatLaf.style", "background: #4F46E5; foreground: #FFFFFF; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,16,6,16");
        connect.addActionListener(event -> showConnectDialog());
        actions.add(connect);
        add(actions, BorderLayout.EAST);
        viewModel.addPropertyChangeListener(this::refreshFromViewModel);
    }

    private void showConnectDialog() {
        final JTextField origin = new JTextField(defaultAddress(), 30);
        final JPasswordField token = new JPasswordField(30);
        token.getAccessibleContext().setAccessibleName("Quercus access token");
        final int answer = JOptionPane.showConfirmDialog(this,
                new Object[]{"Canvas server address", origin,
                    "Quercus personal access token", token},
                "Connect Quercus", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        final char[] password = token.getPassword();
        final String secret = answer == JOptionPane.OK_OPTION
                ? new String(password).strip() : null;
        Arrays.fill(password, '\0');
        token.setText("");
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }

        connectWithCredentials(origin.getText().strip(), secret);
    }

    /** Starts a connection using credentials already obtained by another app entry point. */
    public void connectWithCredentials(String origin, String token) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> connectWithCredentials(origin, token));
            return;
        }
        if (viewModel.isConnecting()) {
            return;
        }
        viewModel.showConnecting();
        connect.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.connect(origin, token);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    viewModel.showFailure("Could not connect to Quercus.");
                }
                catch (ExecutionException exception) {
                    viewModel.showFailure("Could not connect to Quercus.");
                }
                finally {
                    connect.setEnabled(true);
                }
            }
        }.execute();
    }

    private void refreshFromViewModel(PropertyChangeEvent event) {
        status.setText(viewModel.getStatusMessage());
        if (viewModel.isConnected()) {
            account.setText("Connected as " + viewModel.getStudentName());
            account.setToolTipText(courseTooltip());
        }
        else {
            account.setText("Not connected");
            account.setToolTipText(null);
        }
        connect.setEnabled(!viewModel.isConnecting());
    }

    private String courseTooltip() {
        if (viewModel.getCourses().isEmpty()) {
            return "No active courses";
        }
        final StringBuilder names = new StringBuilder("Active courses: ");
        for (int index = 0; index < viewModel.getCourses().size(); index++) {
            if (index > 0) {
                names.append(", ");
            }
            names.append(viewModel.getCourses().get(index).getName());
        }
        return names.toString();
    }


    /**
     * Returns the server address the dialog starts with: the demo's stand-in
     * Quercus when one is running (the quercus.address setting), otherwise
     * CANVAS_BASE_URL, otherwise U of T's Quercus.
     *
     * @return the address to pre-fill
     */
    static String defaultAddress() {
        final String demo = System.getProperty("quercus.address");
        if (demo != null && !demo.isBlank()) {
            return demo;
        }
        return System.getenv().getOrDefault("CANVAS_BASE_URL", "https://q.utoronto.ca");
    }
}
