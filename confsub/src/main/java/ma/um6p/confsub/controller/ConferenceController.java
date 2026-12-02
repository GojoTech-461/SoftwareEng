package ma.um6p.confsub.controller;

import jakarta.validation.Valid;
import ma.um6p.confsub.dto.ConferenceForm;
import ma.um6p.confsub.model.Conference;
import ma.um6p.confsub.service.ConferenceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

}
