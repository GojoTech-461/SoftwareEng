package ma.um6p.confsub.controller;

import ma.um6p.confsub.service.ConferenceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;


/**
 * Home page. Public: it shows different content for visitors and logged-in users.
 */
@Controller
public class HomeController {

    private final ConferenceService conferenceService;

    public HomeController(ConferenceService confSer){
        this.conferenceService = confSer;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("openConferences", conferenceService.listOpenConferences());
        return "home";
    }
}
