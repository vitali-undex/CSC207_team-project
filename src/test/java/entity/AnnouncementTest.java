package entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnouncementTest {

    @Test
    void startsUnreadAndCanBeMarkedRead() {
        Instant posted = Instant.parse("2026-12-01T15:00:00Z");
        Announcement announcement = new Announcement("9", "DEMO101", "Room change",
                "Now in BA1130", posted, false);

        assertEquals("9", announcement.getId());
        assertEquals("DEMO101", announcement.getCourseCode());
        assertEquals("Room change", announcement.getTitle());
        assertEquals("Now in BA1130", announcement.getMessage());
        assertEquals(posted, announcement.getPostedAt());
        assertFalse(announcement.isRead());

        announcement.markRead();
        assertTrue(announcement.isRead());
    }
}
