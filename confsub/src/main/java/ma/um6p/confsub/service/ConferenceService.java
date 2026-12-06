package ma.um6p.confsub.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ma.um6p.confsub.dto.ConferenceForm;
import ma.um6p.confsub.model.Conference;
import ma.um6p.confsub.model.ConferencePhase;
import ma.um6p.confsub.model.ConferenceRole;
import ma.um6p.confsub.model.Decision;
import ma.um6p.confsub.model.DecisionOutcome;
import ma.um6p.confsub.model.RoleType;
import ma.um6p.confsub.model.Submission;
import ma.um6p.confsub.model.SubmissionStatus;
import ma.um6p.confsub.model.User;
import ma.um6p.confsub.repository.ConferenceRepository;
import ma.um6p.confsub.repository.ConferenceRoleRepository;
import ma.um6p.confsub.repository.DecisionRepository;
import ma.um6p.confsub.repository.SubmissionRepository;
import ma.um6p.confsub.repository.UserRepository;

@Service
public class ConferenceService {
    private final ConferenceRepository conferenceRepository;
    private final ConferenceRoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final SubmissionRepository submissionRepository;
    private final DecisionRepository decisionRepository;

    public ConferenceService(ConferenceRepository conferenceRepository, ConferenceRoleRepository roleRepository, UserRepository userRepository, UserService userService,
                             SubmissionRepository submissionRepository, DecisionRepository decisionRepository){
        this.conferenceRepository = conferenceRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.submissionRepository = submissionRepository;
        this.decisionRepository = decisionRepository;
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
        if(next == ConferencePhase.DECISIONS_PUBLISHED){
            publishDecisions(conf);
        }

        conf.setPhase(next);
        return next;
    }

    /**
     * FR-DEC-03: publishing the decisions requires a decision for every submission
     * that was not withdrawn; each submission becomes ACCEPTED or REJECTED.
     */
    private void publishDecisions(Conference conf){
        List<Submission> pending = submissionRepository.findByConferenceIdAndStatus(conf.getId(), SubmissionStatus.SUBMITTED);
        int missing = 0;
        for(Submission submission : pending){
            if(decisionRepository.findBySubmissionId(submission.getId()).isEmpty()){
                missing++;
            }
        }
        if(missing > 0){
            throw new BusinessRuleException(missing + " submission(s) still have no decision. Decide on every paper before publishing.");
        }
        for(Submission submission : pending){
            Decision decision = decisionRepository.findBySubmissionId(submission.getId()).orElseThrow();
            submission.setStatus(decision.getOutcome() == DecisionOutcome.ACCEPT ? SubmissionStatus.ACCEPTED : SubmissionStatus.REJECTED);
        }
    }

    @Transactional
    public void removeMember(Long conferenceId, Long roleId, String chairEmail){
        Conference conf = findWithTopics(conferenceId);
        requireChair(conf, chairEmail);

        ConferenceRole role = roleRepository.findById(roleId).filter(r -> r.getConference().getId().equals(conferenceId)).orElseThrow(()-> new NotFoundException("Member not found"));

        if(role.getRole() == RoleType.AUTHOR){
            throw new BusinessRuleException("Authors cannot be removed from this page.");
        }

        if(role.getRole() == RoleType.PC_CHAIR && roleRepository.countByConferenceIdAndRole(conferenceId, RoleType.PC_CHAIR) <= 1){
            throw new BusinessRuleException("A conference must keep at least one PC chair.");
        }

        roleRepository.delete(role);
    }

    @Transactional
    public void addMember(Long conferenceId, String memberEmail, RoleType role, String chairEmail){
        Conference conf = findWithTopics(conferenceId);
        requireChair(conf, chairEmail);

        if(role != RoleType.REVIEWER && role != RoleType.PC_CHAIR){
            throw new BusinessRuleException("The new member must be an reviewer or an PC chair");
        }
        if(memberEmail == null || memberEmail.isBlank()){
            throw new BusinessRuleException("The member email must be given.");
        }
        User user = userRepository.findByEmailIgnoreCase(memberEmail.trim()).orElseThrow(() -> new BusinessRuleException("No registered user with email " + memberEmail.trim() + ". Ask this person to create an account first."));
        if(roleRepository.existsByConferenceIdAndUserIdAndRole(conferenceId, user.getId(), role)){
            throw new BusinessRuleException(user.getFullName() + " is already " + role.getLabel() + " of this conference.");
        }
        roleRepository.save(new ConferenceRole(user, conf, role));
    }
}
