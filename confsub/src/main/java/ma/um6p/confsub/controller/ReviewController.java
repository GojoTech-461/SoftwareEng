package ma.um6p.confsub.controller;

import jakarta.validation.Valid;
import ma.um6p.confsub.dto.ReviewForm;
import ma.um6p.confsub.model.Assignment;
import ma.um6p.confsub.service.BusinessRuleException;
import ma.um6p.confsub.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Web layer for reviewers: assigned papers and the double-blind review form (T8).
 */
@Controller
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/mine")
    public String myReviews(Principal principal, Model model) {
        model.addAttribute("assignments", reviewService.listMyAssignments(principal.getName()));
        return "reviews/mine";
    }

    @GetMapping("/{assignmentId}")
    public String reviewForm(@PathVariable Long assignmentId, Principal principal, Model model) {
        Assignment assignment = reviewService.getMyAssignment(assignmentId, principal.getName());
        model.addAttribute("form", assignment.getReview() == null ? new ReviewForm() : ReviewForm.from(assignment.getReview()));
        fillModel(assignment, model);
        return "reviews/form";
    }

    @PostMapping("/{assignmentId}")
    public String saveReview(@PathVariable Long assignmentId, @Valid @ModelAttribute("form") ReviewForm form,
                             BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                reviewService.saveReview(assignmentId, form, principal.getName());
                redirect.addFlashAttribute("success", "Review saved. You can edit it until the review deadline.");
                return "redirect:/reviews/mine";
            } catch (BusinessRuleException e) {
                result.reject("review", e.getMessage());
            }
        }
        fillModel(reviewService.getMyAssignment(assignmentId, principal.getName()), model);
        return "reviews/form";
    }

    private void fillModel(Assignment assignment, Model model) {
        model.addAttribute("assignment", assignment);
        model.addAttribute("submission", assignment.getSubmission());
        model.addAttribute("conference", assignment.getSubmission().getConference());
        model.addAttribute("canReview", reviewService.canReview(assignment));
    }
}
