package ru.ormcourse.platform.catalog;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CatalogService {
  private final UserRepository users;
  private final ProfileRepository profiles;
  private final CategoryRepository categories;
  private final TagRepository tags;
  private final CourseRepository courses;
  private final CourseModuleRepository modules;
  private final LessonRepository lessons;
  private final LessonMaterialRepository materials;
  private final LessonSessionRepository sessions;

  public CatalogService(
      UserRepository users,
      ProfileRepository profiles,
      CategoryRepository categories,
      TagRepository tags,
      CourseRepository courses,
      CourseModuleRepository modules,
      LessonRepository lessons,
      LessonMaterialRepository materials,
      LessonSessionRepository sessions) {
    this.users = users;
    this.profiles = profiles;
    this.categories = categories;
    this.tags = tags;
    this.courses = courses;
    this.modules = modules;
    this.lessons = lessons;
    this.materials = materials;
    this.sessions = sessions;
  }

  private <T> T required(Optional<T> found, String kind, long id) {
    return found.orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, kind + " " + id + " not found"));
  }

  public User requireUser(long id) {
    return required(users.findById(id), "User", id);
  }

  public User requireTeacher(long id) {
    User u = requireUser(id);
    if (u.getRole() != User.Role.TEACHER)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User must be a teacher");
    return u;
  }

  public User requireStudent(long id) {
    User u = requireUser(id);
    if (u.getRole() != User.Role.STUDENT)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User must be a student");
    return u;
  }

  public Course requireCourse(long id) {
    return required(courses.findById(id), "Course", id);
  }

  public CourseModule requireModule(long id) {
    return required(modules.findById(id), "Module", id);
  }

  public Lesson requireLesson(long id) {
    return required(lessons.findById(id), "Lesson", id);
  }

  public List<User> users() {
    return users.findAll();
  }

  public User saveUser(User u) {
    return users.save(u);
  }

  public void deleteUser(long id) {
    users.delete(requireUser(id));
  }

  public Profile profile(long id) {
    return requireUser(id).getProfile();
  }

  public Profile saveProfile(long id, Profile profile) {
    User u = requireUser(id);
    u.setProfile(profile);
    users.saveAndFlush(u);
    return profile;
  }

  public List<Category> categories() {
    return categories.findAll();
  }

  public Category saveCategory(Category c) {
    return categories.save(c);
  }

  public Category requireCategory(long id) {
    return required(categories.findById(id), "Category", id);
  }

  public void deleteCategory(long id) {
    categories.delete(requireCategory(id));
  }

  public List<Tag> tags() {
    return tags.findAll();
  }

  public Tag saveTag(Tag t) {
    return tags.save(t);
  }

  public Tag requireTag(long id) {
    return required(tags.findById(id), "Tag", id);
  }

  public void deleteTag(long id) {
    tags.delete(requireTag(id));
  }

  public List<Course> courses() {
    return courses.findAllByOrderByIdAsc();
  }

  public Course saveCourse(Course c) {
    return courses.save(c);
  }

  public void deleteCourse(long id) {
    courses.delete(requireCourse(id));
  }

  public CourseModule saveModule(CourseModule m) {
    return modules.save(m);
  }

  public CourseModule saveModule(long courseId, CourseModule m) {
    Course c = requireCourse(courseId);
    c.addModule(m);
    return modules.saveAndFlush(m);
  }

  public void deleteModule(long id) {
    modules.delete(requireModule(id));
  }

  public Lesson saveLesson(Lesson l) {
    return lessons.save(l);
  }

  public Lesson saveLesson(long moduleId, Lesson l) {
    CourseModule m = requireModule(moduleId);
    m.addLesson(l);
    return lessons.saveAndFlush(l);
  }

  public void deleteLesson(long id) {
    lessons.delete(requireLesson(id));
  }

  public LessonMaterial saveMaterial(long lessonId, LessonMaterial m) {
    Lesson l = requireLesson(lessonId);
    l.addMaterial(m);
    return materials.saveAndFlush(m);
  }

  public LessonMaterial requireMaterial(long id) {
    return required(materials.findById(id), "Material", id);
  }

  public LessonMaterial saveMaterial(LessonMaterial m) {
    return materials.save(m);
  }

  public void deleteMaterial(long id) {
    materials.delete(requireMaterial(id));
  }

  public LessonSession saveSession(long lessonId, LessonSession s) {
    Lesson l = requireLesson(lessonId);
    l.addSession(s);
    return sessions.saveAndFlush(s);
  }

  @Transactional(readOnly = true)
  public List<LessonSession> schedule(long courseId) {
    requireCourse(courseId);
    return sessions.findByLessonModuleCourseIdOrderByStartsAtAscIdAsc(courseId);
  }

  public LessonSession requireSession(long id) {
    return required(sessions.findById(id), "Session", id);
  }

  public LessonSession saveSession(LessonSession s) {
    return sessions.save(s);
  }

  public void deleteSession(long id) {
    sessions.delete(requireSession(id));
  }
}
