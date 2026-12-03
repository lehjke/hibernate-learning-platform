package ru.ormcourse.platform.quiz;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "quiz_questions")
public class Question {
  public enum Type {
    SINGLE_CHOICE,
    MULTIPLE_CHOICE
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 2000)
  private String text;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Type type;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "quiz_id", nullable = false)
  private Quiz quiz;

  @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AnswerOption> options = new ArrayList<>();

  protected Question() {}

  Question(String text, Type type) {
    this.text = text;
    this.type = type;
  }

  public Long getId() {
    return id;
  }

  public String getText() {
    return text;
  }

  public Type getType() {
    return type;
  }

  public Quiz getQuiz() {
    return quiz;
  }

  public List<AnswerOption> getOptions() {
    return options;
  }

  void setQuiz(Quiz quiz) {
    this.quiz = quiz;
  }

  void addOption(AnswerOption option) {
    options.add(option);
    option.setQuestion(this);
  }
}
