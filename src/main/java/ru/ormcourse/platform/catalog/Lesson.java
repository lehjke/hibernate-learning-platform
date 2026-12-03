package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "lessons")
public class Lesson {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String title;

  @Column(columnDefinition = "text")
  private String content;

  @Column(nullable = false)
  private int position;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private CourseModule module;

  @OneToMany(
      mappedBy = "lesson",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  private List<LessonMaterial> materials = new ArrayList<>();

  @OneToMany(
      mappedBy = "lesson",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  @OrderBy("startsAt ASC")
  private List<LessonSession> sessions = new ArrayList<>();

  protected Lesson() {}

  public Lesson(String title, String content, int position) {
    this.title = title;
    this.content = content;
    this.position = position;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getContent() {
    return content;
  }

  public int getPosition() {
    return position;
  }

  public CourseModule getModule() {
    return module;
  }

  public List<LessonMaterial> getMaterials() {
    return materials;
  }

  public List<LessonSession> getSessions() {
    return sessions;
  }

  void setModule(CourseModule m) {
    module = m;
  }

  public void update(String title, String content, int position) {
    this.title = title;
    this.content = content;
    this.position = position;
  }

  public void addMaterial(LessonMaterial m) {
    materials.add(m);
    m.setLesson(this);
  }

  public void addSession(LessonSession s) {
    sessions.add(s);
    s.setLesson(this);
  }
}
