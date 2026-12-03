const $ = selector => document.querySelector(selector);
const content = $('#content');
const dialog = $('#dialog');
const personPicker = $('#person');
const coursePicker = $('#course');
const views = new Set(['program', 'schedule', 'work', 'quiz', 'results']);
const roles = { STUDENT: 'студент', TEACHER: 'преподаватель', ADMIN: 'администратор' };
const timeFormat = new Intl.DateTimeFormat('ru-RU', { dateStyle: 'medium', timeStyle: 'short' });
const scheduleFormat = new Intl.DateTimeFormat('ru-RU', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Europe/Moscow' });
const state = { users: [], courses: [], person: null, courseId: null, actions: new Map() };
let renderVersion = 0;
let messageTimer;
let submitForm;

const escape = (value = '') => String(value ?? '').replace(/[&<>"']/g, char => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
})[char]);
const date = value => value ? timeFormat.format(new Date(value)) : 'Без срока';
const scheduleTime = value => new Date(value + '+03:00');
const courseDate = value => scheduleFormat.format(scheduleTime(value));
const empty = text => `<p class="empty">${escape(text)}</p>`;
const status = (text, pending = false) => `<span class="status${pending ? ' pending' : ''}">${escape(text)}</span>`;
const section = (title, action = '') => `<div class="section-head"><h2>${escape(title)}</h2>${action}</div>`;
const lessonList = course => course.modules.flatMap(module => module.lessons);
const currentView = () => views.has(location.hash.slice(1)) ? location.hash.slice(1) : 'program';
const selected = (list, value) => list.find(item => item.id === Number(value));

class ApiError extends Error {
  constructor(response, body) {
    super([body?.detail, ...(body?.errors ?? []).map(error => error.message)].filter(Boolean).join(' ')
      || `Ошибка запроса (${response.status})`);
    this.status = response.status;
  }
}

async function api(path, method = 'GET', body) {
  const response = await fetch('/api' + path, { method, ...(body === undefined ? {} : {
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }) });
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (!response.ok) throw new ApiError(response, data);
  return data;
}

function notify(message, error = false) {
  const notice = $('#notice');
  notice.classList.toggle('error', error);
  notice.hidden = false;
  notice.textContent = message;
  clearTimeout(messageTimer);
  messageTimer = setTimeout(() => { notice.hidden = true; }, 5000);
}

function button(label, action, primary = false) {
  const id = state.actions.size;
  state.actions.set(id, action);
  return `<button class="button ${primary ? 'primary' : 'secondary'}" type="button" data-action="${id}">${escape(label)}</button>`;
}

function optionList(items, label = item => item.title) {
  return items.map(item => `<option value="${item.id}">${escape(label(item))}</option>`).join('');
}

function externalLink(material) {
  try {
    const url = new URL(material.url);
    if (!['http:', 'https:'].includes(url.protocol)) return escape(material.title);
    return `<a href="${escape(url.href)}">${escape(material.title)}</a>`;
  } catch {
    return escape(material.title);
  }
}

async function refreshChoices() {
  [state.users, state.courses] = await Promise.all([api('/users'), api('/courses')]);
  state.person = selected(state.users, state.person?.id)
    ?? state.users.find(user => user.role === 'STUDENT') ?? state.users[0];
  state.courseId = selected(state.courses, state.courseId)?.id ?? state.courses[0]?.id;
  personPicker.innerHTML = optionList(state.users, user => `${user.name} · ${roles[user.role]}`);
  coursePicker.innerHTML = optionList(state.courses);
  personPicker.value = state.person?.id ?? '';
  coursePicker.value = state.courseId ?? '';
  personPicker.disabled = state.users.length === 0;
  coursePicker.disabled = state.courses.length === 0;
  $('#new-course').hidden = state.person?.role !== 'TEACHER';
}

async function render() {
  const version = ++renderVersion;
  const view = currentView();
  const person = state.person;
  const courseId = state.courseId;
  document.querySelectorAll('[data-view]').forEach(link => {
    if (link.dataset.view === view) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  content.setAttribute('aria-busy', 'true');
  content.innerHTML = empty('Загрузка…');
  try {
    if (!courseId) {
      content.innerHTML = '<h1>Курсы</h1>' + empty('В каталоге пока нет курсов.');
      return;
    }
    const [course, enrollments] = await Promise.all([
      api(`/courses/${courseId}`),
      person?.role === 'STUDENT' ? api(`/users/${person.id}/enrollments`) : []
    ]);
    if (version !== renderVersion) return;
    const context = {
      course, person, enrolled: enrollments.some(row => row.courseId === courseId),
      teacher: person?.role === 'TEACHER' && person.id === course.teacherId
    };
    const pages = { program: programPage, schedule: schedulePage, work: workPage, quiz: quizPage, results: resultsPage };
    const model = await pages[view](context);
    if (version !== renderVersion) return;
    state.actions.clear();
    content.innerHTML = courseHeader(context) + model();
  } catch (error) {
    if (version === renderVersion) content.innerHTML = `<h1>Не удалось открыть раздел</h1>${empty(error.message)}`;
  } finally {
    if (version === renderVersion) content.setAttribute('aria-busy', 'false');
  }
}

function courseHeader({ course, person, enrolled }) {
  const enrollment = `/courses/${course.id}/enrollments`;
  const enrollmentAction = person?.role !== 'STUDENT' ? '' : enrolled
    ? status('Вы записаны') + button('Отписаться', () => action(
      () => api(`${enrollment}/${person.id}`, 'DELETE'), 'Вы отписались от курса.'))
    : button('Записаться на курс', () => action(
      () => api(enrollment, 'POST', { studentId: person.id }), 'Вы записались на курс.'), true);
  return `<header class="course-header">
    <p class="category">${escape(course.categoryName)}</p>
    <h1>${escape(course.title)}</h1>
    <p class="description">${escape(course.description)}</p>
    <div class="meta"><span class="muted">Преподаватель · ${escape(course.teacherName)}</span>${enrollmentAction}</div>
  </header>`;
}

async function programPage(context) {
  const { course, teacher } = context;
  const sessions = await api(`/courses/${course.id}/schedule`);
  const upcoming = sessions.filter(session => scheduleTime(session.endsAt) >= new Date()).slice(0, 3);
  return () => `<div class="page-grid split">
    <section>${section('Программа курса', teacher ? button('Добавить модуль', () => editModule(course), true) : '')}
      <div class="section-grid">${course.modules.length ? course.modules.map((module, index) =>
        `<details class="surface" ${index === 0 ? 'open' : ''}>
          <summary>${escape(module.title)}</summary>
          <div class="module-body">
            ${module.description ? `<p class="muted module-intro">${escape(module.description)}</p>` : ''}
            ${module.lessons.map(lesson => `<details class="lesson">
              <summary>${escape(lesson.title)}</summary>
              <p>${escape(lesson.content)}</p>
              ${lesson.materials.length ? `<ul>${lesson.materials.map(material => `<li>${externalLink(material)}</li>`).join('')}</ul>` : ''}
              ${teacher ? button('Добавить материал', () => editMaterial(lesson)) : ''}
            </details>`).join('') || empty('Уроки ещё не добавлены.')}
            ${teacher ? button('Добавить урок', () => editLesson(module)) : ''}
          </div>
        </details>`).join('') : empty('Модули ещё не добавлены.')}</div>
    </section>
    <section>${section('Ближайшие занятия')}
      <div class="section-grid">${upcoming.map(sessionCard).join('') || empty('Предстоящих занятий пока нет.')}
        <a href="#schedule">Смотреть расписание</a>
      </div>
    </section>
  </div>`;
}

function sessionCard(session) {
  return `<article class="surface panel">
    <p class="session-time"><time datetime="${escape(session.startsAt)}">${courseDate(session.startsAt)} МСК</time></p>
    <h3>${escape(session.lessonTitle)}</h3>
    <p class="muted">До ${courseDate(session.endsAt)} МСК${session.location ? ' · ' + escape(session.location) : ''}</p>
  </article>`;
}

async function schedulePage({ course, teacher }) {
  const sessions = await api(`/courses/${course.id}/schedule`);
  return () => `<section>${section('Расписание', teacher && lessonList(course).length
    ? button('Запланировать занятие', () => editSession(course), true) : '')}
    <div class="section-grid">${sessions.map(sessionCard).join('') || empty('Занятия ещё не запланированы.')}</div>
  </section>`;
}

async function assignmentsFor(course) {
  const sections = await Promise.all(lessonList(course).map(async lesson =>
    (await api(`/lessons/${lesson.id}/assignments`)).map(item => ({ ...item, lessonTitle: lesson.title }))));
  return sections.flat();
}

async function workPage({ course, person, enrolled, teacher }) {
  const [assignments, own] = await Promise.all([
    assignmentsFor(course),
    person?.role === 'STUDENT' ? api(`/users/${person.id}/assignments`) : []
  ]);
  const submissions = teacher ? await Promise.all(assignments.map(item => api(`/assignments/${item.id}/submissions`))) : [];
  return () => `<section>${section('Домашние задания', teacher && lessonList(course).length
    ? button('Выдать задание', () => editAssignment(course, person.id), true) : '')}
    <div class="section-grid">${assignments.map((item, index) => {
      const submission = own.find(row => row.assignmentId === item.id);
      const closed = item.dueAt && new Date(item.dueAt) < new Date();
      return `<article class="surface panel">
        <p class="muted">${escape(item.lessonTitle)}</p><h3>${escape(item.title)}</h3>
        <p class="pre-line">${escape(item.description)}</p>
        <p class="muted">${date(item.dueAt)} · Максимум ${item.maxScore} баллов</p>
        <div class="action-row">${submission ? submissionStatus(submission, item) : enrolled
          ? closed ? status('Срок сдачи прошёл', true) : button('Отправить решение', () => submitAssignment(item, person.id), true)
          : ''}</div>
        ${submission?.feedback ? `<p class="pre-line">${escape(submission.feedback)}</p>` : ''}
        ${teacher ? submissions[index].map(row => `<div class="surface panel">
          <h3>${escape(row.studentName)}</h3><p class="pre-line">${escape(row.content)}</p>
          <div class="action-row">${submissionStatus(row, item)}${button('Оценить', () => grade(item, row, person.id))}</div>
        </div>`).join('') || '<p class="muted">Решений пока нет.</p>' : ''}
      </article>`;
    }).join('') || empty('Задания ещё не добавлены.')}</div>
  </section>`;
}

function submissionStatus(submission, assignment) {
  return submission.score == null ? status('На проверке', true) : status(`${submission.score} из ${assignment.maxScore}`);
}

async function quizzesFor(course) {
  const quizzes = await Promise.all(course.modules.map(async module => {
    try {
      return { ...(await api(`/modules/${module.id}/quiz`)), moduleTitle: module.title };
    } catch (error) {
      if (error.status !== 404) throw error;
      return null;
    }
  }));
  return quizzes.filter(Boolean);
}

async function quizPage({ course, person, enrolled, teacher }) {
  const [quizzes, own] = await Promise.all([
    quizzesFor(course), person?.role === 'STUDENT' ? api(`/users/${person.id}/quiz-submissions`) : []
  ]);
  const availableModules = course.modules.filter(module => !quizzes.some(quiz => quiz.moduleId === module.id));
  return () => `<section>${section('Тесты по модулям', teacher && availableModules.length
    ? button('Добавить тест', () => createQuiz(availableModules, person.id), true) : '')}
    <div class="section-grid">${quizzes.map(quiz => {
      const result = own.find(row => row.quizId === quiz.id);
      return `<article class="surface panel"><p class="muted">${escape(quiz.moduleTitle)}</p>
        <h3>${escape(quiz.title)}</h3><p class="muted">Вопросов: ${quiz.questions.length}</p>
        ${result ? status(`Результат: ${result.score}%`) : enrolled ? button('Пройти тест', () => takeQuiz(quiz, person.id), true) : ''}
      </article>`;
    }).join('') || empty('Тесты ещё не добавлены.')}</div>
  </section>`;
}

async function resultsPage({ course, person, teacher }) {
  const quizzes = await quizzesFor(course);
  if (!teacher && person?.role !== 'STUDENT') return () => empty('Выберите студента или преподавателя курса.');
  const assignments = await assignmentsFor(course);
  const [quizResults, solutions] = await Promise.all(teacher ? [
    Promise.all(quizzes.map(item => api(`/quizzes/${item.id}/submissions`))).then(rows => rows.flat()),
    Promise.all(assignments.map(item => api(`/assignments/${item.id}/submissions`))).then(rows => rows.flat())
  ] : [api(`/users/${person.id}/quiz-submissions`), api(`/users/${person.id}/assignments`)]);
  return () => `<div class="page-grid"><section>${section('Результаты тестов')}<div class="section-grid">
    ${quizResults.filter(row => selected(quizzes, row.quizId)).map(row => `<article class="surface panel">
      <h3>${escape(selected(quizzes, row.quizId).title)}</h3>
      <p class="muted">${teacher ? escape(selected(state.users, row.studentId)?.name) + ' · ' : ''}${date(row.takenAt)}</p>
      ${status(`${row.correctAnswers} из ${row.totalQuestions} · ${row.score}%`)}
    </article>`).join('') || empty('Сохранённых результатов нет.')}</div></section>
    <section>${section('Оценки за задания')}<div class="section-grid">
    ${solutions.filter(row => selected(assignments, row.assignmentId)).map(row => {
      const assignment = selected(assignments, row.assignmentId);
      return `<article class="surface panel"><h3>${escape(assignment.title)}</h3>
        ${teacher ? `<p class="muted">${escape(row.studentName)}</p>` : ''}${submissionStatus(row, assignment)}
        ${row.feedback ? `<p class="pre-line">${escape(row.feedback)}</p>` : ''}</article>`;
    }).join('') || empty('Отправленных работ нет.')}</div></section></div>`;
}

async function action(work, message) {
  try {
    await work();
    await render();
    notify(message);
  } catch (error) {
    notify(error.message, true);
  }
}

function form(title, fields, onSubmit, submitLabel = 'Сохранить') {
  $('#dialog-title').textContent = title;
  $('#dialog-fields').innerHTML = fields;
  $('#dialog-error').hidden = true;
  $('#dialog-submit').textContent = submitLabel;
  submitForm = onSubmit;
  dialog.showModal();
}

const input = (label, name, attributes = 'required', type = 'text') =>
  `<label>${label}<input type="${type}" name="${name}" ${attributes}></label>`;
const textarea = (label, name, attributes = 'required') => `<label>${label}<textarea name="${name}" ${attributes}></textarea></label>`;
const select = (label, name, options) => `<label>${label}<select name="${name}" required>${options}</select></label>`;
const value = (data, name) => data.get(name).trim();
const number = (data, name) => Number(data.get(name));
const json = (path, method, data) => api(path, method, data);

async function newCourse() {
  const categories = await api('/categories');
  if (!categories.length) throw new Error('Создайте категорию через API, затем добавьте курс.');
  form('Создать курс', input('Название', 'title', 'required maxlength="180"')
    + textarea('Описание', 'description', 'maxlength="5000"') + select('Категория', 'categoryId', optionList(categories, item => item.name)),
    async data => {
      const course = await json('/courses', 'POST', {
        title: value(data, 'title'), description: value(data, 'description'),
        categoryId: number(data, 'categoryId'), teacherId: state.person.id, tagIds: []
      });
      state.courseId = course.id;
      await refreshChoices();
      return 'Курс создан.';
    }, 'Создать');
}

function editModule(course) {
  form('Добавить модуль', input('Название', 'title') + textarea('Описание', 'description', ''), async data => {
    await json(`/courses/${course.id}/modules`, 'POST', { title: value(data, 'title'),
      description: value(data, 'description'), position: Math.max(0, ...course.modules.map(module => module.position)) + 1 });
    return 'Модуль добавлен.';
  });
}

function editLesson(module) {
  form('Добавить урок', input('Название', 'title') + textarea('Текст урока', 'content'), async data => {
    await json(`/modules/${module.id}/lessons`, 'POST', { title: value(data, 'title'),
      content: value(data, 'content'), position: Math.max(0, ...module.lessons.map(lesson => lesson.position)) + 1 });
    return 'Урок добавлен.';
  });
}

function editMaterial(lesson) {
  form('Добавить материал', input('Название', 'title') + input('Ссылка', 'url', 'required', 'url'), async data => {
    await json(`/lessons/${lesson.id}/materials`, 'POST', { title: value(data, 'title'),
      url: value(data, 'url'), materialType: 'LINK' });
    return 'Материал добавлен.';
  });
}

function editSession(course) {
  form('Запланировать занятие', select('Урок', 'lessonId', optionList(lessonList(course)))
    + input('Начало по Москве', 'startsAt', 'required', 'datetime-local') + input('Окончание по Москве', 'endsAt', 'required', 'datetime-local')
    + input('Место или формат', 'location', ''), async data => {
    await json(`/courses/${course.id}/schedule`, 'POST', { lessonId: number(data, 'lessonId'),
      startsAt: value(data, 'startsAt'), endsAt: value(data, 'endsAt'), location: value(data, 'location') });
    return 'Занятие запланировано.';
  });
}

function editAssignment(course, teacherId) {
  form('Выдать задание', select('Урок', 'lessonId', optionList(lessonList(course)))
    + input('Название', 'title') + textarea('Условие', 'description')
    + input('Срок сдачи', 'dueAt', '', 'datetime-local') + input('Максимальный балл', 'maxScore', 'required min="1" value="10"', 'number'),
  async data => {
    await json(`/lessons/${number(data, 'lessonId')}/assignments`, 'POST', { teacherId,
      title: value(data, 'title'), description: value(data, 'description'),
      dueAt: value(data, 'dueAt') ? new Date(value(data, 'dueAt')).toISOString() : null, maxScore: number(data, 'maxScore') });
    return 'Задание добавлено.';
  });
}

function submitAssignment(assignment, studentId) {
  form(assignment.title, textarea('Решение', 'content', 'required maxlength="20000"'), async data => {
    await json(`/assignments/${assignment.id}/submissions`, 'POST', { studentId, content: value(data, 'content') });
    return 'Решение отправлено.';
  }, 'Отправить');
}

function grade(assignment, submission, teacherId) {
  form('Оценить решение', input('Балл', 'score', `required min="0" max="${assignment.maxScore}" value="${submission.score ?? ''}"`, 'number')
    + textarea('Комментарий', 'feedback', ''), async data => {
    await json(`/submissions/${submission.id}/grade`, 'PATCH', { teacherId,
      score: number(data, 'score'), feedback: value(data, 'feedback') });
    return 'Оценка сохранена.';
  });
}

function createQuiz(modules, teacherId) {
  form('Добавить тест', select('Модуль', 'moduleId', optionList(modules)) + input('Название теста', 'title')
    + input('Вопрос', 'question') + input('Правильный вариант', 'correct') + input('Неправильный вариант', 'incorrect'),
  async data => {
    await json(`/modules/${number(data, 'moduleId')}/quiz`, 'PUT', {
      teacherId, title: value(data, 'title'), questions: [{
        text: value(data, 'question'), type: 'SINGLE_CHOICE', options: [
          { text: value(data, 'correct'), correct: true }, { text: value(data, 'incorrect'), correct: false }
        ]
      }]
    });
    return 'Тест добавлен.';
  });
}

function takeQuiz(quiz, studentId) {
  form(quiz.title, quiz.questions.map(question => `<fieldset>
    <legend>${escape(question.text)}</legend>
    ${question.options.map(option => `<label class="choice">
      <input type="${question.type === 'SINGLE_CHOICE' ? 'radio' : 'checkbox'}" name="q${question.id}" value="${option.id}"
        ${question.type === 'SINGLE_CHOICE' ? 'required' : ''}>${escape(option.text)}
    </label>`).join('')}
  </fieldset>`).join(''), async data => {
    const answers = quiz.questions.map(question => ({ questionId: question.id, optionIds: data.getAll(`q${question.id}`).map(Number) }));
    if (answers.some(answer => !answer.optionIds.length)) throw new Error('Ответьте на каждый вопрос.');
    const result = await json(`/quizzes/${quiz.id}/submissions`, 'POST', { studentId, answers });
    return `Тест завершён. Результат: ${result.score}%.`;
  }, 'Сдать тест');
}

personPicker.addEventListener('change', () => {
  state.person = selected(state.users, personPicker.value);
  $('#new-course').hidden = state.person.role !== 'TEACHER';
  render();
});
coursePicker.addEventListener('change', () => {
  state.courseId = Number(coursePicker.value);
  render();
});
window.addEventListener('hashchange', render);
$('.skip').addEventListener('click', event => {
  event.preventDefault();
  content.focus();
});
$('#new-course').addEventListener('click', () => newCourse().catch(error => notify(error.message, true)));
$('#close-dialog').addEventListener('click', () => dialog.close());
content.addEventListener('click', async event => {
  const target = event.target.closest('button[data-action]');
  if (!target) return;
  target.disabled = true;
  try {
    await state.actions.get(Number(target.dataset.action))?.();
  } catch (error) {
    notify(error.message, true);
  } finally {
    target.disabled = false;
  }
});
$('#dialog-form').addEventListener('submit', async event => {
  event.preventDefault();
  const save = $('#dialog-submit');
  const errorNode = $('#dialog-error');
  save.disabled = true;
  $('#close-dialog').disabled = true;
  errorNode.hidden = true;
  try {
    const message = await submitForm(new FormData(event.currentTarget));
    dialog.close();
    await render();
    notify(message);
  } catch (error) {
    errorNode.textContent = error.message;
    errorNode.hidden = false;
  } finally {
    save.disabled = false;
    $('#close-dialog').disabled = false;
  }
});
dialog.addEventListener('cancel', event => {
  if ($('#dialog-submit').disabled) event.preventDefault();
});

try {
  await refreshChoices();
  await render();
} catch (error) {
  content.setAttribute('aria-busy', 'false');
  content.innerHTML = `<h1>Платформа недоступна</h1>${empty(error.message)}`;
}
