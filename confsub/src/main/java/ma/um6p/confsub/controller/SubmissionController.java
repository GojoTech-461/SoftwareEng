package ma.um6p.confsub.controller;

import jakarta.validation.Valid;
import ma.um6p.confsub.dto.SubmissionForm;
import ma.um6p.confsub.model.Submission;
import ma.um6p.confsub.service.BusinessRuleException;
import ma.um6p.confsub.service.PdfDownload;
import ma.um6p.confsub.service.SubmissionService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

/**
 * Web layer for authors: submit, list, edit, withdraw a paper, download the PDF (T7).
 */
@Controller
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    // ---------- Submit (FR-SUB-01) ----------

    @GetMapping("/conferences/{id}/submit")
    public String submitForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("conference", submissionService.getOpenConference(id));
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
        model.addAttribute("form", new SubmissionForm());
        return "submissions/new";
    }

    @PostMapping("/conferences/{id}/submit")
    public String submit(@PathVariable Long id, @Valid @ModelAttribute("form") SubmissionForm form,
                         BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Submission submission = submissionService.submit(id, form, principal.getName());
                redirect.addFlashAttribute("success", "Your paper was submitted. You can edit it until the deadline.");
                return "redirect:/submissions/" + submission.getId();
            } catch (BusinessRuleException e) {
                result.reject("submission", e.getMessage());
            }
        }
        model.addAttribute("conference", submissionService.getOpenConference(id));
        return "submissions/new";
    }

    // ---------- My submissions (FR-SUB-07) ----------

    @GetMapping("/submissions/mine")
    public String mySubmissions(Principal principal, Model model) {
        model.addAttribute("submissions", submissionService.listMine(principal.getName()));
        return "submissions/mine";
    }

    // ---------- Detail, edit, results ----------

    @GetMapping("/submissions/{id}")
    public String detail(@PathVariable Long id, Principal principal, Model model) {
        Submission submission = submissionService.getForAuthor(id, principal.getName());
        model.addAttribute("form", SubmissionForm.from(submission));
        fillDetailModel(submission, model);
        return "submissions/detail";
    }

    @PostMapping("/submissions/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") SubmissionForm form,
                         BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                submissionService.update(id, form, principal.getName());
                redirect.addFlashAttribute("success", "Submission updated.");
                return "redirect:/submissions/" + id;
            } catch (BusinessRuleException e) {
                result.reject("submission", e.getMessage());
            }
        }
        fillDetailModel(submissionService.getForAuthor(id, principal.getName()), model);
        return "submissions/detail";
    }

    @PostMapping("/submissions/{id}/withdraw")
    public String withdraw(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        try {
            submissionService.withdraw(id, principal.getName());
            redirect.addFlashAttribute("success", "Submission withdrawn.");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/submissions/" + id;
    }

    // ---------- PDF (authors, PC chairs, assigned reviewers only) ----------

    @GetMapping("/submissions/{id}/pdf")
    public ResponseEntity<Resource> downloadPdf(@PathVariable Long id, Principal principal) {
        PdfDownload pdf = submissionService.getPdf(id, principal.getName());
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(pdf.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdf.getResource());
    }

    private void fillDetailModel(Submission submission, Model model) {
        model.addAttribute("submission", submission);
        model.addAttribute("conference", submission.getConference());
        model.addAttribute("decision", submissionService.publishedDecision(submission).orElse(null));
        model.addAttribute("reviews", submissionService.publishedReviews(submission));
    }
}
