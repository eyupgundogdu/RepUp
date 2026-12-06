package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.service.UserService;
import com.repup.service.WorkoutService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Pages of the live workout screen (FR-11). Saving sets goes through {@link WorkoutApiController}. */
@Controller
public class WorkoutController {

    private final UserService userService;
    private final WorkoutService workoutService;

    public WorkoutController(UserService userService, WorkoutService workoutService) {
        this.userService = userService;
        this.workoutService = workoutService;
    }

    @PostMapping("/app/workouts")
    public String start(@RequestParam Long programDayId, Authentication authentication) {
        AppUser user = userService.getByEmail(authentication.getName());
        return "redirect:/app/workouts/" + workoutService.start(user, programDayId);
    }

    @GetMapping("/app/workouts/{id}")
    public String workout(@PathVariable Long id, Authentication authentication, Model model) {
        AppUser user = userService.getByEmail(authentication.getName());
        model.addAttribute("workout", workoutService.view(user.getId(), id));
        return "app/workout";
    }
}
