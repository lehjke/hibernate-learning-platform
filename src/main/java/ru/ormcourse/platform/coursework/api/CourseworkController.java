package ru.ormcourse.platform.coursework.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.ormcourse.platform.coursework.*;

@RestController
@RequestMapping("/api")
@Transactional
public class CourseworkController {
  private final CourseworkService service;

  public CourseworkController(CourseworkService service) {
    this.service = service;
  }

  public record EnrollmentView(
      long id,
      long courseId,
      long studentId,
      String studentName,
      Instant enrolledAt,
      String status) {
    static EnrollmentView from(Enrollment e) {
      return new EnrollmentView(
          e.getId(),
          e.getCourse().getId(),
          e.getStudent().getId(),
          e.getStudent().getName(),
          e.getEnrolledAt(),
          e.getStatus().name());
    }
  }

  public record EnrollRequest(@Positive long studentId) {}

  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping("/courses/{courseId}/enrollments")
  public EnrollmentView enroll(
      @PathVariable long courseId, @Valid @RequestBody EnrollRequest body) {
    return EnrollmentView.from(service.enroll(courseId, body.studentId()));
  }

  @GetMapping("/courses/{courseId}/enrollments")
  public List<EnrollmentView> courseEnrollments(@PathVariable long courseId) {
    return service.courseEnrollments(courseId).stream().map(EnrollmentView::from).toList();
  }

  @GetMapping("/users/{studentId}/enrollments")
  public List<EnrollmentView> studentEnrollments(@PathVariable long studentId) {
    return service.studentEnrollments(studentId).stream().map(EnrollmentView::from).toList();
  }

  @ResponseStatus(HttpStatus.NO_CONTENT)
  @DeleteMapping("/courses/{courseId}/enrollments/{studentId}")
  public void unenroll(@PathVariable long courseId, @PathVariable long studentId) {
    service.unenroll(courseId, studentId);
  }

  public record AssignmentRequest(
      @Positive long teacherId,
      @NotBlank @Size(max = 180) String title,
      @NotBlank @Size(max = 10000) String description,
      Instant dueAt,
      @Positive int maxScore) {}

  public record AssignmentView(
      long id, long lessonId, String title, String description, Instant dueAt, int maxScore) {
    static AssignmentView from(Assignment a) {
      return new AssignmentView(
          a.getId(),
          a.getLesson().getId(),
          a.getTitle(),
          a.getDescription(),
          a.getDueAt(),
          a.getMaxScore());
    }
  }

  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping("/lessons/{lessonId}/assignments")
  public AssignmentView createAssignment(
      @PathVariable long lessonId, @Valid @RequestBody AssignmentRequest body) {
    return AssignmentView.from(
        service.createAssignment(
            lessonId,
            body.teacherId(),
            body.title(),
            body.description(),
            body.dueAt(),
            body.maxScore()));
  }

  @GetMapping("/lessons/{lessonId}/assignments")
  public List<AssignmentView> lessonAssignments(@PathVariable long lessonId) {
    return service.lessonAssignments(lessonId).stream().map(AssignmentView::from).toList();
  }

  @GetMapping("/assignments/{id}")
  public AssignmentView assignment(@PathVariable long id) {
    return AssignmentView.from(service.requireAssignment(id));
  }

  @PatchMapping("/assignments/{id}")
  public AssignmentView updateAssignment(
      @PathVariable long id, @Valid @RequestBody AssignmentRequest body) {
    return AssignmentView.from(
        service.updateAssignment(
            id, body.teacherId(), body.title(), body.description(), body.dueAt(), body.maxScore()));
  }

  @ResponseStatus(HttpStatus.NO_CONTENT)
  @DeleteMapping("/assignments/{id}")
  public void deleteAssignment(@PathVariable long id, @RequestParam long teacherId) {
    service.deleteAssignment(id, teacherId);
  }

  public record SubmissionRequest(
      @Positive long studentId, @NotBlank @Size(max = 20000) String content) {}

  public record GradeRequest(
      @Positive long teacherId,
      @NotNull @Min(0) Integer score,
      @Size(max = 10000) String feedback) {}

  public record SubmissionView(
      long id,
      long assignmentId,
      long studentId,
      String studentName,
      String content,
      Instant submittedAt,
      Integer score,
      String feedback) {
    static SubmissionView from(Submission s) {
      return new SubmissionView(
          s.getId(),
          s.getAssignment().getId(),
          s.getStudent().getId(),
          s.getStudent().getName(),
          s.getContent(),
          s.getSubmittedAt(),
          s.getScore(),
          s.getFeedback());
    }
  }

  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping("/assignments/{id}/submissions")
  public SubmissionView submit(@PathVariable long id, @Valid @RequestBody SubmissionRequest body) {
    return SubmissionView.from(service.submit(id, body.studentId(), body.content()));
  }

  @GetMapping("/assignments/{id}/submissions")
  public List<SubmissionView> submissions(@PathVariable long id) {
    return service.assignmentSubmissions(id).stream().map(SubmissionView::from).toList();
  }

  @GetMapping("/users/{studentId}/assignments")
  public List<SubmissionView> studentAssignments(@PathVariable long studentId) {
    return service.studentAssignments(studentId).stream().map(SubmissionView::from).toList();
  }

  @PatchMapping("/submissions/{id}/grade")
  public SubmissionView grade(@PathVariable long id, @Valid @RequestBody GradeRequest body) {
    return SubmissionView.from(service.grade(id, body.teacherId(), body.score(), body.feedback()));
  }

  public record ReviewRequest(
      @Positive long studentId, @Min(1) @Max(5) int rating, @Size(max = 5000) String comment) {}

  public record ReviewView(
      long id,
      long courseId,
      long studentId,
      String studentName,
      int rating,
      String comment,
      Instant createdAt) {
    static ReviewView from(CourseReview r) {
      return new ReviewView(
          r.getId(),
          r.getCourse().getId(),
          r.getStudent().getId(),
          r.getStudent().getName(),
          r.getRating(),
          r.getComment(),
          r.getCreatedAt());
    }
  }

  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping("/courses/{courseId}/reviews")
  public ReviewView review(@PathVariable long courseId, @Valid @RequestBody ReviewRequest body) {
    return ReviewView.from(
        service.createReview(courseId, body.studentId(), body.rating(), body.comment()));
  }

  @GetMapping("/courses/{courseId}/reviews")
  public List<ReviewView> reviews(@PathVariable long courseId) {
    return service.courseReviews(courseId).stream().map(ReviewView::from).toList();
  }

  @ResponseStatus(HttpStatus.NO_CONTENT)
  @DeleteMapping("/reviews/{id}")
  public void deleteReview(@PathVariable long id, @RequestParam long studentId) {
    service.deleteReview(id, studentId);
  }
}
