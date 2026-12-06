package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.dto.ExerciseTargetForm;
import com.repup.service.CustomProgramService;
import com.repup.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Custom programme editor: build your own programme or edit the active one, day by day.
 * Plain HTML forms (POST + redirect), so it works without JavaScript; the muscle heatmap is
 * redrawn by the server after every change.
 */
@Controller
public class CustomProgramController {

    private final UserService userService;
    private final CustomProgramService custom;

    public CustomProgramController(UserService userService, CustomProgramService custom) {
        this.userService = userService;
        this.custom = custom;
    }

    private Long userId(Authentication auth) {
        return userService.getByEmail(auth.getName()).getId();
    }

    private static String editor(Long programId, String anchor) {
        return "redirect:/app/program/" + programId + "/edit" + (anchor == null ? "" : "#" + anchor);
    }

    @PostMapping("/app/program/custom")
    public String create(Authentication auth) {
        AppUser user = userService.getByEmail(auth.getName());
        return editor(custom.createDraft(user), null);
    }

    @GetMapping("/app/program/{id}/edit")
    public String edit(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("editor", custom.editor(userId(auth), id));
        return "app/program-editor";
    }

    @PostMapping("/app/program/{id}/name")
    public String rename(@PathVariable Long id, @RequestParam String name, Authentication auth) {
        custom.rename(userId(auth), id, name);
        return editor(id, null);
    }

    @PostMapping("/app/program/{id}/days")
    public String addDay(@PathVariable Long id, Authentication auth) {
        Long dayId = custom.addDay(userId(auth), id);
        return editor(id, "day-" + dayId);
    }

    @PostMapping("/app/program/{id}/days/{dayId}/name")
    public String renameDay(@PathVariable Long id, @PathVariable Long dayId, @RequestParam String name, Authentication auth) {
        custom.renameDay(userId(auth), id, dayId, name);
        return editor(id, "day-" + dayId);
    }

    @PostMapping("/app/program/{id}/days/{dayId}/delete")
    public String removeDay(@PathVariable Long id, @PathVariable Long dayId, Authentication auth) {
        custom.removeDay(userId(auth), id, dayId);
        return editor(id, null);
    }

    @PostMapping("/app/program/{id}/days/{dayId}/exercises")
    public String addExercise(@PathVariable Long id, @PathVariable Long dayId,
                              @Valid @ModelAttribute ExerciseTargetForm form, BindingResult result,
                              Authentication auth, RedirectAttributes redirect) {
        if (result.hasErrors() || form.trainingExerciseId() == null) {
            redirect.addFlashAttribute("error", "Choose an exercise and check the numbers: 1–10 sets, 1–50 reps (lowest ≤ highest), 30–600 s rest.");
        } else {
            custom.addExercise(userId(auth), id, dayId, form);
        }
        return editor(id, "day-" + dayId);
    }

    @PostMapping("/app/program/{id}/exercises/{peId}")
    public String updateExercise(@PathVariable Long id, @PathVariable Long peId, @RequestParam Long dayId,
                                 @Valid @ModelAttribute ExerciseTargetForm form, BindingResult result,
                                 Authentication auth, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", "Check the numbers: 1–10 sets, 1–50 reps (lowest ≤ highest), 30–600 s rest.");
        } else {
            custom.updateExercise(userId(auth), id, peId, form);
        }
        return editor(id, "day-" + dayId);
    }

    @PostMapping("/app/program/{id}/exercises/{peId}/delete")
    public String removeExercise(@PathVariable Long id, @PathVariable Long peId, @RequestParam Long dayId, Authentication auth) {
        custom.removeExercise(userId(auth), id, peId);
        return editor(id, "day-" + dayId);
    }

    @PostMapping("/app/program/{id}/activate")
    public String activate(@PathVariable Long id, Authentication auth) {
        custom.activate(userId(auth), id);
        return "redirect:/app/program?switched";
    }

    @PostMapping("/app/program/{id}/discard")
    public String discard(@PathVariable Long id, Authentication auth) {
        custom.discardDraft(userId(auth), id);
        return "redirect:/app/program";
    }

    /** Rule broken (e.g. deleting the last day): show the message on the editor instead of an error page. */
    @ExceptionHandler(IllegalStateException.class)
    public String ruleBroken(IllegalStateException e, RedirectAttributes redirect,
                             jakarta.servlet.http.HttpServletRequest request) {
        redirect.addFlashAttribute("error", e.getMessage() + ".");
        String uri = request.getRequestURI();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/app/program/(\\d{1,18})/").matcher(uri);
        return m.find() ? editor(Long.valueOf(m.group(1)), null) : "redirect:/app/program";
    }
}
