package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "courses")
public class Course {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String title;

  @Column(columnDefinition = "text")
  private String description;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private Category category;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private User teacher;

  @OneToMany(
      mappedBy = "course",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  @OrderBy("position ASC")
  private List<CourseModule> modules = new ArrayList<>();

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "course_tags",
      joinColumns = @JoinColumn(name = "course_id"),
      inverseJoinColumns = @JoinColumn(name = "tag_id"))
  private Set<Tag> tags = new LinkedHashSet<>();

  protected Course() {}

  public Course(String title, String description, Category category, User teacher, Set<Tag> tags) {
    this.title = title;
    this.description = description;
    this.category = category;
    this.teacher = teacher;
    if (tags != null) this.tags.addAll(tags);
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

  public Category getCategory() {
    return category;
  }

  public User getTeacher() {
    return teacher;
  }

  public List<CourseModule> getModules() {
    return modules;
  }

  public Set<Tag> getTags() {
    return tags;
  }

  public void update(
      String title, String description, Category category, User teacher, Set<Tag> tags) {
    this.title = title;
    this.description = description;
    this.category = category;
    this.teacher = teacher;
    this.tags.clear();
    if (tags != null) this.tags.addAll(tags);
  }

  public void addModule(CourseModule module) {
    modules.add(module);
    module.setCourse(this);
  }
}
