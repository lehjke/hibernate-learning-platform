package ru.ormcourse.platform.coursework.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.ormcourse.platform.coursework.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
  List<Assignment> findByLessonId(Long lessonId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Assignment a where a.id = :id")
  Optional<Assignment> lockById(long id);
}
