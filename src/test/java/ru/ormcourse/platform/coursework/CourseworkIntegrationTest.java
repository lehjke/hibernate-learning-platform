package ru.ormcourse.platform.coursework;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;
import ru.ormcourse.platform.PostgresIntegrationTest;
import ru.ormcourse.platform.catalog.*;
import ru.ormcourse.platform.coursework.repository.*;

class CourseworkIntegrationTest extends PostgresIntegrationTest {
  @Autowired CatalogService catalog;
  @Autowired CourseworkService coursework;
  @Autowired EnrollmentRepository enrollments;
  @Autowired AssignmentRepository assignments;
  @Autowired SubmissionRepository submissions;
  @Autowired CourseReviewRepository reviews;

  private record Setup(User teacher, User student, Course course, Lesson lesson) {}

  private Setup setup() {
    String key = java.util.UUID.randomUUID().toString();
    User teacher = catalog.saveUser(new User("Teacher", key + "t@example.test", User.Role.TEACHER));
    User student = catalog.saveUser(new User("Student", key + "s@example.test", User.Role.STUDENT));
    Category category = catalog.saveCategory(new Category("Category " + key, "Test"));
    Course course =
        catalog.saveCourse(
            new Course("Course " + key, "Test", category, teacher, java.util.Set.of()));
    CourseModule module = catalog.saveModule(course.getId(), new CourseModule("Module", "", 1));
    Lesson lesson = catalog.saveLesson(module.getId(), new Lesson("Lesson", "", 1));
    return new Setup(teacher, student, course, lesson);
  }

  @Test
  void enrollmentEnforcesUniqueStudentCoursePair() {
    Setup s = setup();
    Enrollment enrollment = coursework.enroll(s.course().getId(), s.student().getId());
    assertNotNull(enrollments.findById(enrollment.getId()).orElseThrow());
    assertEquals(1, coursework.courseEnrollments(s.course().getId()).size());
    assertThrows(
        ResponseStatusException.class,
        () -> coursework.enroll(s.course().getId(), s.student().getId()));
    coursework.unenroll(s.course().getId(), s.student().getId());
    assertTrue(
        enrollments.findByStudentIdAndCourseId(s.student().getId(), s.course().getId()).isEmpty());
  }

  @Test
  void assignmentSubmissionAndGradingEnforceRules() {
    Setup s = setup();
    coursework.enroll(s.course().getId(), s.student().getId());
    Assignment assignment =
        coursework.createAssignment(
            s.lesson().getId(), s.teacher().getId(), "Homework", "Implement ORM", null, 10);
    Submission submission = coursework.submit(assignment.getId(), s.student().getId(), "Solution");
    assertThrows(
        ResponseStatusException.class,
        () -> coursework.submit(assignment.getId(), s.student().getId(), "Retry"));
    coursework.grade(submission.getId(), s.teacher().getId(), 8, "Good");
    assertEquals(8, submissions.findById(submission.getId()).orElseThrow().getScore());
    assertThrows(
        ResponseStatusException.class,
        () -> coursework.grade(submission.getId(), s.teacher().getId(), 11, "Too high"));
  }

  @Test
  void assignmentCrudPersistsUpdatesAndDeletes() {
    Setup s = setup();
    Assignment assignment =
        coursework.createAssignment(
            s.lesson().getId(),
            s.teacher().getId(),
            "Draft",
            "Details",
            Instant.now().plusSeconds(600),
            5);
    coursework.updateAssignment(
        assignment.getId(), s.teacher().getId(), "Updated", "New details", null, 20);
    assertEquals("Updated", assignments.findById(assignment.getId()).orElseThrow().getTitle());
    coursework.deleteAssignment(assignment.getId(), s.teacher().getId());
    assertTrue(assignments.findById(assignment.getId()).isEmpty());
  }

  @Test
  void enrolledStudentCanCreateOneReviewAndDeleteOwnReview() {
    Setup s = setup();
    coursework.enroll(s.course().getId(), s.student().getId());
    CourseReview review =
        coursework.createReview(s.course().getId(), s.student().getId(), 5, "Clear course");
    assertEquals(1, coursework.courseReviews(s.course().getId()).size());
    assertThrows(
        ResponseStatusException.class,
        () -> coursework.createReview(s.course().getId(), s.student().getId(), 4, "Again"));
    coursework.deleteReview(review.getId(), s.student().getId());
    assertTrue(reviews.findById(review.getId()).isEmpty());
  }
}
