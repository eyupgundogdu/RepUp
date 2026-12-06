package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.dto.ProgramView;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/** The weekly programme overview (FR-8). */
@Controller
public class ProgramController {

    private final UserService userService;
    private final ProgramService programService;
    private final com.repup.service.MuscleMapService muscleMaps;
    private final com.repup.service.CustomProgramService custom;

    public ProgramController(UserService userService, ProgramService programService,
                             com.repup.service.MuscleMapService muscleMaps, com.repup.service.CustomProgramService custom) {
        this.userService = userService;
        this.programService = programService;
        this.muscleMaps = muscleMaps;
        this.custom = custom;
    }

    @GetMapping("/app/program")
    public String program(Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        Optional<ProgramView> program = programService.activeProgram(user.getId());
        if (program.isEmpty()) {
            return "redirect:/app/onboarding";
        }
        model.addAttribute("program", program.get());
        muscleMaps.plannedForActiveProgram(user.getId()).ifPresent(m -> model.addAttribute("plannedMap", m));
        custom.draftId(user.getId()).ifPresent(d -> model.addAttribute("draftId", d));
        return "app/program";
    }

    /** FR-18: choose another exercise with the same movement pattern ("the machine is busy"). */
    @GetMapping("/app/program/exercises/{id}/swap")
    public String swapForm(@PathVariable Long id, @RequestParam(defaultValue = "/app/program") String back,
                           Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        model.addAttribute("swap", programService.swapOptions(user.getId(), id));
        model.addAttribute("back", safeBack(back));
        return "app/swap";
    }

    @PostMapping("/app/program/exercises/{id}/swap")
    public String swap(@PathVariable Long id, @RequestParam Long trainingExerciseId,
                       @RequestParam(defaultValue = "/app/program") String back, Authentication authentication) {
        AppUser user = userService.getByEmail(authentication.getName());
        programService.swap(user.getId(), id, trainingExerciseId);
        return "redirect:" + safeBack(back);
    }

    /** Only our own two pages are allowed as the return address (no open redirect). */
    static String safeBack(String back) {
        return back != null && back.matches("/app/program|/app/workouts/\\d{1,18}") ? back : "/app/program";
    }
}
