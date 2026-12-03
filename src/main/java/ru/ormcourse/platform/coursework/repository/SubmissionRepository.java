package ru.ormcourse.platform.coursework.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.ormcourse.platform.coursework.Submission;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
  List<Submission> findByAssignmentId(Long assignmentId);

  List<Submission> findByStudentId(Long studentId);

  boolean existsByAssignmentId(long assignmentId);

  boolean existsByAssignmentIdAndScoreGreaterThan(long assignmentId, int score);

  Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);
}
