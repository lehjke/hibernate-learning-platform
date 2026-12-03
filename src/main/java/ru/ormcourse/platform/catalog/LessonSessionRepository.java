package ru.ormcourse.platform.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonSessionRepository extends JpaRepository<LessonSession, Long> {
  @EntityGraph(attributePaths = "lesson")
  List<LessonSession> findByLessonModuleCourseIdOrderByStartsAtAscIdAsc(long courseId);
}
