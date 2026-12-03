package ru.ormcourse.platform.quiz;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import ru.ormcourse.platform.catalog.CourseModule;

@Entity
@Table(name = "quizzes")
public class Quiz {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String title;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "module_id", nullable = false, unique = true)
  private CourseModule module;

  @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<Question> questions = new ArrayList<>();

  protected Quiz() {}

  Quiz(String title, CourseModule module) {
    this.title = title;
    this.module = module;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public CourseModule getModule() {
    return module;
  }

  public List<Question> getQuestions() {
    return questions;
  }

  void setTitle(String title) {
    this.title = title;
  }

  void addQuestion(Question question) {
    questions.add(question);
    question.setQuiz(this);
  }

  void clearQuestions() {
    questions.clear();
  }
}
