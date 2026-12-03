package ru.ormcourse.platform.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class QuizDtos {
  private QuizDtos() {}

  public record OptionInput(@NotBlank @Size(max = 1000) String text, boolean correct) {}

  public record QuestionInput(
      @NotBlank @Size(max = 2000) String text,
      @NotNull Question.Type type,
      @NotEmpty List<@NotNull @Valid OptionInput> options) {}

  public record QuizInput(
      @Positive long teacherId,
      @NotBlank @Size(max = 180) String title,
      @NotEmpty List<@NotNull @Valid QuestionInput> questions) {}

  public record PublicOption(long id, String text) {}

  public record PublicQuestion(
      long id, String text, Question.Type type, List<PublicOption> options) {}

  public record QuizView(long id, String title, long moduleId, List<PublicQuestion> questions) {}

  public record AnswerInput(
      @Positive long questionId, @NotEmpty List<@NotNull @Positive Long> optionIds) {}

  public record AttemptInput(
      @Positive long studentId, @NotEmpty List<@NotNull @Valid AnswerInput> answers) {}

  public record Result(
      long id,
      long quizId,
      long studentId,
      int score,
      int correctAnswers,
      int totalQuestions,
      Instant takenAt) {}
}
