package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "lesson_materials")
public class LessonMaterial {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String title;

  @NotBlank
  @Column(nullable = false)
  private String url;

  @NotBlank
  @Column(nullable = false)
  private String materialType;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private Lesson lesson;

  protected LessonMaterial() {}

  public LessonMaterial(String title, String url, String materialType) {
    this.title = title;
    this.url = url;
    this.materialType = materialType;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getUrl() {
    return url;
  }

  public String getMaterialType() {
    return materialType;
  }

  void setLesson(Lesson l) {
    lesson = l;
  }

  public void update(String title, String url, String type) {
    this.title = title;
    this.url = url;
    this.materialType = type;
  }
}
