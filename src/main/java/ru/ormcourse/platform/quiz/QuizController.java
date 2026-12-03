package ru.ormcourse.platform.quiz;

import static ru.ormcourse.platform.quiz.QuizDtos.*;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class QuizController {
  private final QuizService service;

  public QuizController(QuizService service) {
    this.service = service;
  }

  @PutMapping("/modules/{moduleId}/quiz")
  public QuizView save(@PathVariable long moduleId, @Valid @RequestBody QuizInput input) {
    return service.save(moduleId, input);
  }

  @GetMapping("/modules/{moduleId}/quiz")
  public QuizView byModule(@PathVariable long moduleId) {
    return service.getByModule(moduleId);
  }

  @GetMapping("/quizzes/{quizId}")
  public QuizView get(@PathVariable long quizId) {
    return service.get(quizId);
  }

  @DeleteMapping("/quizzes/{quizId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long quizId, @RequestParam long teacherId) {
    service.delete(quizId, teacherId);
  }

  @PostMapping("/quizzes/{quizId}/submissions")
  @ResponseStatus(HttpStatus.CREATED)
  public Result take(@PathVariable long quizId, @Valid @RequestBody AttemptInput input) {
    return service.take(quizId, input);
  }

  @GetMapping("/quizzes/{quizId}/submissions")
  public List<Result> quizResults(@PathVariable long quizId) {
    return service.quizResults(quizId);
  }

  @GetMapping("/users/{studentId}/quiz-submissions")
  public List<Result> studentResults(@PathVariable long studentId) {
    return service.studentResults(studentId);
  }
}
