package ru.ormcourse.platform.coursework;

import jakarta.persistence.*;
import java.time.Instant;
import ru.ormcourse.platform.catalog.Course;
import ru.ormcourse.platform.catalog.User;

@Entity
@Table(
    name = "enrollments",
    uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "student_id"}))
public class Enrollment {
  public enum Status {
    ACTIVE,
    COMPLETED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "course_id", nullable = false)
  private Course course;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id", nullable = false)
  private User student;

  @Column(nullable = false)
  private Instant enrolledAt = Instant.now();

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.ACTIVE;

  protected Enrollment() {}

  public Enrollment(Course course, User student) {
    this.course = course;
    this.student = student;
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

  public Instant getEnrolledAt() {
    return enrolledAt;
  }

  public Status getStatus() {
    return status;
  }
}
