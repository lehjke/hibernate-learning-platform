package ru.ormcourse.platform.quiz;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.ormcourse.platform.PostgresIntegrationTest;
import ru.ormcourse.platform.catalog.*;
import ru.ormcourse.platform.coursework.CourseworkService;

class QuizControllerIntegrationTest extends PostgresIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @Autowired UserRepository users;
  @Autowired CategoryRepository categories;
  @Autowired CourseRepository courses;
  @Autowired CourseworkService coursework;

  long teacherId;
  long studentId;
  long moduleId;
  long quizId;
  long questionId;
  long correctOptionId;
  long wrongOptionId;
  long multiQuestionId;
  long firstMultiCorrectId;
  long secondMultiCorrectId;

  @BeforeEach
  void setUp() throws Exception {
    User teacher =
        users.save(
            new User(
                "Teacher", "teacher-" + System.nanoTime() + "@example.test", User.Role.TEACHER));
    User student =
        users.save(
            new User(
                "Student", "student-" + System.nanoTime() + "@example.test", User.Role.STUDENT));
    teacherId = teacher.getId();
    studentId = student.getId();
    Category category = categories.save(new Category("Category " + System.nanoTime(), "Test"));
    Course course = new Course("Course", "Test", category, teacher, null);
    CourseModule module = new CourseModule("Module", "Test", 1);
    course.addModule(module);
    courses.save(course);
    moduleId = module.getId();
    coursework.enroll(course.getId(), studentId);
    String saved =
        mvc.perform(
                put("/api/modules/{id}/quiz", moduleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
{"teacherId":%d,"title":"Basics","questions":[{"text":"Which?","type":"SINGLE_CHOICE","options":[{"text":"Correct","correct":true},{"text":"Wrong","correct":false}]},{"text":"Select both","type":"MULTIPLE_CHOICE","options":[{"text":"One","correct":true},{"text":"Two","correct":true},{"text":"Three","correct":false}]}]}
"""
                            .formatted(teacherId)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode quiz = mapper.readTree(saved);
    quizId = quiz.get("id").asLong();
    questionId = quiz.at("/questions/0/id").asLong();
    correctOptionId = quiz.at("/questions/0/options/0/id").asLong();
    wrongOptionId = quiz.at("/questions/0/options/1/id").asLong();
    multiQuestionId = quiz.at("/questions/1/id").asLong();
    firstMultiCorrectId = quiz.at("/questions/1/options/0/id").asLong();
    secondMultiCorrectId = quiz.at("/questions/1/options/1/id").asLong();
  }

  @Test
  void quizHidesAnswerKeyAndPersistsOneScoredAttempt() throws Exception {
    mvc.perform(get("/api/quizzes/{id}", quizId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist());
    mvc.perform(
            post("/api/quizzes/{id}/submissions", quizId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"studentId":%d,"answers":[{"questionId":%d,"optionIds":[%d]},{"questionId":%d,"optionIds":[%d,%d]}]}
"""
                        .formatted(
                            studentId,
                            questionId,
                            correctOptionId,
                            multiQuestionId,
                            firstMultiCorrectId,
                            secondMultiCorrectId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.score", is(100)))
        .andExpect(jsonPath("$.correctAnswers", is(2)));
    mvc.perform(get("/api/users/{id}/quiz-submissions", studentId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));
    mvc.perform(
            put("/api/modules/{id}/quiz", moduleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"teacherId":%d,"title":"Changed","questions":[{"text":"Q","type":"SINGLE_CHOICE","options":[{"text":"A","correct":true},{"text":"B","correct":false}]}]}
"""
                        .formatted(teacherId)))
        .andExpect(status().isConflict());
  }

  @Test
  void rejectsWrongRoleUnenrolledStudentAndMultipleAnswersForSingleChoice() throws Exception {
    User other =
        users.save(
            new User("Other", "other-" + System.nanoTime() + "@example.test", User.Role.STUDENT));
    mvc.perform(
            post("/api/quizzes/{id}/submissions", quizId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"studentId":%d,"answers":[{"questionId":%d,"optionIds":[%d]},{"questionId":%d,"optionIds":[%d,%d]}]}
"""
                        .formatted(
                            other.getId(),
                            questionId,
                            correctOptionId,
                            multiQuestionId,
                            firstMultiCorrectId,
                            secondMultiCorrectId)))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/api/quizzes/{id}/submissions", quizId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"studentId":%d,"answers":[{"questionId":%d,"optionIds":[%d,%d]},{"questionId":%d,"optionIds":[%d,%d]}]}
"""
                        .formatted(
                            studentId,
                            questionId,
                            correctOptionId,
                            wrongOptionId,
                            multiQuestionId,
                            firstMultiCorrectId,
                            secondMultiCorrectId)))
        .andExpect(status().isBadRequest());
    mvc.perform(
            put("/api/modules/{id}/quiz", moduleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"teacherId":%d,"title":"No","questions":[{"text":"Q","type":"SINGLE_CHOICE","options":[{"text":"A","correct":true},{"text":"B","correct":false}]}]}
"""
                        .formatted(studentId)))
        .andExpect(status().isBadRequest());
  }
}
