package ma.um6p.confsub.service;

import ma.um6p.confsub.dto.ReviewForm;
import ma.um6p.confsub.model.*;
import ma.um6p.confsub.repository.AssignmentRepository;
import ma.um6p.confsub.repository.ConferenceRoleRepository;
import ma.um6p.confsub.repository.DecisionRepository;
import ma.um6p.confsub.repository.SubmissionRepository;
import ma.um6p.confsub.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reviewer assignment (FR-ASG), double-blind reviews (FR-REV) and decisions (FR-DEC).
 */
@Service
public class ReviewService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final DecisionRepository decisionRepository;
    private final ConferenceRoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final ConferenceService conferenceService;
    private final SubmissionService submissionService;

    public ReviewService(SubmissionRepository submissionRepository,
                         AssignmentRepository assignmentRepository,
                         DecisionRepository decisionRepository,
                         ConferenceRoleRepository roleRepository,
                         UserRepository userRepository,
                         UserService userService,
                         ConferenceService conferenceService,
                         SubmissionService submissionService) {
        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.decisionRepository = decisionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.conferenceService = conferenceService;
        this.submissionService = submissionService;
    }

    // =========================================================
    // PC chair: submissions, assignments, decisions
    // =========================================================

    /** FR-DEC-01: all submissions of a conference, with review progress and average score. */
    @Transactional(readOnly = true)
    public List<SubmissionSummary> listSubmissionsForChair(Long conferenceId, String chairEmail) {
        conferenceService.getForChair(conferenceId, chairEmail);   // checks the PC chair (403 otherwise)

        List<SubmissionSummary> result = new ArrayList<>();
        for (Submission s : submissionRepository.findByConferenceIdOrderBySubmittedAtAsc(conferenceId)) {
            List<Assignment> assignments = assignmentRepository.findBySubmissionIdOrderByAssignedAtAsc(s.getId());
            List<Review> reviews = assignments.stream().map(Assignment::getReview).filter(r -> r != null).toList();
            Double average = reviews.isEmpty() ? null
                    : reviews.stream().mapToInt(Review::getScore).average().orElse(0);
            Decision decision = decisionRepository.findBySubmissionId(s.getId()).orElse(null);
            result.add(new SubmissionSummary(s, assignments.size(), reviews.size(), average, decision));
        }
        return result;
    }

    /** One submission seen by the PC chair (authors visible: the chair is not blind). */
    @Transactional(readOnly = true)
    public Submission getSubmissionForChair(Long conferenceId, Long submissionId, String chairEmail) {
        conferenceService.getForChair(conferenceId, chairEmail);
        Submission submission = submissionRepository.findWithDetailsById(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));
        if (!submission.getConference().getId().equals(conferenceId)) {
            throw new NotFoundException("Submission not found");
        }
        return submission;
    }

    @Transactional(readOnly = true)
    public List<Assignment> listAssignments(Long submissionId) {
        return assignmentRepository.findBySubmissionIdOrderByAssignedAtAsc(submissionId);
    }

    @Transactional(readOnly = true)
    public Optional<Decision> findDecision(Long submissionId) {
        return decisionRepository.findBySubmissionId(submissionId);
    }

    /**
     * Committee members who can still be assigned to this submission:
     * reviewers and PC chairs, minus the authors (FR-ASG-02) and those already assigned.
     */
    @Transactional(readOnly = true)
    public List<User> listPossibleReviewers(Submission submission) {
        Map<Long, User> candidates = new LinkedHashMap<>();
        for (ConferenceRole role : roleRepository.findByConferenceIdOrderByRoleAscGrantedAtAsc(submission.getConference().getId())) {
            if (role.getRole() != RoleType.AUTHOR) {
                candidates.putIfAbsent(role.getUser().getId(), role.getUser());
            }
        }
        candidates.values().removeIf(u -> submissionService.isAuthor(submission, u)
                || assignmentRepository.existsBySubmissionIdAndReviewerId(submission.getId(), u.getId()));
        return new ArrayList<>(candidates.values());
    }

    /** FR-ASG-01, FR-ASG-02: the PC chair assigns a committee member to a submission. */
    @Transactional
    public void assign(Long conferenceId, Long submissionId, Long reviewerId, String chairEmail) {
        Submission submission = getSubmissionForChair(conferenceId, submissionId, chairEmail);
        requirePhase(submission.getConference(), ConferencePhase.UNDER_REVIEW,
                "Reviewers can be assigned only in the Under review phase.");
        if (submission.getStatus() != SubmissionStatus.SUBMITTED) {
            throw new BusinessRuleException("This submission was withdrawn.");
        }

        User reviewer = userRepository.findById(reviewerId)
                .orElseThrow(() -> new BusinessRuleException("Choose a reviewer."));
        boolean inCommittee =
                roleRepository.existsByConferenceIdAndUserIdAndRole(conferenceId, reviewerId, RoleType.REVIEWER)
                || roleRepository.existsByConferenceIdAndUserIdAndRole(conferenceId, reviewerId, RoleType.PC_CHAIR);
        if (!inCommittee) {
            throw new BusinessRuleException(reviewer.getFullName() + " is not a member of the program committee.");
        }
        if (submissionService.isAuthor(submission, reviewer)) {
            throw new BusinessRuleException(reviewer.getFullName() + " is an author of this paper and cannot review it.");
        }
        if (assignmentRepository.existsBySubmissionIdAndReviewerId(submissionId, reviewerId)) {
            throw new BusinessRuleException(reviewer.getFullName() + " is already assigned to this paper.");
        }
        assignmentRepository.save(new Assignment(submission, reviewer));
    }

    /** FR-ASG-04: an assignment can be removed while its review is not submitted. */
    @Transactional
    public void unassign(Long conferenceId, Long submissionId, Long assignmentId, String chairEmail) {
        getSubmissionForChair(conferenceId, submissionId, chairEmail);
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .filter(a -> a.getSubmission().getId().equals(submissionId))
                .orElseThrow(() -> new NotFoundException("Assignment not found"));
        if (assignment.isCompleted()) {
            throw new BusinessRuleException("This reviewer has already submitted a review.");
        }
        assignmentRepository.delete(assignment);
    }

    /** FR-DEC-02: the PC chair records (or changes) a decision before publication. */
    @Transactional
    public void decide(Long conferenceId, Long submissionId, DecisionOutcome outcome, String comment, String chairEmail) {
        Submission submission = getSubmissionForChair(conferenceId, submissionId, chairEmail);
        requirePhase(submission.getConference(), ConferencePhase.UNDER_REVIEW,
                "Decisions can be recorded only in the Under review phase.");
        if (submission.getStatus() != SubmissionStatus.SUBMITTED) {
            throw new BusinessRuleException("This submission was withdrawn.");
        }
        if (outcome == null) {
            throw new BusinessRuleException("Choose Accept or Reject.");
        }

        Decision decision = decisionRepository.findBySubmissionId(submissionId)
                .orElseGet(() -> new Decision(submission));
        decision.setOutcome(outcome);
        decision.setComment(comment == null || comment.isBlank() ? null : comment.trim());
        decision.setDecidedBy(userService.getByEmail(chairEmail));
        decisionRepository.save(decision);
    }

    // =========================================================
    // Reviewer
    // =========================================================

    /** FR-REV-01: the papers assigned to me. */
    @Transactional(readOnly = true)
    public List<Assignment> listMyAssignments(String email) {
        User me = userService.getByEmail(email);
        return assignmentRepository.findByReviewerIdOrderByAssignedAtDesc(me.getId());
    }

    /** One of my assignments (403 if it belongs to another reviewer). */
    @Transactional(readOnly = true)
    public Assignment getMyAssignment(Long assignmentId, String email) {
        Assignment assignment = assignmentRepository.findWithSubmissionById(assignmentId)
                .orElseThrow(() -> new NotFoundException("Assignment not found"));
        if (!assignment.getReviewer().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("This paper is not assigned to you.");
        }
        return assignment;
    }

    /** True while the reviewer can still write or edit the review (FR-REV-04). */
    public boolean canReview(Assignment assignment) {
        Conference conference = assignment.getSubmission().getConference();
        return conference.getPhase() == ConferencePhase.UNDER_REVIEW
                && LocalDateTime.now().isBefore(conference.getReviewDeadline())
                && assignment.getSubmission().getStatus() == SubmissionStatus.SUBMITTED;
    }

    /** FR-REV-03, FR-REV-04: creates or updates my review until the review deadline. */
    @Transactional
    public void saveReview(Long assignmentId, ReviewForm form, String email) {
        Assignment assignment = getMyAssignment(assignmentId, email);
        if (!canReview(assignment)) {
            throw new BusinessRuleException("Reviews can no longer be submitted for this paper.");
        }

        Review review = assignment.getReview();
        if (review == null) {
            review = new Review(assignment);
            assignment.setReview(review);   // saved by cascade
        }
        review.setScore(form.getScore());
        review.setConfidence(form.getConfidence());
        review.setCommentsToAuthors(form.getCommentsToAuthors().trim());
        review.setConfidentialComments(form.getConfidentialComments() == null || form.getConfidentialComments().isBlank()
                ? null : form.getConfidentialComments().trim());
        assignmentRepository.save(assignment);
    }

    // =========================================================

    private void requirePhase(Conference conference, ConferencePhase phase, String message) {
        if (conference.getPhase() != phase) {
            throw new BusinessRuleException(message);
        }
    }
}
