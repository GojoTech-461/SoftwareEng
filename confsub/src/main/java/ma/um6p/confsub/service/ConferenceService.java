package ma.um6p.confsub.service;

import ma.um6p.confsub.dto.ConferenceForm;
import ma.um6p.confsub.model.*;
import ma.um6p.confsub.repository.ConferenceRepository;
import ma.um6p.confsub.repository.ConferenceRoleRepository;
import ma.um6p.confsub.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ConferenceService {
    private final ConferenceRepository conferenceRepository;
    private final ConferenceRoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public ConferenceService(ConferenceRepository conferenceRepository, ConferenceRoleRepository roleRepository, UserRepository userRepository, UserService userService){
        this.conferenceRepository = conferenceRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    private Conference findWithTopics(Long conferenceId){
        return conferenceRepository.findWithTopicsById(conferenceId).orElseThrow(() -> new NotFoundException("Conference not found"));
    }

    public boolean isChair(Long conferenceId, String email){
        User user = userService.getByEmail(email);
        return roleRepository.existsByConferenceIdAndUserIdAndRole(conferenceId, user.getId(), RoleType.PC_CHAIR);
    }

    private void requireChair(Conference conference, String email) {
        if(!isChair(conference.getId(), email)){
            throw new AccessDeniedException("Only the PC chairs of this conference can do this.");
        }
    }

    @Transactional(readOnly = true)
    public List<Conference> listOpenConferences(){
        return conferenceRepository.findByPhaseOrderBySubmissionDeadlineAsc(ConferencePhase.OPEN);
    }

    @Transactional(readOnly = true)
    public List<ConferenceRole> listMyRoles(String email){
        User me = userService.getByEmail(email);
        return roleRepository.findByUserIdOrderByGrantedAtDesc(me.getId());
    } 

    @Transactional(readOnly = true)
    public List<ConferenceRole> listCommittee(Long conferenceId) {
        return roleRepository.findByConferenceIdOrderByRoleAscGrantedAtAsc(conferenceId).stream().filter(r -> r.getRole() != RoleType.AUTHOR).toList();
    }

    @Transactional(readOnly = true)
    public Conference getForChair(Long conferenceId, String email){
        Conference conf = findWithTopics(conferenceId);
        requireChair(conf, email);
        return conf;
    }
}
