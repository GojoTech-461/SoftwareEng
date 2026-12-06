package ma.um6p.confsub.repository;

import ma.um6p.confsub.model.Decision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DecisionRepository extends JpaRepository<Decision, Long> {

    Optional<Decision> findBySubmissionId(Long submissionId);
}
