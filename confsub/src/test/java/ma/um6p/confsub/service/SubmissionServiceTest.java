package ma.um6p.confsub.service;

import ma.um6p.confsub.TestData;
import ma.um6p.confsub.dto.SubmissionForm;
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
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of SubmissionService (FR-SUB-01 to FR-SUB-06, FR-CON-08, FR-DEC-04, NFR-SEC-05).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubmissionServiceTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock ConferenceRepository conferenceRepository;
    @Mock ConferenceRoleRepository roleRepository;
    @Mock UserRepository userRepository;
    @Mock AssignmentRepository assignmentRepository;
    @Mock DecisionRepository decisionRepository;
    @Mock UserService userService;
    @Mock ConferenceService conferenceService;
    @Mock FileStorageService storage;

    SubmissionService service;
    User author;
    Conference conference;

    @BeforeEach
    void setUp() {
        service = new SubmissionService(submissionRepository, conferenceRepository, roleRepository, userRepository,
                assignmentRepository, decisionRepository, userService, conferenceService, storage);
        author = TestData.user(2L, "author@um6p.ma");
        when(userService.getByEmail("author@um6p.ma")).thenReturn(author);
        conference = TestData.conference(7L, ConferencePhase.OPEN);
        when(conferenceRepository.findWithTopicsById(7L)).thenReturn(Optional.of(conference));
    }

    private SubmissionForm form(Long topicId, String coAuthors) {
        SubmissionForm f = new SubmissionForm();
        f.setTitle(" A paper ");
        f.setAbstractText("An abstract");
        f.setTopicIds(new ArrayList<>(List.of(topicId)));
        f.setCoAuthorsText(coAuthors);
        f.setPdf(new MockMultipartFile("pdf", "paper.pdf", "application/pdf", "%PDF-1.7 test".getBytes()));
        return f;
    }

    // ---------- submit ----------

    @Test
    void submitCreatesTheSubmissionWithItsAuthors() {
        when(storage.storePdf(any())).thenReturn("stored-name.pdf");
        when(userRepository.findByEmailIgnoreCase("co@example.org")).thenReturn(Optional.empty());

        Submission s = service.submit(7L, form(10L, "Co Author, co@example.org"), "author@um6p.ma");

        assertEquals("A paper", s.getTitle());
        assertEquals("stored-name.pdf", s.getPdfPath());
        assertEquals("paper.pdf", s.getPdfOriginalName());
        assertEquals(1, s.getTopics().size());

        List<SubmissionAuthor> authors = new ArrayList<>(s.getAuthors());
        assertEquals(2, authors.size());
        assertTrue(authors.get(0).isCorresponding());
        assertSame(author, authors.get(0).getUser());
        assertNull(authors.get(1).getUser(), "a co-author without an account is kept by name and email");

        verify(submissionRepository).save(s);
        ArgumentCaptor<ConferenceRole> role = ArgumentCaptor.forClass(ConferenceRole.class);
        verify(roleRepository).save(role.capture());
        assertEquals(RoleType.AUTHOR, role.getValue().getRole());
    }

    @Test
    void submissionsAreRefusedAfterTheDeadline() {
        conference.setSubmissionDeadline(LocalDateTime.now().minusMinutes(1));

        assertThrows(BusinessRuleException.class, () -> service.submit(7L, form(10L, null), "author@um6p.ma"));
        verify(storage, never()).storePdf(any());
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void aTopicOfAnotherConferenceIsRefused() {
        assertThrows(BusinessRuleException.class, () -> service.submit(7L, form(99L, null), "author@um6p.ma"));
    }

    @Test
    void aMalformedCoAuthorLineIsRefusedWithAClearMessage() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.submit(7L, form(10L, "no comma here"), "author@um6p.ma"));
        assertTrue(e.getMessage().contains("Co-author line 1"));
    }

    // ---------- withdraw ----------

    @Test
    void aPaperCannotBeWithdrawnAfterPublication() {
        conference.setPhase(ConferencePhase.DECISIONS_PUBLISHED);
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));

        assertThrows(BusinessRuleException.class, () -> service.withdraw(20L, "author@um6p.ma"));
        assertEquals(SubmissionStatus.SUBMITTED, s.getStatus());
    }

    @Test
    void anAuthorCanWithdrawBeforePublication() {
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));

        service.withdraw(20L, "author@um6p.ma");
        assertEquals(SubmissionStatus.WITHDRAWN, s.getStatus());
    }

    @Test
    void onlyAnAuthorCanSeeTheSubmissionPage() {
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));
        when(userService.getByEmail("other@um6p.ma")).thenReturn(TestData.user(3L, "other@um6p.ma"));

        assertThrows(AccessDeniedException.class, () -> service.getForAuthor(20L, "other@um6p.ma"));
    }

    // ---------- PDF (NFR-SEC-05, NFR-PRI-01) ----------

    @Test
    void aStrangerCannotDownloadThePdf() {
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));
        when(userService.getByEmail("other@um6p.ma")).thenReturn(TestData.user(3L, "other@um6p.ma"));
        when(conferenceService.isChair(7L, "other@um6p.ma")).thenReturn(false);
        when(assignmentRepository.existsBySubmissionIdAndReviewerId(20L, 3L)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> service.getPdf(20L, "other@um6p.ma"));
    }

    @Test
    void anAssignedReviewerGetsAnAnonymousFileName() {
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));
        when(userService.getByEmail("rev@um6p.ma")).thenReturn(TestData.user(4L, "rev@um6p.ma"));
        when(conferenceService.isChair(7L, "rev@um6p.ma")).thenReturn(false);
        when(assignmentRepository.existsBySubmissionIdAndReviewerId(20L, 4L)).thenReturn(true);
        when(storage.load("stored.pdf")).thenReturn(mock(Resource.class));

        PdfDownload pdf = service.getPdf(20L, "rev@um6p.ma");
        assertEquals("submission-20.pdf", pdf.getFileName());
    }

    @Test
    void theAuthorGetsTheOriginalFileName() {
        Submission s = TestData.submission(20L, conference, author);
        when(submissionRepository.findWithDetailsById(20L)).thenReturn(Optional.of(s));
        when(storage.load("stored.pdf")).thenReturn(mock(Resource.class));

        assertEquals("my-paper.pdf", service.getPdf(20L, "author@um6p.ma").getFileName());
    }

    // ---------- results (FR-DEC-04) ----------

    @Test
    void theDecisionIsHiddenBeforePublication() {
        conference.setPhase(ConferencePhase.UNDER_REVIEW);
        Submission s = TestData.submission(20L, conference, author);

        assertTrue(service.publishedDecision(s).isEmpty());
        assertTrue(service.publishedReviews(s).isEmpty());
        verify(decisionRepository, never()).findBySubmissionId(anyLong());
    }
}
