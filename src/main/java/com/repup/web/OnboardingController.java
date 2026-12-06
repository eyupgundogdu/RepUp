package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.domain.EquipmentAccess;
import com.repup.domain.Goal;
import com.repup.domain.Level;
import com.repup.dto.OnboardingForm;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/** The four onboarding questions (FR-7). Submitting builds a new programme (FR-8, FR-9). */
@Controller
public class OnboardingController {

    private final UserService userService;
    private final ProgramService programService;

    public OnboardingController(UserService userService, ProgramService programService) {
        this.userService = userService;
        this.programService = programService;
    }

    @ModelAttribute
    public void options(Model model) {
        model.addAttribute("goals", Goal.values());
        model.addAttribute("levels", Level.values());
        model.addAttribute("accessOptions", EquipmentAccess.values());
        model.addAttribute("dayOptions", new int[]{2, 3, 4, 5, 6});
    }

    @GetMapping("/app/onboarding")
    public String form(Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        model.addAttribute("form", programService.currentAnswers(user.getId()));
        model.addAttribute("redo", programService.hasCompletedOnboarding(user.getId()));
        return "app/onboarding";
    }

    @PostMapping("/app/onboarding")
    public String submit(@Valid @ModelAttribute("form") OnboardingForm form, BindingResult result,
                         Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        if (result.hasErrors()) {
            model.addAttribute("redo", programService.hasCompletedOnboarding(user.getId()));
            return "app/onboarding";
        }
        programService.completeOnboarding(user, form);
        return "redirect:/app/program?created";
    }
}
