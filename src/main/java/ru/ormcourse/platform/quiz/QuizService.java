package ru.ormcourse.platform.quiz;

import static ru.ormcourse.platform.quiz.QuizDtos.*;

import jakarta.transaction.Transactional;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.ormcourse.platform.catalog.CatalogService;
import ru.ormcourse.platform.catalog.CourseModule;
import ru.ormcourse.platform.catalog.User;
import ru.ormcourse.platform.coursework.CourseworkService;

@Service
@Transactional
public class QuizService {
  private final QuizRepository quizzes;
  private final QuizSubmissionRepository submissions;
  private final CatalogService catalog;
  private final CourseworkService coursework;

  public QuizService(
      QuizRepository quizzes,
      QuizSubmissionRepository submissions,
      CatalogService catalog,
      CourseworkService coursework) {
    this.quizzes = quizzes;
    this.submissions = submissions;
    this.catalog = catalog;
    this.coursework = coursework;
  }

  public QuizView save(long moduleId, QuizInput input) {
    User teacher = catalog.requireTeacher(input.teacherId());
    CourseModule module = catalog.requireModule(moduleId);
    if (!module.getCourse().getTeacher().getId().equals(teacher.getId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Only the course teacher can edit its quiz");
    }
    Quiz quiz = quizzes.lockByModuleId(moduleId).orElse(null);
    if (quiz != null && submissions.existsByQuizId(quiz.getId())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Quiz cannot change after a student attempt");
    }
    if (quiz == null) quiz = new Quiz(input.title(), module);
    else {
      quiz.setTitle(input.title());
      quiz.clearQuestions();
    }
    for (QuestionInput questionInput : input.questions()) {
      validateQuestion(questionInput);
      Question question = new Question(questionInput.text(), questionInput.type());
      for (OptionInput option : questionInput.options())
        question.addOption(new AnswerOption(option.text(), option.correct()));
      quiz.addQuestion(question);
    }
    return view(quizzes.save(quiz));
  }

  public QuizView getByModule(long moduleId) {
    catalog.requireModule(moduleId);
    Quiz quiz = quizzes.findByModuleId(moduleId).orElseThrow(() -> notFound("Quiz not found"));
    return view(quiz);
  }

  public QuizView get(long quizId) {
    return view(requireQuiz(quizId));
  }

  public void delete(long quizId, long teacherId) {
    Quiz quiz = quizzes.lockById(quizId).orElseThrow(() -> notFound("Quiz not found"));
    User teacher = catalog.requireTeacher(teacherId);
    if (!quiz.getModule().getCourse().getTeacher().getId().equals(teacher.getId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Only the course teacher can delete its quiz");
    }
    if (submissions.existsByQuizId(quizId))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Quiz has student results");
    quizzes.delete(quiz);
  }

  public Result take(long quizId, AttemptInput input) {
    Quiz quiz = quizzes.lockById(quizId).orElseThrow(() -> notFound("Quiz not found"));
    User student = catalog.requireStudent(input.studentId());
    coursework.requireEnrollment(student.getId(), quiz.getModule().getCourse().getId());
    if (submissions.existsByQuizIdAndStudentId(quizId, student.getId())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "A student may submit this quiz once");
    }
    Map<Long, Question> questions =
        quiz.getQuestions().stream()
            .collect(Collectors.toMap(Question::getId, Function.identity()));
    Map<Long, AnswerInput> answers =
        input.answers().stream()
            .collect(
                Collectors.toMap(
                    AnswerInput::questionId,
                    Function.identity(),
                    (a, b) -> {
                      throw new ResponseStatusException(
                          HttpStatus.BAD_REQUEST, "Duplicate question answer");
                    }));
    if (!answers.keySet().equals(questions.keySet()))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Answer every quiz question exactly once");
    int correct = 0;
    for (Question question : questions.values()) {
      AnswerInput answer = answers.get(question.getId());
      Set<Long> selected = new HashSet<>(answer.optionIds());
      if (selected.size() != answer.optionIds().size())
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate answer option");
      Map<Long, AnswerOption> options =
          question.getOptions().stream()
              .collect(Collectors.toMap(AnswerOption::getId, Function.identity()));
      if (!options.keySet().containsAll(selected))
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Answer option does not belong to its question");
      if (question.getType() == Question.Type.SINGLE_CHOICE && selected.size() != 1)
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Single-choice question requires one option");
      Set<Long> expected =
          options.values().stream()
              .filter(AnswerOption::isCorrect)
              .map(AnswerOption::getId)
              .collect(Collectors.toSet());
      if (selected.equals(expected)) correct++;
    }
    return result(submissions.save(new QuizSubmission(quiz, student, correct, questions.size())));
  }

  public List<Result> quizResults(long quizId) {
    requireQuiz(quizId);
    return submissions.findByQuizIdOrderByTakenAtDesc(quizId).stream().map(this::result).toList();
  }

  public List<Result> studentResults(long studentId) {
    catalog.requireStudent(studentId);
    return submissions.findByStudentIdOrderByTakenAtDesc(studentId).stream()
        .map(this::result)
        .toList();
  }

  private void validateQuestion(QuestionInput input) {
    if (input.options().size() < 2)
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Each question needs at least two options");
    long correct = input.options().stream().filter(OptionInput::correct).count();
    if (correct == 0 || (input.type() == Question.Type.SINGLE_CHOICE && correct != 1))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Select one correct option for single-choice and at least one for multiple-choice");
  }

  private Quiz requireQuiz(long id) {
    return quizzes.findById(id).orElseThrow(() -> notFound("Quiz not found"));
  }

  private ResponseStatusException notFound(String message) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
  }

  private QuizView view(Quiz quiz) {
    return new QuizView(
        quiz.getId(),
        quiz.getTitle(),
        quiz.getModule().getId(),
        quiz.getQuestions().stream()
            .map(
                q ->
                    new PublicQuestion(
                        q.getId(),
                        q.getText(),
                        q.getType(),
                        q.getOptions().stream()
                            .map(o -> new PublicOption(o.getId(), o.getText()))
                            .toList()))
            .toList());
  }

  private Result result(QuizSubmission submission) {
    return new Result(
        submission.getId(),
        submission.getQuiz().getId(),
        submission.getStudent().getId(),
        submission.getScore(),
        submission.getCorrectAnswers(),
        submission.getTotalQuestions(),
        submission.getTakenAt());
  }
}
