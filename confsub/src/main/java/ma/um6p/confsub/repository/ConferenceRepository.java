package ma.um6p.confsub.repository;

import ma.um6p.confsub.model.ConferencePhase;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;

import ma.um6p.confsub.model.Conference;
import java.util.List;

public interface ConferenceRepository extends JpaRepository<Conference, Long>{

    @EntityGraph(attributePaths = "topics")
    List<Conference> findByPhaseOrderBySubmissionDeadlineAsc(ConferencePhase phase);

    @EntityGraph(attributePaths = "topics")
    Optional<Conference> findWithTopicsById(Long id);
}
