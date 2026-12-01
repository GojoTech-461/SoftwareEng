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

    private void checkDates(ConferenceForm form){
        if(!form.datesInOrder()){
            throw new BusinessRuleException("Dates must be in this order: submission deadline, review deadline, notification date.");
        }
    }

    private void copyFields(ConferenceForm form, Conference conference){
        conference.setDescription(form.getDescription());
        conference.setSubmissionDeadline(form.getSubmissionDeadline());
        conference.setNotificationDate(form.getNotificationDate());
        conference.setReviewDeadline(form.getReviewDeadline());
    }

    @Transactional
    public Conference create(ConferenceForm form, String email){
        checkDates(form);
        User creator = userService.getByEmail(email);

        Conference conference = new Conference(form.getName().trim(), form.getAcronym().trim());
        copyFields(form, conference);
        form.topicNames().forEach(conference::addTopic);

        conferenceRepository.save(conference);

        roleRepository.save(new ConferenceRole(creator, conference, RoleType.PC_CHAIR));

        return conference;
    }


    @Transactional
    public void update(Long conferenceId, ConferenceForm form, String email) {
        Conference conf = findWithTopics(conferenceId);
        requireChair(conf, email);
        if(!conf.isEditable()){
            throw new BusinessRuleException("The conference can no longer be modified once the review has started.");
        }
        checkDates(form);

        conf.setName(form.getName().trim());
        conf.setAcronym(form.getAcronym().trim());
        copyFields(form, conf);

        if(conf.getPhase() == ConferencePhase.DRAFT){
            conf.getTopics().clear();
            form.topicNames().forEach(conf::addTopic);
        }
    }

    @Transactional 
    public ConferencePhase advancePhase(Long conferenceId, String email){
        Conference conf = findWithTopics(conferenceId);
        requireChair(conf, email);

        ConferencePhase next = conf.getPhase().next();

        if(next == null){
            throw new BusinessRuleException("The conference is already closed.");
        }
        if(next == ConferencePhase.OPEN && conf.getTopics().isEmpty()){
            throw new BusinessRuleException("Add at least one topic before opening the submissions.");

        }

        conf.setPhase(next);
        return next;
    }
}
