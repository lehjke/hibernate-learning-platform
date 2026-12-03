package ru.ormcourse.platform.coursework;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.ormcourse.platform.catalog.*;
import ru.ormcourse.platform.coursework.repository.*;

@Service
@Transactional
public class CourseworkService {
  private final CatalogService catalog;
  private final EnrollmentRepository enrollments;
  private final AssignmentRepository assignments;
  private final SubmissionRepository submissions;
  private final CourseReviewRepository reviews;

  public CourseworkService(
      CatalogService catalog,
      EnrollmentRepository enrollments,
      AssignmentRepository assignments,
      SubmissionRepository submissions,
      CourseReviewRepository reviews) {
    this.catalog = catalog;
    this.enrollments = enrollments;
    this.assignments = assignments;
    this.submissions = submissions;
    this.reviews = reviews;
  }

  public void requireEnrollment(long studentId, long courseId) {
    if (enrollments
        .findByStudentIdAndCourseId(studentId, courseId)
        .filter(e -> e.getStatus() == Enrollment.Status.ACTIVE)
        .isEmpty())
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Student is not enrolled in this course");
  }

  public Enrollment enroll(long courseId, long studentId) {
    Course course = catalog.requireCourse(courseId);
    User student = catalog.requireStudent(studentId);
    if (enrollments.findByStudentIdAndCourseId(studentId, courseId).isPresent())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Student is already enrolled");
    return enrollments.save(new Enrollment(course, student));
  }

  public void unenroll(long courseId, long studentId) {
    Enrollment enrollment =
        enrollments
            .findByStudentIdAndCourseId(studentId, courseId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));
    enrollments.delete(enrollment);
  }

  @Transactional(readOnly = true)
  public List<Enrollment> courseEnrollments(long id) {
    catalog.requireCourse(id);
    return enrollments.findByCourseId(id);
  }

  @Transactional(readOnly = true)
  public List<Enrollment> studentEnrollments(long id) {
    catalog.requireStudent(id);
    return enrollments.findByStudentId(id);
  }

  public Assignment createAssignment(
      long lessonId,
      long teacherId,
      String title,
      String description,
      Instant dueAt,
      int maxScore) {
    Lesson lesson = catalog.requireLesson(lessonId);
    User teacher = catalog.requireTeacher(teacherId);
    if (!lesson.getModule().getCourse().getTeacher().getId().equals(teacher.getId()))
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Only the course teacher can manage assignments");
    if (maxScore <= 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "maxScore must be positive");
    return assignments.save(new Assignment(lesson, title, description, dueAt, maxScore));
  }

  @Transactional(readOnly = true)
  public Assignment requireAssignment(long id) {
    return assignments
        .findById(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment not found"));
  }

  @Transactional(readOnly = true)
  public List<Assignment> lessonAssignments(long id) {
    catalog.requireLesson(id);
    return assignments.findByLessonId(id);
  }

  @Transactional(readOnly = true)
  public List<Submission> assignmentSubmissions(long id) {
    requireAssignment(id);
    return submissions.findByAssignmentId(id);
  }

  @Transactional(readOnly = true)
  public List<Submission> studentAssignments(long id) {
    catalog.requireStudent(id);
    return submissions.findByStudentId(id);
  }

  public void deleteAssignment(long id, long teacherId) {
    Assignment assignment = lockAssignment(id);
    assertTeacher(assignment, teacherId);
    if (submissions.existsByAssignmentId(id)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "У задания есть отправленные решения.");
    }
    assignments.delete(assignment);
  }

  private Assignment lockAssignment(long id) {
    return assignments
        .lockById(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Задание не найдено."));
  }

  public Assignment updateAssignment(
      long id, long teacherId, String title, String description, Instant dueAt, int maxScore) {
    Assignment a = lockAssignment(id);
    assertTeacher(a, teacherId);
    if (maxScore <= 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "maxScore must be positive");
    if (submissions.existsByAssignmentIdAndScoreGreaterThan(id, maxScore)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Максимальный балл ниже выставленной оценки.");
    }
    a.update(title, description, dueAt, maxScore);
    return a;
  }

  private void assertTeacher(Assignment a, long teacherId) {
    User teacher = catalog.requireTeacher(teacherId);
    if (!a.getLesson().getModule().getCourse().getTeacher().getId().equals(teacher.getId()))
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Only the course teacher can manage assignments");
  }

  public Submission submit(long assignmentId, long studentId, String content) {
    Assignment a = lockAssignment(assignmentId);
    User student = catalog.requireStudent(studentId);
    long courseId = a.getLesson().getModule().getCourse().getId();
    requireEnrollment(studentId, courseId);
    if (a.getDueAt() != null && Instant.now().isAfter(a.getDueAt()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Assignment deadline has passed");
    if (submissions.findByAssignmentIdAndStudentId(assignmentId, studentId).isPresent())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Submission already exists");
    return submissions.save(new Submission(a, student, content));
  }

  public Submission grade(long submissionId, long teacherId, int score, String feedback) {
    Submission s =
        submissions
            .findById(submissionId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));
    Assignment assignment = lockAssignment(s.getAssignment().getId());
    assertTeacher(assignment, teacherId);
    if (score < 0 || score > assignment.getMaxScore())
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Score must be between zero and maxScore");
    s.grade(score, feedback);
    return s;
  }

  public CourseReview createReview(long courseId, long studentId, int rating, String comment) {
    Course course = catalog.requireCourse(courseId);
    User student = catalog.requireStudent(studentId);
    requireEnrollment(studentId, courseId);
    if (rating < 1 || rating > 5)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
    if (reviews.existsByCourseIdAndStudentId(courseId, studentId))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Review already exists");
    return reviews.save(new CourseReview(course, student, rating, comment));
  }

  @Transactional(readOnly = true)
  public List<CourseReview> courseReviews(long id) {
    catalog.requireCourse(id);
    return reviews.findByCourseId(id);
  }

  public void deleteReview(long id, long studentId) {
    CourseReview r =
        reviews
            .findById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
    if (!r.getStudent().getId().equals(studentId))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    reviews.delete(r);
  }
}
