package ma.um6p.confsub.repository;

import ma.um6p.confsub.model.ConferenceRole;
import ma.um6p.confsub.model.RoleType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConferenceRoleRepository extends JpaRepository<ConferenceRole, Long>{

    
    boolean existsByConferenceIdAndUserIdAndRole(Long conferenceId, Long userId, RoleType role);

    long countByConferenceIdAndRole(Long conferenceId, RoleType role);

    @EntityGraph(attributePaths = "user")
    List<ConferenceRole> findByConferenceIdOrderByRoleAscGrantedAtAsc(Long conferenceId);

    @EntityGraph(attributePaths = "conference")
    List<ConferenceRole> findByUserIdOrderByGrantedAtDesc(Long userId);

}
