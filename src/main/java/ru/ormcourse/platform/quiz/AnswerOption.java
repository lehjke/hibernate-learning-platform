package ru.ormcourse.platform.quiz;

import jakarta.persistence.*;

@Entity
@Table(name = "answer_options")
public class AnswerOption {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 1000)
  private String text;

  @Column(name = "is_correct", nullable = false)
  private boolean correct;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "question_id", nullable = false)
  private Question question;

  protected AnswerOption() {}

  AnswerOption(String text, boolean correct) {
    this.text = text;
    this.correct = correct;
  }

  public Long getId() {
    return id;
  }

  public String getText() {
    return text;
  }

  public boolean isCorrect() {
    return correct;
  }

  public Question getQuestion() {
    return question;
  }

  void setQuestion(Question question) {
    this.question = question;
  }
}
