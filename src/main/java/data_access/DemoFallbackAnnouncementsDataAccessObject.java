package data_access;

import entity.Announcement;
import use_case.read_announcements.ReadAnnouncementsDataAccessInterface;

import java.io.IOException;
import java.util.List;

/** Uses synthetic announcements until a Canvas account has been connected. */
public final class DemoFallbackAnnouncementsDataAccessObject
        implements ReadAnnouncementsDataAccessInterface {
    private final CanvasConnectionManager connectionManager;
    private final ReadAnnouncementsDataAccessInterface connectedSource;
    private final ReadAnnouncementsDataAccessInterface demoSource;

    /** Creates a source that selects live or demo announcements from connection state. */
    public DemoFallbackAnnouncementsDataAccessObject(
            CanvasConnectionManager connectionManager,
            ReadAnnouncementsDataAccessInterface connectedSource,
            ReadAnnouncementsDataAccessInterface demoSource) {
        this.connectionManager = connectionManager;
        this.connectedSource = connectedSource;
        this.demoSource = demoSource;
    }

    @Override
    public List<Announcement> loadAnnouncements() throws IOException {
        final ReadAnnouncementsDataAccessInterface source = connectionManager.isConnected()
                ? connectedSource : demoSource;
        return source.loadAnnouncements();
    }
}