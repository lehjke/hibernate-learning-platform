package ru.ormcourse.platform.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
@RequestMapping("/api")
public class CatalogController {
  private final CatalogService service;
  private final CategoryRepository categories;
  private final TagRepository tags;

  public CatalogController(
      CatalogService service, CategoryRepository categories, TagRepository tags) {
    this.service = service;
    this.categories = categories;
    this.tags = tags;
  }

  public record UserRequest(
      @NotBlank @Size(max = 120) String name,
      @Email @NotBlank @Size(max = 254) String email,
      @NotNull User.Role role) {}

  public record UserUpdateRequest(
      @NotBlank @Size(max = 120) String name, @Email @NotBlank @Size(max = 254) String email) {}

  public record UserView(Long id, String name, String email, User.Role role) {}

  public record ProfileRequest(
      @Size(max = 255) String bio,
      @Size(max = 255) @Pattern(regexp = "https?://.+") String avatarUrl) {}

  public record ProfileView(Long id, String bio, String avatarUrl) {}

  public record CategoryRequest(
      @NotBlank @Size(max = 100) String name, @Size(max = 500) String description) {}

  public record CategoryView(Long id, String name, String description) {}

  public record TagRequest(@NotBlank @Size(max = 60) String name) {}

  public record TagView(Long id, String name) {}

  public record CourseRequest(
      @NotBlank @Size(max = 180) String title,
      @Size(max = 5000) String description,
      @NotNull @Positive Long categoryId,
      @NotNull @Positive Long teacherId,
      Set<@NotNull @Positive Long> tagIds) {}

  public record CourseSummary(
      Long id,
      String title,
      String description,
      Long teacherId,
      String teacherName,
      Long categoryId,
      String categoryName) {}

  public record CourseView(
      Long id,
      String title,
      String description,
      Long teacherId,
      String teacherName,
      Long categoryId,
      String categoryName,
      List<TagView> tags,
      List<ModuleView> modules) {}

  public record ModuleRequest(
      @NotBlank @Size(max = 180) String title,
      @Size(max = 2000) String description,
      @Min(0) int position) {}

  public record ModuleView(
      Long id, String title, String description, int position, List<LessonView> lessons) {}

  public record LessonRequest(
      @NotBlank @Size(max = 180) String title,
      @Size(max = 10000) String content,
      @Min(0) int position) {}

  public record LessonView(
      Long id, String title, String content, int position, List<MaterialView> materials) {}

  public record MaterialRequest(
      @NotBlank @Size(max = 180) String title,
      @NotBlank @Size(max = 2048) @Pattern(regexp = "https?://.+") String url,
      @NotBlank @Size(max = 60) String materialType) {}

  public record MaterialView(Long id, String title, String url, String materialType) {}

  public record ScheduleRequest(
      @NotNull @Positive Long lessonId,
      @NotNull LocalDateTime startsAt,
      @NotNull LocalDateTime endsAt,
      @Size(max = 255) String location) {
    @AssertTrue(message = "Окончание занятия должно быть позже начала.")
    public boolean isTimeRangeValid() {
      return startsAt == null || endsAt == null || endsAt.isAfter(startsAt);
    }
  }

  public record SessionView(
      Long id,
      Long lessonId,
      String lessonTitle,
      LocalDateTime startsAt,
      LocalDateTime endsAt,
      String location) {}

  private UserView user(User x) {
    return new UserView(x.getId(), x.getName(), x.getEmail(), x.getRole());
  }

  private CategoryView category(Category x) {
    return new CategoryView(x.getId(), x.getName(), x.getDescription());
  }

  private TagView tag(Tag x) {
    return new TagView(x.getId(), x.getName());
  }

  private MaterialView material(LessonMaterial x) {
    return new MaterialView(x.getId(), x.getTitle(), x.getUrl(), x.getMaterialType());
  }

  private LessonView lesson(Lesson x) {
    return new LessonView(
        x.getId(),
        x.getTitle(),
        x.getContent(),
        x.getPosition(),
        x.getMaterials().stream().map(this::material).toList());
  }

  private ModuleView module(CourseModule x) {
    return new ModuleView(
        x.getId(),
        x.getTitle(),
        x.getDescription(),
        x.getPosition(),
        x.getLessons().stream().map(this::lesson).toList());
  }

  private CourseView course(Course x) {
    return new CourseView(
        x.getId(),
        x.getTitle(),
        x.getDescription(),
        x.getTeacher().getId(),
        x.getTeacher().getName(),
        x.getCategory().getId(),
        x.getCategory().getName(),
        x.getTags().stream().map(this::tag).sorted(Comparator.comparing(TagView::name)).toList(),
        x.getModules().stream().map(this::module).toList());
  }

  private SessionView session(LessonSession x) {
    return new SessionView(
        x.getId(),
        x.getLesson().getId(),
        x.getLesson().getTitle(),
        x.getStartsAt(),
        x.getEndsAt(),
        x.getLocation());
  }

  @GetMapping("/users")
  public List<UserView> users() {
    return service.users().stream().map(this::user).toList();
  }

  @PostMapping("/users")
  @ResponseStatus(HttpStatus.CREATED)
  public UserView createUser(@Valid @RequestBody UserRequest r) {
    return user(service.saveUser(new User(r.name(), r.email(), r.role())));
  }

  @PutMapping("/users/{id}")
  public UserView updateUser(@PathVariable long id, @Valid @RequestBody UserUpdateRequest r) {
    User u = service.requireUser(id);
    u.update(r.name(), r.email());
    return user(service.saveUser(u));
  }

  @DeleteMapping("/users/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteUser(@PathVariable long id) {
    service.deleteUser(id);
  }

  @GetMapping("/users/{id}/profile")
  public ProfileView profile(@PathVariable long id) {
    Profile p = service.profile(id);
    return p == null ? null : new ProfileView(p.getId(), p.getBio(), p.getAvatarUrl());
  }

  @PutMapping("/users/{id}/profile")
  public ProfileView profile(@PathVariable long id, @Valid @RequestBody ProfileRequest r) {
    Profile p = service.profile(id);
    if (p == null) p = new Profile(r.bio(), r.avatarUrl());
    else p.update(r.bio(), r.avatarUrl());
    p = service.saveProfile(id, p);
    return new ProfileView(p.getId(), p.getBio(), p.getAvatarUrl());
  }

  @GetMapping("/categories")
  public List<CategoryView> categories() {
    return service.categories().stream().map(this::category).toList();
  }

  @PostMapping("/categories")
  @ResponseStatus(HttpStatus.CREATED)
  public CategoryView createCategory(@Valid @RequestBody CategoryRequest r) {
    return category(service.saveCategory(new Category(r.name(), r.description())));
  }

  @PutMapping("/categories/{id}")
  public CategoryView updateCategory(@PathVariable long id, @Valid @RequestBody CategoryRequest r) {
    Category c = service.requireCategory(id);
    c.update(r.name(), r.description());
    return category(c);
  }

  @DeleteMapping("/categories/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteCategory(@PathVariable long id) {
    service.deleteCategory(id);
  }

  @GetMapping("/tags")
  public List<TagView> tags() {
    return service.tags().stream().map(this::tag).toList();
  }

  @PostMapping("/tags")
  @ResponseStatus(HttpStatus.CREATED)
  public TagView createTag(@Valid @RequestBody TagRequest r) {
    return tag(service.saveTag(new Tag(r.name())));
  }

  @PutMapping("/tags/{id}")
  public TagView updateTag(@PathVariable long id, @Valid @RequestBody TagRequest r) {
    Tag t = service.requireTag(id);
    t.update(r.name());
    return tag(t);
  }

  @DeleteMapping("/tags/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteTag(@PathVariable long id) {
    service.deleteTag(id);
  }

  private Course make(CourseRequest r) {
    User teacher = service.requireTeacher(r.teacherId());
    Category cat = service.requireCategory(r.categoryId());
    Set<Tag> selected = r.tagIds() == null ? Set.of() : new HashSet<>(tags.findAllById(r.tagIds()));
    if (r.tagIds() != null && selected.size() != r.tagIds().size())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown tag id");
    return new Course(r.title(), r.description(), cat, teacher, selected);
  }

  @GetMapping("/courses")
  public List<CourseSummary> courses() {
    return service.courses().stream()
        .map(
            c ->
                new CourseSummary(
                    c.getId(),
                    c.getTitle(),
                    c.getDescription(),
                    c.getTeacher().getId(),
                    c.getTeacher().getName(),
                    c.getCategory().getId(),
                    c.getCategory().getName()))
        .toList();
  }

  @PostMapping("/courses")
  @ResponseStatus(HttpStatus.CREATED)
  public CourseView createCourse(@Valid @RequestBody CourseRequest r) {
    return course(service.saveCourse(make(r)));
  }

  @GetMapping("/courses/{id}")
  public CourseView course(@PathVariable long id) {
    return course(service.requireCourse(id));
  }

  @PutMapping("/courses/{id}")
  public CourseView updateCourse(@PathVariable long id, @Valid @RequestBody CourseRequest r) {
    Course c = service.requireCourse(id);
    Course v = make(r);
    c.update(r.title(), r.description(), v.getCategory(), v.getTeacher(), v.getTags());
    return course(service.saveCourse(c));
  }

  @DeleteMapping("/courses/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteCourse(@PathVariable long id) {
    service.deleteCourse(id);
  }

  @PostMapping("/courses/{id}/modules")
  @ResponseStatus(HttpStatus.CREATED)
  public ModuleView createModule(@PathVariable long id, @Valid @RequestBody ModuleRequest r) {
    return module(
        service.saveModule(id, new CourseModule(r.title(), r.description(), r.position())));
  }

  @PutMapping("/modules/{id}")
  public ModuleView updateModule(@PathVariable long id, @Valid @RequestBody ModuleRequest r) {
    CourseModule m = service.requireModule(id);
    m.update(r.title(), r.description(), r.position());
    return module(service.saveModule(m));
  }

  @DeleteMapping("/modules/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteModule(@PathVariable long id) {
    service.deleteModule(id);
  }

  @PostMapping("/modules/{id}/lessons")
  @ResponseStatus(HttpStatus.CREATED)
  public LessonView createLesson(@PathVariable long id, @Valid @RequestBody LessonRequest r) {
    return lesson(service.saveLesson(id, new Lesson(r.title(), r.content(), r.position())));
  }

  @PutMapping("/lessons/{id}")
  public LessonView updateLesson(@PathVariable long id, @Valid @RequestBody LessonRequest r) {
    Lesson l = service.requireLesson(id);
    l.update(r.title(), r.content(), r.position());
    return lesson(service.saveLesson(l));
  }

  @DeleteMapping("/lessons/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteLesson(@PathVariable long id) {
    service.deleteLesson(id);
  }

  @PostMapping("/lessons/{id}/materials")
  @ResponseStatus(HttpStatus.CREATED)
  public MaterialView createMaterial(@PathVariable long id, @Valid @RequestBody MaterialRequest r) {
    return material(
        service.saveMaterial(id, new LessonMaterial(r.title(), r.url(), r.materialType())));
  }

  @PutMapping("/materials/{id}")
  public MaterialView updateMaterial(@PathVariable long id, @Valid @RequestBody MaterialRequest r) {
    LessonMaterial m = service.requireMaterial(id);
    m.update(r.title(), r.url(), r.materialType());
    return material(service.saveMaterial(m));
  }

  @DeleteMapping("/materials/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteMaterial(@PathVariable long id) {
    service.deleteMaterial(id);
  }

  @PostMapping("/courses/{id}/schedule")
  @ResponseStatus(HttpStatus.CREATED)
  public SessionView schedule(@PathVariable long id, @Valid @RequestBody ScheduleRequest r) {
    Lesson lesson = service.requireLesson(r.lessonId());
    if (!Objects.equals(lesson.getModule().getCourse().getId(), id))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lesson is outside course");
    return session(
        service.saveSession(
            r.lessonId(), new LessonSession(r.startsAt(), r.endsAt(), r.location())));
  }

  @GetMapping("/courses/{id}/schedule")
  public List<SessionView> schedule(@PathVariable long id) {
    return service.schedule(id).stream().map(this::session).toList();
  }

  @PutMapping("/sessions/{id}")
  public SessionView updateSession(@PathVariable long id, @Valid @RequestBody ScheduleRequest r) {
    LessonSession s = service.requireSession(id);
    if (!Objects.equals(s.getLesson().getId(), r.lessonId()))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Cannot move session to another lesson");
    s.update(r.startsAt(), r.endsAt(), r.location());
    return session(service.saveSession(s));
  }

  @DeleteMapping("/sessions/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteSession(@PathVariable long id) {
    service.deleteSession(id);
  }
}
