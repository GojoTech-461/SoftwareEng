package ma.um6p.confsub.controller;

import jakarta.validation.Valid;
import ma.um6p.confsub.dto.ConferenceForm;
import ma.um6p.confsub.model.Conference;
import ma.um6p.confsub.service.BusinessRuleException;
import ma.um6p.confsub.service.ConferenceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ma.um6p.confsub.model.ConferencePhase;
import ma.um6p.confsub.model.RoleType;

import java.security.Principal;

@Controller
@RequestMapping("/conferences")
public class ConferenceController {
    private final ConferenceService conferenceService;

    public ConferenceController(ConferenceService confSer){
        this.conferenceService = confSer;
    }

    @GetMapping("/mine")
    public String myConference(Principal principal, Model model){
        model.addAttribute("roles",conferenceService.listMyRoles(principal.getName()));
        return "conferences/mine";
    }

    @GetMapping("/new")
    public String newForm(Model model){
        model.addAttribute("form", new ConferenceForm());
        return "conferences/new";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ConferenceForm form, BindingResult result, Principal principal, RedirectAttributes redirect){
        if(!form.datesInOrder()){
            result.rejectValue("reviewDeadline", "order", "The review deadline must be after the submission deadline, and before the notification date");
        }

        if(result.hasErrors()){
            return "conferences/new";
        }

        Conference conference = conferenceService.create(form, principal.getName());

        redirect.addFlashAttribute("success", "Conference created. You are its PC chair.");
        return "redirect:/conferences/" + conference.getId() + "/manage";
    }

    private void fillManageModel(Conference conference, Model model){
        model.addAttribute("conference", conference);
        model.addAttribute("committee", conferenceService.listCommittee(conference.getId()));
        model.addAttribute("nextPhase", conference.getPhase().next());
    }

    @GetMapping("/{id}/manage")
    public String manage(@PathVariable Long id, Principal principal, Model model){
        Conference conference = conferenceService.getForChair(id, principal.getName());
        model.addAttribute("form", ConferenceForm.from(conference));
        fillManageModel(conference, model);
        return "conferences/manage";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ConferenceForm form, BindingResult result, Principal principal, Model model, RedirectAttributes redirect){
        if(!form.datesInOrder()){
            result.rejectValue("reviewDeadline", "order", "The review deadline must be after the submission deadline , and before the notification date");
        }

        if(result.hasErrors()){
            fillManageModel(conferenceService.getForChair(id, principal.getName()), model);
            return "conferences/manage";
        }

        try {
            conferenceService.update(id, form, principal.getName());
            redirect.addFlashAttribute("success", "Conference updated.");
        } catch (BusinessRuleException e){
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/conferences/" + id +"/manage";
    }

    @PostMapping("/{id}/phase")
    public String advancePhase(@PathVariable Long id, Principal principal, RedirectAttributes redirect){
        try{
            ConferencePhase next = conferenceService.advancePhase(id, principal.getName());
            redirect.addFlashAttribute("success", "The conference is now in phase: " + next.toString() + ".");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/conferences/" + id + "/manage";
    }

    @PostMapping("/{id}/members")
    public String addMember(@PathVariable Long id, @RequestParam String email, @RequestParam RoleType role, Principal principal, RedirectAttributes redirect){
        try{
            conferenceService.addMember(id, email, role, principal.getName());
            redirect.addFlashAttribute("success", email.trim() + "added as " + role.getLabel());
        } catch (BusinessRuleException e){
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/conferences/" + id + "/manage#committee";
    }

    @PostMapping("/{id}/members/{roleId}/delete")
    public String removeMember(@PathVariable Long id, @PathVariable Long roleId, Principal principal, RedirectAttributes redirect){
        try{
            conferenceService.removeMember(id, roleId, principal.getName());
            redirect.addFlashAttribute("success", "Member removed.");
        } catch(BusinessRuleException e){
            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/conferences/" + id + "/manage#committee";
    }

}
