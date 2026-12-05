package interface_adapter.connect_quercus;

import entity.Course;
import use_case.connect_quercus.ConnectQuercusOutputData;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** Display state for the app-wide Quercus connection control. */
public final class ConnectQuercusViewModel {
    public static final String STATE_PROPERTY = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private boolean connecting;
    private boolean connected;
    private String statusMessage = "Not connected";
    private String studentName = "";
    private List<Course> courses = List.of();

    public boolean isConnecting() {
        return connecting;
    }

    public boolean isConnected() {
        return connected;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public String getStudentName() {
        return studentName;
    }

    public List<Course> getCourses() {
        return courses;
    }

    /** Marks a connection attempt as active without discarding the prior account. */
    public void showConnecting() {
        connecting = true;
        statusMessage = "Connecting to Quercus…";
        fireStateChanged();
    }

    /** Stores the identity and active courses returned by a successful connection. */
    public void showConnected(ConnectQuercusOutputData account) {
        connecting = false;
        connected = true;
        studentName = account.getStudentName();
        courses = account.getCourses();
        statusMessage = courses.isEmpty()
                ? "Connected · no active courses found"
                : "Connected · " + courses.size() + " active course"
                    + (courses.size() == 1 ? "" : "s");
        fireStateChanged();
    }

    /** Stores an error message while retaining any previously connected identity. */
    public void showFailure(String message) {
        connecting = false;
        statusMessage = message;
        fireStateChanged();
    }

    /** Registers a listener for display-state changes. */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    private void fireStateChanged() {
        support.firePropertyChange(STATE_PROPERTY, null, this);
    }
}