package ma.um6p.confsub.repository;

import ma.um6p.confsub.model.Submission;
import ma.um6p.confsub.model.SubmissionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    // "My submissions": every submission where one of the authors is this user
    @EntityGraph(attributePaths = "conference")
    List<Submission> findDistinctByAuthorsUserIdOrderBySubmittedAtDesc(Long userId);

    // All submissions of a conference (PC chair page)
    @EntityGraph(attributePaths = {"authors", "topics"})
    List<Submission> findByConferenceIdOrderBySubmittedAtAsc(Long conferenceId);

    // Submissions that still need a decision when decisions are published
    List<Submission> findByConferenceIdAndStatus(Long conferenceId, SubmissionStatus status);

    // One submission with everything a page needs
    @EntityGraph(attributePaths = {"conference", "topics", "authors"})
    Optional<Submission> findWithDetailsById(Long id);
}
