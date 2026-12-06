package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.dto.ProgramView;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Optional;

/** The weekly programme overview (FR-8). */
@Controller
public class ProgramController {

    private final UserService userService;
    private final ProgramService programService;

    public ProgramController(UserService userService, ProgramService programService) {
        this.userService = userService;
        this.programService = programService;
    }

    @GetMapping("/app/program")
    public String program(Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        Optional<ProgramView> program = programService.activeProgram(user.getId());
        if (program.isEmpty()) {
            return "redirect:/app/onboarding";
        }
        model.addAttribute("program", program.get());
        return "app/program";
    }
}
