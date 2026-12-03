package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "lesson_sessions")
public class LessonSession {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private Lesson lesson;

  @NotNull
  @Column(nullable = false)
  private LocalDateTime startsAt;

  @NotNull
  @Column(nullable = false)
  private LocalDateTime endsAt;

  private String location;

  protected LessonSession() {}

  public LessonSession(LocalDateTime startsAt, LocalDateTime endsAt, String location) {
    if (!endsAt.isAfter(startsAt))
      throw new IllegalArgumentException("endsAt must be after startsAt");
    this.startsAt = startsAt;
    this.endsAt = endsAt;
    this.location = location;
  }

  public Long getId() {
    return id;
  }

  public Lesson getLesson() {
    return lesson;
  }

  public LocalDateTime getStartsAt() {
    return startsAt;
  }

  public LocalDateTime getEndsAt() {
    return endsAt;
  }

  public String getLocation() {
    return location;
  }

  void setLesson(Lesson l) {
    lesson = l;
  }

  public void update(LocalDateTime start, LocalDateTime end, String location) {
    if (!end.isAfter(start)) throw new IllegalArgumentException("endsAt must be after startsAt");
    this.startsAt = start;
    this.endsAt = end;
    this.location = location;
  }
}
