package ru.ormcourse.platform.coursework.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.ormcourse.platform.coursework.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
  List<CourseReview> findByCourseId(Long courseId);

  boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);
}
