package ru.ormcourse.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Set;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import ru.ormcourse.platform.catalog.*;
import ru.ormcourse.platform.coursework.CourseworkService;

class PlatformIntegrationTest extends PostgresIntegrationTest {
  @Autowired private JdbcTemplate jdbc;
  @Autowired private CourseRepository courses;
  @Autowired private CourseModuleRepository modules;
  @Autowired private LessonRepository lessons;
  @Autowired private UserRepository users;
  @Autowired private CategoryRepository categories;
  @Autowired private TagRepository tags;
  @Autowired private CourseworkService coursework;
  @Autowired private MockMvc mvc;

  private User teacher;
  private User student;
  private Course course;
  private CourseModule module;
  private Lesson lesson;
  private Tag tag;

  @BeforeEach
  void createCourse() {
    String suffix = UUID.randomUUID().toString();
    teacher =
        users.save(new User("Teacher", "teacher-" + suffix + "@orm.example", User.Role.TEACHER));
    student =
        users.save(new User("Student", "student-" + suffix + "@orm.example", User.Role.STUDENT));
    var category = categories.save(new Category("Category " + suffix, null));
    tag = tags.save(new Tag("JPA " + suffix));
    course = new Course("JPA", "Create/read/update/delete", category, teacher, Set.of(tag));
    module = new CourseModule("Associations", null, 1);
    lesson = new Lesson("Lazy collections", "Read inside a transaction", 1);
    module.addLesson(lesson);
    course.addModule(module);
    courses.saveAndFlush(course);
  }

  @Test
  void postgresCreatesEntityTablesAndManyToManyTable() {
    var tables =
        jdbc.queryForList(
            "select table_name from information_schema.tables where table_schema = 'public'",
            String.class);
    assertThat(tables)
        .contains(
            "app_users",
            "profiles",
            "categories",
            "courses",
            "course_modules",
            "lessons",
            "lesson_materials",
            "lesson_sessions",
            "tags",
            "course_tags",
            "enrollments",
            "assignments",
            "submissions",
            "quizzes",
            "quiz_questions",
            "answer_options",
            "quiz_submissions",
            "course_reviews");
  }

  @Test
  void detachedLazyCollectionRaisesException() {
    var detached = courses.findById(course.getId()).orElseThrow();
    assertThat(Hibernate.isInitialized(detached.getModules())).isFalse();
    assertThatThrownBy(() -> detached.getModules().size())
        .isInstanceOf(LazyInitializationException.class);
  }

  @Test
  void courseDetailReadsLazyTreeBeforeReturningDto() throws Exception {
    mvc.perform(get("/api/courses/{id}", course.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.modules[0].lessons[0].title").value("Lazy collections"));
  }

  @Test
  void courseDeletionCascadesOwnedContentAndPreservesTag() throws Exception {
    mvc.perform(delete("/api/courses/{id}", course.getId())).andExpect(status().isNoContent());
    assertThat(courses.existsById(course.getId())).isFalse();
    assertThat(modules.existsById(module.getId())).isFalse();
    assertThat(lessons.existsById(lesson.getId())).isFalse();
    assertThat(tags.existsById(tag.getId())).isTrue();
  }

  @Test
  void courseWithEnrollmentCannotBeDeleted() throws Exception {
    coursework.enroll(course.getId(), student.getId());
    mvc.perform(delete("/api/courses/{id}", course.getId())).andExpect(status().isConflict());
    assertThat(courses.existsById(course.getId())).isTrue();
    assertThat(lessons.existsById(lesson.getId())).isTrue();
  }

  @Test
  void endBeforeStartReturnsValidationError() throws Exception {
    mvc.perform(
            post("/api/courses/{id}/schedule", course.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"lessonId":%d,"startsAt":"2030-01-02T18:00","endsAt":"2030-01-02T17:00"}
                    """
                        .formatted(lesson.getId())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("timeRangeValid"));
  }

  @Test
  void missingCourseReturnsProblemDetail() throws Exception {
    mvc.perform(get("/api/courses/{id}", Long.MAX_VALUE))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
  }

  @Test
  void submittedWorkPreventsDeletingAssignmentAndReducingGradeCeiling() throws Exception {
    coursework.enroll(course.getId(), student.getId());
    var assignment =
        coursework.createAssignment(lesson.getId(), teacher.getId(), "Task", "Text", null, 10);
    var submission = coursework.submit(assignment.getId(), student.getId(), "Solution");
    coursework.grade(submission.getId(), teacher.getId(), 8, "Feedback");
    mvc.perform(
            delete("/api/assignments/{id}", assignment.getId())
                .param("teacherId", teacher.getId().toString()))
        .andExpect(status().isConflict());
    mvc.perform(
            patch("/api/assignments/{id}", assignment.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"teacherId":%d,"title":"Task","description":"Text","maxScore":5}
                    """
                        .formatted(teacher.getId())))
        .andExpect(status().isConflict());
    assertThat(coursework.assignmentSubmissions(assignment.getId())).hasSize(1);
  }
}
