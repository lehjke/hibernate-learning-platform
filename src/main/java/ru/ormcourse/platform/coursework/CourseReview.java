package ru.ormcourse.platform.coursework;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import ru.ormcourse.platform.catalog.Course;
import ru.ormcourse.platform.catalog.User;

@Entity
@Table(
    name = "course_reviews",
    uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "student_id"}))
public class CourseReview {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "course_id", nullable = false)
  private Course course;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id", nullable = false)
  private User student;

  @Min(1)
  @Max(5)
  @Column(nullable = false)
  private int rating;

  @Column(columnDefinition = "text")
  private String comment;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  protected CourseReview() {}

  public CourseReview(Course course, User student, int rating, String comment) {
    this.course = course;
    this.student = student;
    this.rating = rating;
    this.comment = comment;
  }

  public Long getId() {
    return id;
  }

  public Course getCourse() {
    return course;
  }

  public User getStudent() {
    return student;
  }

  public int getRating() {
    return rating;
  }

  public String getComment() {
    return comment;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
