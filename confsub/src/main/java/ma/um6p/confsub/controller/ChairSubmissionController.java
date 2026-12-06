package ma.um6p.confsub.controller;

import ma.um6p.confsub.model.Conference;
import ma.um6p.confsub.model.DecisionOutcome;
import ma.um6p.confsub.model.Submission;
import ma.um6p.confsub.service.BusinessRuleException;
import ma.um6p.confsub.service.ConferenceService;
import ma.um6p.confsub.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Web layer for the PC chair: submissions of a conference, reviewer assignment and decisions (T8, T9).
 */
@Controller
@RequestMapping("/conferences/{conferenceId}/submissions")
public class ChairSubmissionController {

    private final ReviewService reviewService;
    private final ConferenceService conferenceService;

    public ChairSubmissionController(ReviewService reviewService, ConferenceService conferenceService) {
        this.reviewService = reviewService;
        this.conferenceService = conferenceService;
    }

    // ---------- All submissions (FR-DEC-01) ----------

    @GetMapping
    public String list(@PathVariable Long conferenceId, Principal principal, Model model) {
        Conference conference = conferenceService.getForChair(conferenceId, principal.getName());
        model.addAttribute("conference", conference);
        model.addAttribute("summaries", reviewService.listSubmissionsForChair(conferenceId, principal.getName()));
        return "chair/submissions";
    }

    // ---------- One submission: reviewers, reviews, decision ----------

    @GetMapping("/{submissionId}")
    public String detail(@PathVariable Long conferenceId, @PathVariable Long submissionId,
                         Principal principal, Model model) {
        Submission submission = reviewService.getSubmissionForChair(conferenceId, submissionId, principal.getName());
        model.addAttribute("conference", submission.getConference());
        model.addAttribute("submission", submission);
        model.addAttribute("assignments", reviewService.listAssignments(submissionId));
        model.addAttribute("candidates", reviewService.listPossibleReviewers(submission));
        model.addAttribute("decision", reviewService.findDecision(submissionId).orElse(null));
        model.addAttribute("outcomes", DecisionOutcome.values());
        return "chair/submission";
    }

    @PostMapping("/{submissionId}/assign")
    public String assign(@PathVariable Long conferenceId, @PathVariable Long submissionId,
                         @RequestParam(required = false) Long reviewerId,
                         Principal principal, RedirectAttributes redirect) {
        try {
            if (reviewerId == null) {
                throw new BusinessRuleException("Choose a reviewer.");
            }
            reviewService.assign(conferenceId, submissionId, reviewerId, principal.getName());
            redirect.addFlashAttribute("success", "Reviewer assigned.");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirectToDetail(conferenceId, submissionId);
    }

    @PostMapping("/{submissionId}/assignments/{assignmentId}/delete")
    public String unassign(@PathVariable Long conferenceId, @PathVariable Long submissionId,
                           @PathVariable Long assignmentId, Principal principal, RedirectAttributes redirect) {
        try {
            reviewService.unassign(conferenceId, submissionId, assignmentId, principal.getName());
            redirect.addFlashAttribute("success", "Reviewer removed.");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirectToDetail(conferenceId, submissionId);
    }

    // ---------- Decision (FR-DEC-02) ----------

    @PostMapping("/{submissionId}/decision")
    public String decide(@PathVariable Long conferenceId, @PathVariable Long submissionId,
                         @RequestParam(required = false) DecisionOutcome outcome,
                         @RequestParam(required = false) String comment,
                         Principal principal, RedirectAttributes redirect) {
        try {
            reviewService.decide(conferenceId, submissionId, outcome, comment, principal.getName());
            redirect.addFlashAttribute("success", "Decision saved. Authors will see it when you publish the decisions.");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirectToDetail(conferenceId, submissionId);
    }

    private String redirectToDetail(Long conferenceId, Long submissionId) {
        return "redirect:/conferences/" + conferenceId + "/submissions/" + submissionId;
    }
}
