package ru.ormcourse.platform.coursework;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import ru.ormcourse.platform.catalog.Lesson;

@Entity
@Table(name = "assignments")
public class Assignment {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "lesson_id", nullable = false)
  private Lesson lesson;

  @NotBlank
  @Column(nullable = false)
  private String title;

  @NotBlank
  @Column(nullable = false, columnDefinition = "text")
  private String description;

  private Instant dueAt;

  @Positive
  @Column(nullable = false)
  private int maxScore;

  @OneToMany(mappedBy = "assignment", fetch = FetchType.LAZY)
  private List<Submission> submissions = new ArrayList<>();

  protected Assignment() {}

  public Assignment(Lesson lesson, String title, String description, Instant dueAt, int maxScore) {
    update(title, description, dueAt, maxScore);
    this.lesson = lesson;
  }

  public void update(String title, String description, Instant dueAt, int maxScore) {
    this.title = title;
    this.description = description;
    this.dueAt = dueAt;
    this.maxScore = maxScore;
  }

  public Long getId() {
    return id;
  }

  public Lesson getLesson() {
    return lesson;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public Instant getDueAt() {
    return dueAt;
  }

  public int getMaxScore() {
    return maxScore;
  }
}
