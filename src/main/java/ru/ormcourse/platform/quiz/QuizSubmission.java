package ru.ormcourse.platform.quiz;

import jakarta.persistence.*;
import java.time.Instant;
import ru.ormcourse.platform.catalog.User;

@Entity
@Table(
    name = "quiz_submissions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"quiz_id", "student_id"}))
public class QuizSubmission {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "quiz_id", nullable = false)
  private Quiz quiz;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id", nullable = false)
  private User student;

  @Column(nullable = false)
  private int score;

  @Column(name = "correct_answers", nullable = false)
  private int correctAnswers;

  @Column(name = "total_questions", nullable = false)
  private int totalQuestions;

  @Column(name = "taken_at", nullable = false)
  private Instant takenAt;

  protected QuizSubmission() {}

  QuizSubmission(Quiz quiz, User student, int correctAnswers, int totalQuestions) {
    this.quiz = quiz;
    this.student = student;
    this.correctAnswers = correctAnswers;
    this.totalQuestions = totalQuestions;
    this.score =
        totalQuestions == 0 ? 0 : (int) Math.round(correctAnswers * 100.0 / totalQuestions);
    this.takenAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public Quiz getQuiz() {
    return quiz;
  }

  public User getStudent() {
    return student;
  }

  public int getScore() {
    return score;
  }

  public int getCorrectAnswers() {
    return correctAnswers;
  }

  public int getTotalQuestions() {
    return totalQuestions;
  }

  public Instant getTakenAt() {
    return takenAt;
  }
}
