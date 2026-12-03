package ru.ormcourse.platform.quiz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
  boolean existsByQuizId(Long quizId);

  boolean existsByQuizIdAndStudentId(Long quizId, Long studentId);

  List<QuizSubmission> findByQuizIdOrderByTakenAtDesc(Long quizId);

  List<QuizSubmission> findByStudentIdOrderByTakenAtDesc(Long studentId);
}
