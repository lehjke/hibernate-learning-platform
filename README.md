# ORM Практикум

Учебная платформа для курса по JPA и Hibernate. На ней можно составить программу и расписание курса, записать студентов, выдать и оценить домашние задания, провести тест и посмотреть результаты. В проекте 17 сущностей JPA, Spring Boot 3.5, Spring Data JPA и PostgreSQL 16.

## Запуск

Для запуска в контейнерах нужны Docker и Docker Compose. Выполните команды в каталоге проекта.

```bash
cp .env.example .env
docker compose up --build -d
```

Откройте [http://localhost:8080](http://localhost:8080). Сборка Maven выполняется внутри контейнера. Если порт занят, задайте `APP_PORT` или `DB_PORT` в `.env`. Для остановки выполните `docker compose down`. Данные сохраняются в томе PostgreSQL.

Для запуска Maven на хосте нужны JDK 17+ и Maven 3.6.3+. Скопируйте `.env.example` в `.env` и запустите PostgreSQL и приложение.

```bash
docker compose up -d --wait db
set -a
. ./.env
set +a
mvn spring-boot:run
```

Для своей базы задайте `DB_URL`, `DB_USER` и `DB_PASSWORD`. Профиль `dev` обновляет схему через Hibernate. Профиль `demo` заполняет базу учебными данными при первом запуске с пустой таблицей пользователей. Для запуска с пустой базой задайте `APP_PROFILES=dev` в Compose или `SPRING_PROFILES_ACTIVE=dev` при запуске Maven.

Платформа рассчитана на локальную проверку. Переключатель демо-пользователя передаёт идентификатор участника. Сервисы проверяют его роль и принадлежность к курсу. Аутентификация отсутствует, поэтому порт приложения привязан к loopback.

## Что проверить в интерфейсе

1. От имени Алины Соколовой откройте программу «ORM и Hibernate», раскройте урок и перейдите к расписанию.
2. Во вкладке «Задания» отправьте решение. Затем выберите преподавателя Антона Власова и поставьте оценку с комментарием.
3. Вернитесь к Алине и пройдите тест. Во вкладке «Результаты» появятся оценка за задание и результат теста. Максим Орлов уже имеет пример оценённой работы и пройденного теста.
4. На странице курса можно отписаться и снова записаться. Преподаватель может создать курс, добавить модули, уроки, материалы и занятия через интерфейс.

Интерфейс преподавателя позволяет быстро создать тест с одним вопросом. Несколько вопросов и множественный выбор доступны через REST API.

## REST API

Все пути ниже имеют префикс `/api`. У запросов с телом используйте `Content-Type: application/json`. Ошибки возвращаются в формате Problem Details. Типичные коды — `400` при некорректном вводе, `403` при нарушении правил роли или записи, `404` для отсутствующей записи и `409` при конфликте данных.

| Операция | Метод и путь | Поля запроса |
|---|---|---|
| Пользователи | `GET`, `POST /users`<br>`PUT`, `DELETE /users/{id}` | `name`, `email`, `role` при создании |
| Профиль | `GET`, `PUT /users/{id}/profile` | `bio`, `avatarUrl` |
| Категории | `GET`, `POST /categories`<br>`PUT`, `DELETE /categories/{id}` | `name`, `description` |
| Теги | `GET`, `POST /tags`<br>`PUT`, `DELETE /tags/{id}` | `name` |
| Курсы | `GET`, `POST /courses`<br>`GET`, `PUT`, `DELETE /courses/{id}` | `title`, `description`, `categoryId`, `teacherId`, `tagIds` |
| Модули | `POST /courses/{id}/modules`<br>`PUT`, `DELETE /modules/{id}` | `title`, `description`, `position` |
| Уроки | `POST /modules/{id}/lessons`<br>`PUT`, `DELETE /lessons/{id}` | `title`, `content`, `position` |
| Материалы | `POST /lessons/{id}/materials`<br>`PUT`, `DELETE /materials/{id}` | `title`, `url`, `materialType` |
| Расписание | `GET`, `POST /courses/{id}/schedule`<br>`PUT`, `DELETE /sessions/{id}` | `lessonId`, `startsAt`, `endsAt`, `location` |
| Запись и список студентов | `GET`, `POST /courses/{id}/enrollments`<br>`DELETE /courses/{id}/enrollments/{studentId}` | `studentId` при записи |
| Курсы студента | `GET /users/{studentId}/enrollments` | |
| Задания | `GET`, `POST /lessons/{id}/assignments`<br>`GET`, `PATCH`, `DELETE /assignments/{id}` | `teacherId`, `title`, `description`, `dueAt`, `maxScore` · при удалении `?teacherId=…` |
| Решения | `GET`, `POST /assignments/{id}/submissions`<br>`GET /users/{studentId}/assignments` | `studentId`, `content` при отправке |
| Оценка | `PATCH /submissions/{id}/grade` | `teacherId`, `score`, `feedback` |
| Тесты | `GET`, `PUT /modules/{id}/quiz`<br>`GET`, `DELETE /quizzes/{id}` | `teacherId`, `title`, `questions` · при удалении `?teacherId=…` |
| Попытки и результаты | `GET`, `POST /quizzes/{id}/submissions`<br>`GET /users/{studentId}/quiz-submissions` | `studentId`, `answers` при попытке |
| Отзывы | `GET`, `POST /courses/{id}/reviews`<br>`DELETE /reviews/{id}` | `studentId`, `rating`, `comment` · при удалении `?studentId=…` |

`GET /courses/{id}` возвращает дерево модулей, уроков и материалов. В расписании передавайте локальную дату и время по Москве, например `2026-12-10T18:30:00`. Для сроков сдачи `dueAt` используйте ISO 8601 со смещением или `Z`.

### Просмотр программы

```bash
curl -fsS http://localhost:8080/api/courses/1
```

### Создание теста

Отправьте структуру теста запросом `PUT /modules/{id}/quiz`.

```json
{
  "teacherId": 1,
  "title": "Аннотации JPA",
  "questions": [
    {
      "text": "Какая аннотация задаёт первичный ключ?",
      "type": "SINGLE_CHOICE",
      "options": [
        {"text": "@Id", "correct": true},
        {"text": "@Column", "correct": false}
      ]
    }
  ]
}
```

Отправьте ответы запросом `POST /quizzes/{id}/submissions`.

```json
{"studentId": 2, "answers": [{"questionId": 7, "optionIds": [14]}]}
```

Берите идентификаторы курсов, модулей, вопросов и вариантов из ответов API. При `MULTIPLE_CHOICE` балл за вопрос начисляется за точное совпадение множества выбранных вариантов с множеством правильных. Правильные варианты опущены в ответах API, процент округляется до целого.

## Модель и архитектура

| Пакет | Сущности и ответственность |
|---|---|
| `catalog` | `User`, `Profile`, `Category`, `Course`, `Tag`, `CourseModule`, `Lesson`, `LessonMaterial`, `LessonSession`. Каталог, иерархия контента и расписание. |
| `coursework` | `Enrollment`, `Assignment`, `Submission`, `CourseReview`. Запись, проверка права на сдачу, оценки и отзывы. |
| `quiz` | `Quiz`, `Question`, `AnswerOption`, `QuizSubmission`. Публикация теста, проверка ответа и хранение результата. |
| `demo`, `web` | Наполнение базы и общая обработка ошибок. |

Связь `User–Profile` реализована через уникальный внешний ключ. В иерархии `Course–CourseModule–Lesson` каскадные операции распространяются на принадлежащие ей записи. Курсы и теги связаны через `course_tags`, студенты и курсы — через `Enrollment` с датой записи и статусом. Для каждой сущности есть репозиторий `JpaRepository`.

Студент может отправить одно решение на задание и одну попытку на тест. Уникальность записей защищают ограничения PostgreSQL. Отписка сохраняет ранее сданные работы и результаты тестов. Удаление курса с зависимыми записями ограничено внешними ключами. Задание с решениями и тест с попытками защищены от удаления, а тест после первой попытки защищён и от изменения вопросов.

### Ленивая загрузка

Коллекции загружаются лениво, а `spring.jpa.open-in-view` выключен. Для списка курсов `@EntityGraph` подгружает только категорию и преподавателя, для карточки курса связанное дерево читается внутри транзакции. В HTTP-ответы попадают DTO, подготовленные до закрытия контекста персистентности.

Тест `detachedLazyCollectionRaisesException` сначала извлекает курс из репозитория и проверяет, что модули не загружены. После выхода из транзакции обращение к коллекции приводит к `LazyInitializationException`. Тест `courseDetailReadsLazyTreeBeforeReturningDto` проверяет, что обычный запрос API успешно возвращает уроки.

## Тесты

```bash
mvn verify
```

Интеграционные тесты поднимают PostgreSQL 16 через Testcontainers, а Spring Boot создаёт отдельную тестовую схему. Набор проверяет схему, CRUD и каскады, ленивую загрузку, обработку ошибок, регистрацию, сдачу и оценку работы, тесты и ограничения истории. Модульный тест проверяет округление результата теста. GitHub Actions запускает те же проверки на Java 17.

Если Docker недоступен, задайте `TEST_DB_URL`, `TEST_DB_USER` и `TEST_DB_PASSWORD` для выделенной тестовой базы. Из-за `ddl-auto=create-drop` тесты пересоздают её таблицы.
