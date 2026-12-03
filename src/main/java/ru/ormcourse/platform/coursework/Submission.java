package ru.ormcourse.platform.coursework;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import ru.ormcourse.platform.catalog.User;

@Entity
@Table(
    name = "submissions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id"}))
public class Submission {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "assignment_id", nullable = false)
  private Assignment assignment;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id", nullable = false)
  private User student;

  @NotBlank
  @Column(nullable = false, columnDefinition = "text")
  private String content;

  @Column(nullable = false)
  private Instant submittedAt = Instant.now();

  private Integer score;

  @Column(columnDefinition = "text")
  private String feedback;

  protected Submission() {}

  public Submission(Assignment assignment, User student, String content) {
    this.assignment = assignment;
    this.student = student;
    this.content = content;
  }

  public void grade(int score, String feedback) {
    this.score = score;
    this.feedback = feedback;
  }

  public Long getId() {
    return id;
  }

  public Assignment getAssignment() {
    return assignment;
  }

  public User getStudent() {
    return student;
  }

  public String getContent() {
    return content;
  }

  public Instant getSubmittedAt() {
    return submittedAt;
  }

  public Integer getScore() {
    return score;
  }

  public String getFeedback() {
    return feedback;
  }
}
