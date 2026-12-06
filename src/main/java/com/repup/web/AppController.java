package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The logged-in area. The dashboard grows with later features. */
@Controller
public class AppController {

    private final UserService userService;
    private final ProgramService programService;

    public AppController(UserService userService, ProgramService programService) {
        this.userService = userService;
        this.programService = programService;
    }

    @GetMapping("/app")
    public String dashboard(Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        // New users answer the onboarding questions first (SPEC §10).
        if (!programService.hasCompletedOnboarding(user.getId())) {
            return "redirect:/app/onboarding";
        }
        model.addAttribute("user", user);
        model.addAttribute("program", programService.activeProgram(user.getId()).orElse(null));
        return "app/dashboard";
    }
}
