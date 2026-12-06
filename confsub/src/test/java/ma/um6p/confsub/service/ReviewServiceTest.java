package ma.um6p.confsub.service;

import ma.um6p.confsub.TestData;
import ma.um6p.confsub.dto.ReviewForm;
import ma.um6p.confsub.model.*;
import ma.um6p.confsub.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of ReviewService: assignment (FR-ASG), reviews (FR-REV) and decisions (FR-DEC).
 * A real SubmissionService is used for the "is this user an author?" rule.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock AssignmentRepository assignmentRepository;
    @Mock DecisionRepository decisionRepository;
    @Mock ConferenceRoleRepository roleRepository;
    @Mock UserRepository userRepository;
    @Mock UserService userService;
    @Mock ConferenceService conferenceService;
    @Mock ConferenceRepository conferenceRepository;
    @Mock FileStorageService storage;

    ReviewService service;
    User chair;
    User author;
    User reviewer;
    Conference conference;
    Submission submission;

    @BeforeEach
    void setUp() {
        SubmissionService submissionService = new SubmissionService(submissionRepository, conferenceRepository,
                roleRepository, userRepository, assignmentRepository, decisionRepository, userService,
                conferenceService, storage);
        service = new ReviewService(submissionRepository, assignmentRepository, decisionRepository, roleRepository,
                userRepository, userService, conferenceService, submissionService);

        chair = TestData.user(1L, "chair@um6p.ma");
        author = TestData.user(2L, "author@um6p.ma");
        reviewer = TestData.user(4L, "rev@um6p.ma");
        when(userService.getByEmail("chair@um6p.ma")).thenReturn(chair);
        when(userService.getByEmail("rev@um6p.ma")).thenReturn(reviewer);

        conference = TestData.conference(7L, ConferencePhase.UNDER_REVIEW);
        submission = TestData.submission(20L, conference, author);
        when(conferenceService.getForChair(7L, "chair@um6p.ma")).thenReturn(conference);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(submission));
    }

    private void inCommittee(User user) {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(roleRepository.existsByConferenceIdAndUserIdAndRole(7L, user.getId(), RoleType.REVIEWER)).thenReturn(true);
    }

    // ---------- assignment ----------

    @Test
    void aReviewerIsAssigned() {
        inCommittee(reviewer);

        service.assign(7L, 20L, 4L, "chair@um6p.ma");

        ArgumentCaptor<Assignment> saved = ArgumentCaptor.forClass(Assignment.class);
        verify(assignmentRepository).save(saved.capture());
        assertSame(reviewer, saved.getValue().getReviewer());
        assertSame(submission, saved.getValue().getSubmission());
    }

    @Test
    void anAuthorCannotReviewTheirOwnPaper() {   // FR-ASG-02
        inCommittee(author);

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.assign(7L, 20L, 2L, "chair@um6p.ma"));
        assertTrue(e.getMessage().contains("author"));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void aCoAuthorIdentifiedOnlyByEmailCannotReviewEither() {
        User coAuthor = TestData.user(5L, "co@example.org");
        submission.addAuthor("Co Author", "CO@example.org", null, false);   // no account link, other case
        inCommittee(coAuthor);

        assertThrows(BusinessRuleException.class, () -> service.assign(7L, 20L, 5L, "chair@um6p.ma"));
    }

    @Test
    void onlyCommitteeMembersCanBeAssigned() {
        when(userRepository.findById(4L)).thenReturn(Optional.of(reviewer));   // not REVIEWER nor PC_CHAIR

        assertThrows(BusinessRuleException.class, () -> service.assign(7L, 20L, 4L, "chair@um6p.ma"));
    }

    @Test
    void assignmentIsRefusedOutsideTheReviewPhase() {
        conference.setPhase(ConferencePhase.OPEN);
        inCommittee(reviewer);

        assertThrows(BusinessRuleException.class, () -> service.assign(7L, 20L, 4L, "chair@um6p.ma"));
    }

    @Test
    void aReviewerCannotBeAssignedTwice() {
        inCommittee(reviewer);
        when(assignmentRepository.existsBySubmissionIdAndReviewerId(20L, 4L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.assign(7L, 20L, 4L, "chair@um6p.ma"));
    }

    @Test
    void aCompletedAssignmentCannotBeRemoved() {   // FR-ASG-04
        Assignment a = TestData.withId(new Assignment(submission, reviewer), 40L);
        a.setReview(new Review(a));
        when(assignmentRepository.findById(40L)).thenReturn(Optional.of(a));

        assertThrows(BusinessRuleException.class, () -> service.unassign(7L, 20L, 40L, "chair@um6p.ma"));
        verify(assignmentRepository, never()).delete(any());
    }

    // ---------- reviews ----------

    private Assignment myAssignment() {
        Assignment a = TestData.withId(new Assignment(submission, reviewer), 40L);
        when(assignmentRepository.findWithSubmissionById(40L)).thenReturn(Optional.of(a));
        return a;
    }

    private ReviewForm reviewForm() {
        ReviewForm f = new ReviewForm();
        f.setScore(1);
        f.setConfidence(4);
        f.setCommentsToAuthors(" Clear paper. ");
        f.setConfidentialComments("   ");
        return f;
    }

    @Test
    void aReviewIsSavedForTheAssignment() {
        Assignment a = myAssignment();

        service.saveReview(40L, reviewForm(), "rev@um6p.ma");

        assertNotNull(a.getReview());
        assertEquals(1, a.getReview().getScore());
        assertEquals("Clear paper.", a.getReview().getCommentsToAuthors());
        assertNull(a.getReview().getConfidentialComments(), "blank confidential comments are not stored");
    }

    @Test
    void reviewsAreRefusedAfterTheReviewDeadline() {   // FR-REV-04
        myAssignment();
        conference.setReviewDeadline(LocalDateTime.now().minusMinutes(1));

        assertThrows(BusinessRuleException.class, () -> service.saveReview(40L, reviewForm(), "rev@um6p.ma"));
    }

    @Test
    void aReviewerCannotOpenSomeoneElsesAssignment() {
        myAssignment();
        assertThrows(AccessDeniedException.class, () -> service.getMyAssignment(40L, "chair@um6p.ma"));
    }

    // ---------- decisions ----------

    @Test
    void aDecisionIsRecordedByThePcChair() {   // FR-DEC-02
        when(decisionRepository.findBySubmissionId(20L)).thenReturn(Optional.empty());

        service.decide(7L, 20L, DecisionOutcome.ACCEPT, "  Well done ", "chair@um6p.ma");

        ArgumentCaptor<Decision> saved = ArgumentCaptor.forClass(Decision.class);
        verify(decisionRepository).save(saved.capture());
        assertEquals(DecisionOutcome.ACCEPT, saved.getValue().getOutcome());
        assertEquals("Well done", saved.getValue().getComment());
        assertSame(chair, saved.getValue().getDecidedBy());
    }

    @Test
    void aDecisionNeedsAnOutcome() {
        assertThrows(BusinessRuleException.class, () -> service.decide(7L, 20L, null, null, "chair@um6p.ma"));
    }

    @Test
    void noDecisionOnAWithdrawnPaper() {
        submission.setStatus(SubmissionStatus.WITHDRAWN);
        assertThrows(BusinessRuleException.class,
                () -> service.decide(7L, 20L, DecisionOutcome.REJECT, null, "chair@um6p.ma"));
    }
}
