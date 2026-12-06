package ma.um6p.confsub.service;

import ma.um6p.confsub.TestData;
import ma.um6p.confsub.dto.ConferenceForm;
import ma.um6p.confsub.model.*;
import ma.um6p.confsub.repository.ConferenceRepository;
import ma.um6p.confsub.repository.ConferenceRoleRepository;
import ma.um6p.confsub.repository.DecisionRepository;
import ma.um6p.confsub.repository.SubmissionRepository;
import ma.um6p.confsub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of ConferenceService (FR-CON-01 to FR-CON-06, FR-DEC-03).
 * Repositories are replaced by Mockito mocks: no database is needed.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConferenceServiceTest {

    @Mock ConferenceRepository conferenceRepository;
    @Mock ConferenceRoleRepository roleRepository;
    @Mock UserRepository userRepository;
    @Mock UserService userService;
    @Mock SubmissionRepository submissionRepository;
    @Mock DecisionRepository decisionRepository;

    ConferenceService service;
    User chair;

    @BeforeEach
    void setUp() {
        service = new ConferenceService(conferenceRepository, roleRepository, userRepository, userService,
                submissionRepository, decisionRepository);
        chair = TestData.user(1L, "chair@um6p.ma");
        when(userService.getByEmail("chair@um6p.ma")).thenReturn(chair);
    }

    private Conference existing(ConferencePhase phase, boolean callerIsChair) {
        Conference c = TestData.conference(7L, phase);
        when(conferenceRepository.findWithTopicsById(7L)).thenReturn(Optional.of(c));
        when(roleRepository.existsByConferenceIdAndUserIdAndRole(7L, 1L, RoleType.PC_CHAIR)).thenReturn(callerIsChair);
        return c;
    }

    private ConferenceForm validForm() {
        ConferenceForm f = new ConferenceForm();
        f.setName("Research Day");
        f.setAcronym("URD");
        f.setSubmissionDeadline(LocalDateTime.now().plusDays(5));
        f.setReviewDeadline(LocalDateTime.now().plusDays(10));
        f.setNotificationDate(LocalDate.now().plusDays(15));
        f.setTopicsText("Machine Learning\nSecurity");
        return f;
    }

    // ---------- create ----------

    @Test
    void createMakesTheCreatorPcChair() {
        Conference created = service.create(validForm(), "chair@um6p.ma");

        assertEquals(ConferencePhase.DRAFT, created.getPhase());
        assertEquals(2, created.getTopics().size());
        ArgumentCaptor<ConferenceRole> role = ArgumentCaptor.forClass(ConferenceRole.class);
        verify(roleRepository).save(role.capture());
        assertEquals(RoleType.PC_CHAIR, role.getValue().getRole());
        assertSame(chair, role.getValue().getUser());
    }

    @Test
    void createRefusesDatesInTheWrongOrder() {
        ConferenceForm f = validForm();
        f.setReviewDeadline(LocalDateTime.now().plusDays(1));   // before the submission deadline

        assertThrows(BusinessRuleException.class, () -> service.create(f, "chair@um6p.ma"));
        verify(conferenceRepository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void onlyAPcChairCanUpdate() {
        existing(ConferencePhase.DRAFT, false);
        assertThrows(AccessDeniedException.class, () -> service.update(7L, validForm(), "chair@um6p.ma"));
    }

    @Test
    void updateIsRefusedOnceTheReviewHasStarted() {
        existing(ConferencePhase.UNDER_REVIEW, true);
        assertThrows(BusinessRuleException.class, () -> service.update(7L, validForm(), "chair@um6p.ma"));
    }

    @Test
    void topicsAreReplacedOnlyInDraft() {
        Conference c = existing(ConferencePhase.OPEN, true);
        service.update(7L, validForm(), "chair@um6p.ma");
        assertEquals(1, c.getTopics().size(), "topics are locked after Draft");
    }

    // ---------- phases ----------

    @Test
    void draftMovesToOpen() {
        Conference c = existing(ConferencePhase.DRAFT, true);
        assertEquals(ConferencePhase.OPEN, service.advancePhase(7L, "chair@um6p.ma"));
        assertEquals(ConferencePhase.OPEN, c.getPhase());
    }

    @Test
    void cannotOpenWithoutTopics() {
        Conference c = existing(ConferencePhase.DRAFT, true);
        c.getTopics().clear();
        assertThrows(BusinessRuleException.class, () -> service.advancePhase(7L, "chair@um6p.ma"));
        assertEquals(ConferencePhase.DRAFT, c.getPhase());
    }

    @Test
    void closedConferenceCannotMove() {
        existing(ConferencePhase.CLOSED, true);
        assertThrows(BusinessRuleException.class, () -> service.advancePhase(7L, "chair@um6p.ma"));
    }

    // ---------- publication of decisions (FR-DEC-03) ----------

    @Test
    void decisionsCannotBePublishedWhileAPaperHasNoDecision() {
        Conference c = existing(ConferencePhase.UNDER_REVIEW, true);
        Submission s = TestData.submission(20L, c, TestData.user(2L, "author@um6p.ma"));
        when(submissionRepository.findByConferenceIdAndStatus(7L, SubmissionStatus.SUBMITTED)).thenReturn(List.of(s));
        when(decisionRepository.findBySubmissionId(20L)).thenReturn(Optional.empty());

        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service.advancePhase(7L, "chair@um6p.ma"));
        assertTrue(e.getMessage().startsWith("1 submission"));
        assertEquals(ConferencePhase.UNDER_REVIEW, c.getPhase());
    }

    @Test
    void publishingDecisionsUpdatesEverySubmission() {
        Conference c = existing(ConferencePhase.UNDER_REVIEW, true);
        Submission accepted = TestData.submission(20L, c, TestData.user(2L, "a@um6p.ma"));
        Submission rejected = TestData.submission(21L, c, TestData.user(3L, "b@um6p.ma"));
        when(submissionRepository.findByConferenceIdAndStatus(7L, SubmissionStatus.SUBMITTED))
                .thenReturn(List.of(accepted, rejected));
        when(decisionRepository.findBySubmissionId(20L)).thenReturn(Optional.of(decision(accepted, DecisionOutcome.ACCEPT)));
        when(decisionRepository.findBySubmissionId(21L)).thenReturn(Optional.of(decision(rejected, DecisionOutcome.REJECT)));

        assertEquals(ConferencePhase.DECISIONS_PUBLISHED, service.advancePhase(7L, "chair@um6p.ma"));
        assertEquals(SubmissionStatus.ACCEPTED, accepted.getStatus());
        assertEquals(SubmissionStatus.REJECTED, rejected.getStatus());
    }

    private Decision decision(Submission s, DecisionOutcome outcome) {
        Decision d = new Decision(s);
        d.setOutcome(outcome);
        return d;
    }

    // ---------- program committee ----------

    @Test
    void theLastPcChairCannotBeRemoved() {
        Conference c = existing(ConferencePhase.OPEN, true);
        ConferenceRole lastChair = TestData.withId(new ConferenceRole(chair, c, RoleType.PC_CHAIR), 30L);
        when(roleRepository.findById(30L)).thenReturn(Optional.of(lastChair));
        when(roleRepository.countByConferenceIdAndRole(7L, RoleType.PC_CHAIR)).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> service.removeMember(7L, 30L, "chair@um6p.ma"));
        verify(roleRepository, never()).delete(any());
    }

    @Test
    void addingAnUnknownEmailIsRefused() {
        existing(ConferencePhase.OPEN, true);
        when(userRepository.findByEmailIgnoreCase("nobody@um6p.ma")).thenReturn(Optional.empty());

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.addMember(7L, "nobody@um6p.ma", RoleType.REVIEWER, "chair@um6p.ma"));
        assertTrue(e.getMessage().contains("create an account"));
    }

    @Test
    void aReviewerCannotBeAddedTwice() {
        existing(ConferencePhase.OPEN, true);
        User reviewer = TestData.user(4L, "rev@um6p.ma");
        when(userRepository.findByEmailIgnoreCase("rev@um6p.ma")).thenReturn(Optional.of(reviewer));
        when(roleRepository.existsByConferenceIdAndUserIdAndRole(7L, 4L, RoleType.REVIEWER)).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.addMember(7L, "rev@um6p.ma", RoleType.REVIEWER, "chair@um6p.ma"));
        verify(roleRepository, never()).save(any());
    }

    @Test
    void addingAReviewerSavesTheRole() {
        existing(ConferencePhase.OPEN, true);
        User reviewer = TestData.user(4L, "rev@um6p.ma");
        when(userRepository.findByEmailIgnoreCase("rev@um6p.ma")).thenReturn(Optional.of(reviewer));
        when(roleRepository.existsByConferenceIdAndUserIdAndRole(eq(7L), eq(4L), any())).thenReturn(false);

        service.addMember(7L, " rev@um6p.ma ", RoleType.REVIEWER, "chair@um6p.ma");

        ArgumentCaptor<ConferenceRole> role = ArgumentCaptor.forClass(ConferenceRole.class);
        verify(roleRepository).save(role.capture());
        assertEquals(RoleType.REVIEWER, role.getValue().getRole());
        assertSame(reviewer, role.getValue().getUser());
    }

    @Test
    void unknownConferenceGivesNotFound() {
        when(conferenceRepository.findWithTopicsById(anyLong())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.getForChair(99L, "chair@um6p.ma"));
    }
}
