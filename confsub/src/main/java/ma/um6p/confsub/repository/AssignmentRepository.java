package ma.um6p.confsub.repository;

import ma.um6p.confsub.model.Assignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    boolean existsBySubmissionIdAndReviewerId(Long submissionId, Long reviewerId);

    // Reviewers of one submission (PC chair page)
    @EntityGraph(attributePaths = "reviewer")
    List<Assignment> findBySubmissionIdOrderByAssignedAtAsc(Long submissionId);

    // "My reviews" page
    @EntityGraph(attributePaths = {"submission", "submission.conference"})
    List<Assignment> findByReviewerIdOrderByAssignedAtDesc(Long reviewerId);

    // Review page of one assignment
    @EntityGraph(attributePaths = {"reviewer", "submission", "submission.conference", "submission.topics"})
    Optional<Assignment> findWithSubmissionById(Long id);
}
