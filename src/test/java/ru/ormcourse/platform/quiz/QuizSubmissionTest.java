package ru.ormcourse.platform.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.ormcourse.platform.catalog.CourseModule;
import ru.ormcourse.platform.catalog.User;

class QuizSubmissionTest {
  @ParameterizedTest
  @CsvSource({"0,0", "1,33", "2,67", "3,100"})
  void roundsScoreToTheNearestPercent(int correctAnswers, int score) {
    var module = new CourseModule("Associations", null, 1);
    var quiz = new Quiz("JPA quiz", module);
    var student = new User("Student", "student@orm.example", User.Role.STUDENT);

    var attempt = new QuizSubmission(quiz, student, correctAnswers, 3);

    assertThat(attempt.getScore()).isEqualTo(score);
    assertThat(attempt.getCorrectAnswers()).isEqualTo(correctAnswers);
    assertThat(attempt.getTotalQuestions()).isEqualTo(3);
  }
}
