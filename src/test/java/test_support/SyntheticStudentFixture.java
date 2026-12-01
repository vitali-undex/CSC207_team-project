package test_support;

import entity.Announcement;
import entity.Assignment;
import entity.AssignmentGroup;
import entity.Course;
import entity.Gradebook;
import entity.GradedAssignment;
import use_case.calculate_grade.CourseOption;
import use_case.calculate_grade.GradeSourceDataAccessInterface;
import use_case.connect_quercus.ConnectQuercusDataAccessInterface;
import use_case.connect_quercus.ConnectQuercusOutputData;
import use_case.read_announcements.ReadAnnouncementsDataAccessInterface;
import use_case.view_deadlines_calendar.CalendarAssignmentDataAccessInterface;
import use_case.view_deadlines_calendar.CalendarSnapshot;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Fixed synthetic student data shared by offline end-to-end tests. */
public final class SyntheticStudentFixture implements ConnectQuercusDataAccessInterface,
        CalendarAssignmentDataAccessInterface, GradeSourceDataAccessInterface,
        ReadAnnouncementsDataAccessInterface {
    private static final String STUDENT_ID = "synthetic-student-207";
    private static final String STUDENT_NAME = "Avery Student";
    private static final Course INTRO =
            new Course("course-101", "CSC101", "Introduction to Computing");
    private static final Course SOFTWARE_DESIGN =
            new Course("course-207", "CSC207", "Software Design");

    private final Clock clock;
    private final List<Course> courses = List.of(INTRO, SOFTWARE_DESIGN);
    private final List<Assignment> assignments = List.of(
            new Assignment("assignment-101", INTRO.getId(), "Problem Set 4",
                    Instant.parse("2026-12-03T22:00:00Z"), new BigDecimal("20")),
            new Assignment("assignment-207", SOFTWARE_DESIGN.getId(), "Project Proposal",
                    Instant.parse("2026-12-05T23:59:00Z"), new BigDecimal("30")));
    private final Map<String, Gradebook> gradebooks = Map.of(
            INTRO.getId(), new Gradebook(INTRO.getId(), displayName(INTRO), List.of(
                    new AssignmentGroup("quizzes-101", "Quizzes", List.of(
                            new GradedAssignment("Quiz 1", 9.0, 10.0))))),
            SOFTWARE_DESIGN.getId(), new Gradebook(SOFTWARE_DESIGN.getId(),
                    displayName(SOFTWARE_DESIGN), List.of(
                    new AssignmentGroup("projects-207", "Projects", List.of(
                            new GradedAssignment("Milestone 1", 18.0, 20.0),
                            new GradedAssignment("Milestone 2", 15.0, 20.0),
                            new GradedAssignment("Final submission", null, 20.0))),
                    new AssignmentGroup("quizzes-207", "Quizzes", List.of(
                            new GradedAssignment("Quiz 1", 8.0, 10.0),
                            new GradedAssignment("Quiz 2", 9.0, 10.0))))));
    private final List<Announcement> announcements = List.of(
            new Announcement("announcement-1", SOFTWARE_DESIGN.getCode(),
                    "Project checkpoint", "Submit the proposal by Friday.",
                    Instant.parse("2026-11-30T14:00:00Z"), false),
            new Announcement("announcement-2", INTRO.getCode(), "Office hours",
                    "Extra office hours are available this week.",
                    Instant.parse("2026-11-29T16:30:00Z"), false));

    /** Creates the fixture using a deterministic clock supplied by the test. */
    public SyntheticStudentFixture(Clock clock) {
        this.clock = clock;
    }

    @Override
    public ConnectQuercusOutputData connect(String origin, String token) {
        return new ConnectQuercusOutputData(STUDENT_ID, STUDENT_NAME, courses);
    }

    @Override
    public CalendarSnapshot loadAssignments() {
        return new CalendarSnapshot(courses, assignments, clock.instant());
    }

    @Override
    public List<CourseOption> getCourses() {
        final List<CourseOption> options = new ArrayList<>();
        for (Course course : courses) {
            options.add(new CourseOption(course.getId(), displayName(course)));
        }
        return List.copyOf(options);
    }

    @Override
    public Gradebook getGradebook(String courseId) throws IOException {
        final Gradebook gradebook = gradebooks.get(courseId);
        if (gradebook == null) {
            throw new IOException("Synthetic course not found.");
        }
        return gradebook;
    }

    @Override
    public List<Announcement> loadAnnouncements() {
        final List<Announcement> copies = new ArrayList<>();
        for (Announcement announcement : announcements) {
            copies.add(new Announcement(announcement.getId(), announcement.getCourseCode(),
                    announcement.getTitle(), announcement.getMessage(),
                    announcement.getPostedAt(), announcement.isRead()));
        }
        return List.copyOf(copies);
    }

    public String getStudentId() {
        return STUDENT_ID;
    }

    public String getStudentName() {
        return STUDENT_NAME;
    }

    private static String displayName(Course course) {
        return course.getCode() + " · " + course.getName();
    }
}