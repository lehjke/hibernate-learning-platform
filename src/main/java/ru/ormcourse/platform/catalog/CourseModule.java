package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "course_modules")
public class CourseModule {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String title;

  private String description;

  @Column(nullable = false)
  private int position;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private Course course;

  @OneToMany(
      mappedBy = "module",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  @OrderBy("position ASC")
  private List<Lesson> lessons = new ArrayList<>();

  protected CourseModule() {}

  public CourseModule(String title, String description, int position) {
    this.title = title;
    this.description = description;
    this.position = position;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public int getPosition() {
    return position;
  }

  public Course getCourse() {
    return course;
  }

  public List<Lesson> getLessons() {
    return lessons;
  }

  void setCourse(Course c) {
    course = c;
  }

  public void update(String title, String description, int position) {
    this.title = title;
    this.description = description;
    this.position = position;
  }

  public void addLesson(Lesson l) {
    lessons.add(l);
    l.setModule(this);
  }
}
