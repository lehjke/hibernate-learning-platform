package ru.ormcourse.platform.web;

import java.util.List;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(ResponseStatusException.class)
  ProblemDetail domainError(ResponseStatusException exception) {
    return exception.getBody();
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ProblemDetail invalidFields(MethodArgumentNotValidException exception) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Проверьте значения полей запроса.");
    List<FieldError> fields =
        exception.getBindingResult().getFieldErrors().stream()
            .map(error -> new FieldError(error.getField(), error.getDefaultMessage()))
            .toList();
    problem.setProperty("errors", fields);
    return problem;
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ProblemDetail invalidBody() {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST, "Проверьте JSON, типы полей и формат дат ISO 8601.");
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ProblemDetail invalidArgument(MethodArgumentTypeMismatchException exception) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST, "Недопустимое значение параметра «" + exception.getName() + "».");
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail integrityConflict() {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT,
        "Такая запись уже существует или операция конфликтует со связанными данными.");
  }

  record FieldError(String field, String message) {}
}
