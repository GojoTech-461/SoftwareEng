package ma.um6p.confsub.service;

import ma.um6p.confsub.dto.SubmissionForm;
import ma.um6p.confsub.model.*;
import ma.um6p.confsub.repository.AssignmentRepository;
import ma.um6p.confsub.repository.ConferenceRepository;
import ma.um6p.confsub.repository.ConferenceRoleRepository;
import ma.um6p.confsub.repository.DecisionRepository;
import ma.um6p.confsub.repository.SubmissionRepository;
import ma.um6p.confsub.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Business rules about submissions (FR-SUB-01 to FR-SUB-07, FR-CON-08).
 */
@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ConferenceRepository conferenceRepository;
    private final ConferenceRoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AssignmentRepository assignmentRepository;
    private final DecisionRepository decisionRepository;
    private final UserService userService;
    private final ConferenceService conferenceService;
    private final FileStorageService storage;

    public SubmissionService(SubmissionRepository submissionRepository,
                             ConferenceRepository conferenceRepository,
                             ConferenceRoleRepository roleRepository,
                             UserRepository userRepository,
                             AssignmentRepository assignmentRepository,
                             DecisionRepository decisionRepository,
                             UserService userService,
                             ConferenceService conferenceService,
                             FileStorageService storage) {
        this.submissionRepository = submissionRepository;
        this.conferenceRepository = conferenceRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.decisionRepository = decisionRepository;
        this.userService = userService;
        this.conferenceService = conferenceService;
        this.storage = storage;
    }

    // ================= Submit =================

    /** The conference of the "submit a paper" page: it must accept submissions (FR-CON-08). */
    @Transactional(readOnly = true)
    public Conference getOpenConference(Long conferenceId) {
        Conference conference = conferenceRepository.findWithTopicsById(conferenceId)
                .orElseThrow(() -> new NotFoundException("Conference not found"));
        if (!conference.isOpenForSubmissions()) {
            throw new BusinessRuleException("This conference is not accepting submissions.");
        }
        return conference;
    }

    /** FR-SUB-01 to FR-SUB-03: creates a submission; the submitter becomes its corresponding author. */
    @Transactional
    public Submission submit(Long conferenceId, SubmissionForm form, String email) {
        Conference conference = getOpenConference(conferenceId);
        User me = userService.getByEmail(email);

        Set<Topic> topics = resolveTopics(conference, form.getTopicIds());
        List<SubmissionForm.CoAuthor> coAuthors = readCoAuthors(form);
        storage.checkPdf(form.getPdf());

        Submission submission = new Submission(conference);
        copyFields(form, submission);
        submission.getTopics().addAll(topics);
        submission.addAuthor(me.getFullName(), me.getEmail(), me, true);
        addCoAuthors(submission, coAuthors, me);

        // The file is stored last, once everything else is valid
        MultipartFile pdf = form.getPdf();
        submission.setPdf(storage.storePdf(pdf), cleanFileName(pdf.getOriginalFilename()), pdf.getSize());

        submissionRepository.save(submission);
        grantAuthorRoles(conference, submission);
        return submission;
    }

    // ================= Read =================

    /** "My submissions": the papers where I am an author. */
    @Transactional(readOnly = true)
    public List<Submission> listMine(String email) {
        User me = userService.getByEmail(email);
        return submissionRepository.findDistinctByAuthorsUserIdOrderBySubmittedAtDesc(me.getId());
    }

    /** A submission seen by one of its authors. */
    @Transactional(readOnly = true)
    public Submission getForAuthor(Long submissionId, String email) {
        Submission submission = findWithDetails(submissionId);
        requireAuthor(submission, userService.getByEmail(email));
        return submission;
    }

    /** FR-DEC-04: the decision is shown to the authors only after publication. */
    @Transactional(readOnly = true)
    public Optional<Decision> publishedDecision(Submission submission) {
        if (!decisionsPublished(submission.getConference())) {
            return Optional.empty();
        }
        return decisionRepository.findBySubmissionId(submission.getId());
    }

    /** FR-REV-07: reviews shown to the authors after publication (the page hides reviewers and confidential comments). */
    @Transactional(readOnly = true)
    public List<Review> publishedReviews(Submission submission) {
        if (!decisionsPublished(submission.getConference())) {
            return List.of();
        }
        return assignmentRepository.findBySubmissionIdOrderByAssignedAtAsc(submission.getId()).stream()
                .map(Assignment::getReview)
                .filter(r -> r != null)
                .toList();
    }

    // ================= Edit / withdraw =================

    /** FR-SUB-04: the authors edit metadata and may replace the PDF before the deadline. */
    @Transactional
    public void update(Long submissionId, SubmissionForm form, String email) {
        Submission submission = findWithDetails(submissionId);
        User me = userService.getByEmail(email);
        requireAuthor(submission, me);

        if (!submission.isEditable()) {
            throw new BusinessRuleException("This submission can no longer be modified (deadline passed or withdrawn).");
        }

        Set<Topic> topics = resolveTopics(submission.getConference(), form.getTopicIds());
        List<SubmissionForm.CoAuthor> coAuthors = readCoAuthors(form);
        MultipartFile newPdf = form.getPdf();
        boolean replacePdf = newPdf != null && !newPdf.isEmpty();
        if (replacePdf) {
            storage.checkPdf(newPdf);
        }

        copyFields(form, submission);
        submission.getTopics().clear();
        submission.getTopics().addAll(topics);

        // Keep the corresponding author, replace the co-authors
        SubmissionAuthor corresponding = submission.getAuthors().stream()
                .filter(SubmissionAuthor::isCorresponding)
                .findFirst()
                .orElseThrow();
        submission.getAuthors().removeIf(a -> !a.isCorresponding());
        User correspondingUser = corresponding.getUser() != null ? corresponding.getUser() : me;
        addCoAuthors(submission, coAuthors, correspondingUser);

        if (replacePdf) {
            String oldFile = submission.getPdfPath();
            submission.setPdf(storage.storePdf(newPdf), cleanFileName(newPdf.getOriginalFilename()), newPdf.getSize());
            storage.delete(oldFile);
        }
        grantAuthorRoles(submission.getConference(), submission);
    }

    /** FR-SUB-06: an author can withdraw a submission before the decisions are published. */
    @Transactional
    public void withdraw(Long submissionId, String email) {
        Submission submission = findWithDetails(submissionId);
        requireAuthor(submission, userService.getByEmail(email));

        if (submission.getStatus() != SubmissionStatus.SUBMITTED || decisionsPublished(submission.getConference())) {
            throw new BusinessRuleException("This submission can no longer be withdrawn.");
        }
        submission.setStatus(SubmissionStatus.WITHDRAWN);
    }

    // ================= PDF download =================

    /**
     * NFR-SEC-05: the PDF is sent only to its authors, the PC chairs of the conference
     * and the assigned reviewers. Reviewers get an anonymous file name (NFR-PRI-01).
     */
    @Transactional(readOnly = true)
    public PdfDownload getPdf(Long submissionId, String email) {
        Submission submission = findWithDetails(submissionId);
        User me = userService.getByEmail(email);

        if (isAuthor(submission, me) || conferenceService.isChair(submission.getConference().getId(), email)) {
            return new PdfDownload(storage.load(submission.getPdfPath()), submission.getPdfOriginalName());
        }
        if (assignmentRepository.existsBySubmissionIdAndReviewerId(submissionId, me.getId())) {
            return new PdfDownload(storage.load(submission.getPdfPath()), "submission-" + submissionId + ".pdf");
        }
        throw new AccessDeniedException("You cannot download this paper.");
    }

    // ================= Helpers =================

    public boolean isAuthor(Submission submission, User user) {
        return submission.getAuthors().stream().anyMatch(a ->
                (a.getUser() != null && a.getUser().getId().equals(user.getId()))
                        || a.getEmail().equalsIgnoreCase(user.getEmail()));
    }

    private Submission findWithDetails(Long submissionId) {
        return submissionRepository.findWithDetailsById(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));
    }

    private void requireAuthor(Submission submission, User user) {
        if (!isAuthor(submission, user)) {
            throw new AccessDeniedException("Only the authors of this paper can do this.");
        }
    }

    private boolean decisionsPublished(Conference conference) {
        return conference.getPhase() == ConferencePhase.DECISIONS_PUBLISHED
                || conference.getPhase() == ConferencePhase.CLOSED;
    }

    private Set<Topic> resolveTopics(Conference conference, List<Long> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            throw new BusinessRuleException("Choose at least one topic.");
        }
        Set<Topic> topics = new HashSet<>();
        for (Topic topic : conference.getTopics()) {
            if (topicIds.contains(topic.getId())) {
                topics.add(topic);
            }
        }
        if (topics.size() != new HashSet<>(topicIds).size()) {
            throw new BusinessRuleException("One of the chosen topics does not belong to this conference.");
        }
        return topics;
    }

    private List<SubmissionForm.CoAuthor> readCoAuthors(SubmissionForm form) {
        try {
            return form.parseCoAuthors();
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(e.getMessage());
        }
    }

    /** FR-SUB-03: co-authors are identified by email and linked to their account if they have one. */
    private void addCoAuthors(Submission submission, List<SubmissionForm.CoAuthor> coAuthors, User correspondingUser) {
        Set<String> seen = new HashSet<>();
        seen.add(correspondingUser.getEmail().toLowerCase());
        for (SubmissionForm.CoAuthor co : coAuthors) {
            if (!seen.add(co.email().toLowerCase())) {
                continue;   // same person twice
            }
            User account = userRepository.findByEmailIgnoreCase(co.email()).orElse(null);
            submission.addAuthor(co.fullName(), co.email(), account, false);
        }
    }

    /** FR-SUB-03: every author with an account gets the AUTHOR role in the conference. */
    private void grantAuthorRoles(Conference conference, Submission submission) {
        for (SubmissionAuthor author : submission.getAuthors()) {
            User user = author.getUser();
            if (user != null && !roleRepository.existsByConferenceIdAndUserIdAndRole(
                    conference.getId(), user.getId(), RoleType.AUTHOR)) {
                roleRepository.save(new ConferenceRole(user, conference, RoleType.AUTHOR));
            }
        }
    }

    private void copyFields(SubmissionForm form, Submission submission) {
        submission.setTitle(form.getTitle().trim());
        submission.setAbstractText(form.getAbstractText().trim());
        submission.setKeywords(form.getKeywords() == null ? null : form.getKeywords().trim());
    }

    /** Keeps only the file name (some browsers send the full path) and limits its length. */
    private String cleanFileName(String original) {
        if (original == null || original.isBlank()) {
            return "paper.pdf";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.length() > 200 ? name.substring(0, 200) : name;
    }
}
