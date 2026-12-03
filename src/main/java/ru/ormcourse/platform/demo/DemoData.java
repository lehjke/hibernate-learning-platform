package ru.ormcourse.platform.demo;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.ormcourse.platform.catalog.Category;
import ru.ormcourse.platform.catalog.CategoryRepository;
import ru.ormcourse.platform.catalog.Course;
import ru.ormcourse.platform.catalog.CourseModule;
import ru.ormcourse.platform.catalog.CourseRepository;
import ru.ormcourse.platform.catalog.Lesson;
import ru.ormcourse.platform.catalog.LessonMaterial;
import ru.ormcourse.platform.catalog.LessonSession;
import ru.ormcourse.platform.catalog.Tag;
import ru.ormcourse.platform.catalog.TagRepository;
import ru.ormcourse.platform.catalog.User;
import ru.ormcourse.platform.catalog.UserRepository;
import ru.ormcourse.platform.coursework.CourseworkService;
import ru.ormcourse.platform.quiz.Question;
import ru.ormcourse.platform.quiz.QuizDtos.AnswerInput;
import ru.ormcourse.platform.quiz.QuizDtos.AttemptInput;
import ru.ormcourse.platform.quiz.QuizDtos.OptionInput;
import ru.ormcourse.platform.quiz.QuizDtos.QuestionInput;
import ru.ormcourse.platform.quiz.QuizDtos.QuizInput;
import ru.ormcourse.platform.quiz.QuizService;

@Component
@Profile("demo")
class DemoData implements ApplicationRunner {
  private final UserRepository users;
  private final CategoryRepository categories;
  private final TagRepository tags;
  private final CourseRepository courses;
  private final CourseworkService coursework;
  private final QuizService quizzes;

  DemoData(
      UserRepository users,
      CategoryRepository categories,
      TagRepository tags,
      CourseRepository courses,
      CourseworkService coursework,
      QuizService quizzes) {
    this.users = users;
    this.categories = categories;
    this.tags = tags;
    this.courses = courses;
    this.coursework = coursework;
    this.quizzes = quizzes;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments arguments) {
    if (users.count() > 0) return;

    User instructor = new User("Антон Власов", "teacher@orm.example", User.Role.TEACHER);
    instructor.setProfile(
        new ru.ormcourse.platform.catalog.Profile(
            "Ведёт практикум по проектированию моделей данных на Java.", null));
    users.save(instructor);
    User alina = users.save(new User("Алина Соколова", "alina@orm.example", User.Role.STUDENT));
    User maxim = users.save(new User("Максим Орлов", "maxim@orm.example", User.Role.STUDENT));

    Category category =
        categories.save(new Category("Разработка на Java", "Серверные приложения и базы данных"));
    Tag jpa = tags.save(new Tag("JPA"));
    Tag hibernate = tags.save(new Tag("Hibernate"));
    Course course =
        new Course(
            "ORM и Hibernate",
            "Спроектируйте модель данных на JPA, проверьте каскады и разберите, какие запросы"
                + " Hibernate отправляет в PostgreSQL.",
            category,
            instructor,
            Set.of(jpa, hibernate));

    CourseModule modeling =
        new CourseModule(
            "Модель данных и связи",
            "От таблиц и внешних ключей к сущностям, каскадам и управляемым объектам.",
            1);
    Lesson mapping =
        new Lesson(
            "Первая сущность JPA",
            "Создайте класс с @Entity и полем @Id. Сохраните объект репозиторием и проверьте строку"
                + " в PostgreSQL.",
            1);
    mapping.addMaterial(
        new LessonMaterial(
            "Руководство Hibernate по модели данных",
            "https://docs.hibernate.org/orm/6.6/userguide/html_single/#domain-model",
            "LINK"));
    modeling.addLesson(mapping);
    modeling.addLesson(
        new Lesson(
            "Связи и каскады",
            "У сущности Lesson хранится внешний ключ модуля. При добавлении урока обновите обе"
                + " стороны связи.",
            2));
    course.addModule(modeling);

    CourseModule loading =
        new CourseModule(
            "Транзакции и ленивая загрузка",
            "Границы контекста персистентности, LazyInitializationException и выборка данных для"
                + " API.",
            2);
    Lesson lazy =
        new Lesson(
            "Когда загружаются коллекции",
            "Загрузите курс в транзакции. Вызовите getModules().size() после её завершения и"
                + " сравните с чтением внутри транзакции.",
            1);
    loading.addLesson(lazy);
    loading.addLesson(
        new Lesson(
            "DTO и запросы с подгрузкой",
            "Сравните число SQL-запросов обычной выборки, проекции и выборки с JOIN FETCH.",
            2));
    course.addModule(loading);

    LocalDate today = LocalDate.now(ZoneId.of("Europe/Moscow"));
    mapping.addSession(
        new LessonSession(
            today.plusDays(2).atTime(18, 30), today.plusDays(2).atTime(20, 0), "Онлайн"));
    lazy.addSession(
        new LessonSession(
            today.plusDays(9).atTime(18, 30), today.plusDays(9).atTime(20, 0), "Онлайн"));
    courses.saveAndFlush(course);

    coursework.enroll(course.getId(), alina.getId());
    coursework.enroll(course.getId(), maxim.getId());
    Instant due = Instant.now().plus(Duration.ofDays(30));
    var assignment =
        coursework.createAssignment(
            mapping.getId(),
            instructor.getId(),
            "Смоделировать учебный курс",
            "Опишите сущности Course и Lesson, настройте связь и подтвердите каскадное сохранение"
                + " интеграционным тестом.",
            due,
            10);
    coursework.createAssignment(
        lazy.getId(),
        instructor.getId(),
        "Воспроизвести LazyInitializationException",
        "Покажите два теста: чтение ленивой коллекции после закрытия транзакции и подготовку DTO"
            + " внутри неё.",
        due.plus(Duration.ofDays(7)),
        10);
    var solution =
        coursework.submit(
            assignment.getId(),
            maxim.getId(),
            "Внешний ключ хранится на стороне Lesson. Тест сохраняет Course и проверяет урок после"
                + " очистки EntityManager.");
    coursework.grade(
        solution.getId(),
        instructor.getId(),
        9,
        "Добавьте проверку удаления уроков при удалении курса.");
    coursework.createReview(
        course.getId(), maxim.getId(), 5, "Хорошо видно, как аннотации отражаются в схеме.");

    var quiz =
        quizzes.save(
            modeling.getId(),
            new QuizInput(
                instructor.getId(),
                "Проверка модели JPA",
                List.of(
                    new QuestionInput(
                        "Какая аннотация отмечает первичный ключ?",
                        Question.Type.SINGLE_CHOICE,
                        List.of(
                            new OptionInput("@Id", true),
                            new OptionInput("@Entity", false),
                            new OptionInput("@Column", false))),
                    new QuestionInput(
                        "Какие связи отображают коллекции?",
                        Question.Type.MULTIPLE_CHOICE,
                        List.of(
                            new OptionInput("@OneToMany", true),
                            new OptionInput("@ManyToMany", true),
                            new OptionInput("@ManyToOne", false))))));
    var first = quiz.questions().get(0);
    var second = quiz.questions().get(1);
    quizzes.take(
        quiz.id(),
        new AttemptInput(
            maxim.getId(),
            List.of(
                new AnswerInput(first.id(), List.of(first.options().get(0).id())),
                new AnswerInput(
                    second.id(),
                    List.of(second.options().get(0).id(), second.options().get(1).id())))));
  }
}
