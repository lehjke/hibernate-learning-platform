package ru.ormcourse.platform.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {
  @EntityGraph(attributePaths = {"teacher", "category"})
  List<Course> findAllByOrderByIdAsc();
}
