package ru.ormcourse.platform.quiz;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
  Optional<Quiz> findByModuleId(Long moduleId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select q from Quiz q where q.id = :id")
  Optional<Quiz> lockById(long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select q from Quiz q where q.module.id = :moduleId")
  Optional<Quiz> lockByModuleId(long moduleId);
}
