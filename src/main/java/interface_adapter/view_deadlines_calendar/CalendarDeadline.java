package interface_adapter.view_deadlines_calendar;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

/**
 * One deadline as the calendar view shows it. The presenter makes these from
 * the use case's output data, so the view depends only on this layer.
 */
public final class CalendarDeadline {
    private final String course;
    private final String title;
    private final ZonedDateTime dueAt;
    private final BigDecimal pointsPossible;

    /** Creates a deadline with its local due time and optional possible points. */
    public CalendarDeadline(String course, String title,
                            ZonedDateTime dueAt, BigDecimal pointsPossible) {
        this.course = course;
        this.title = title;
        this.dueAt = dueAt;
        this.pointsPossible = pointsPossible;
    }

    public String getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public ZonedDateTime getDueAt() {
        return dueAt;
    }

    public BigDecimal getPointsPossible() {
        return pointsPossible;
    }
}
