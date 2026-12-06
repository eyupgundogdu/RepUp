package com.repup.web;

import com.repup.domain.AppUser;
import com.repup.dto.HistoryItem;
import com.repup.dto.ProgressView;
import com.repup.service.HistoryService;
import com.repup.service.UserService;
import com.repup.service.WorkoutService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/** Workout history (FR-14) and progress charts (FR-15). */
@Controller
public class HistoryController {

    private static final java.time.format.DateTimeFormatter LABEL =
            java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH);

    private final UserService userService;
    private final HistoryService historyService;
    private final WorkoutService workoutService;

    public HistoryController(UserService userService, HistoryService historyService, WorkoutService workoutService) {
        this.userService = userService;
        this.historyService = historyService;
        this.workoutService = workoutService;
    }

    @GetMapping("/app/history")
    public String history(@RequestParam(defaultValue = "1") int page, Authentication auth, Model model) {
        Page<HistoryItem> items = historyService.history(user(auth).getId(), page - 1);
        model.addAttribute("items", items);
        model.addAttribute("page", page);
        return "app/history";
    }

    /** A finished workout's detail is the same summary that is shown right after finishing. */
    @GetMapping("/app/history/{id}")
    public String historyDetail(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("workout", workoutService.view(user(auth).getId(), id));
        return "app/workout";
    }

    @GetMapping("/app/progress")
    public String progress(Authentication auth, Model model) {
        model.addAttribute("exercises", historyService.exercisesWithProgress(user(auth).getId()));
        return "app/progress";
    }

    @GetMapping("/app/progress/{slug}")
    public String progressDetail(@PathVariable String slug, Authentication auth, Model model) {
        ProgressView view = historyService.progress(user(auth).getId(), slug);
        model.addAttribute("progress", view);
        // Chart data goes into a JSON <script type="application/json"> block, read by progress.js.
        model.addAttribute("chartData", Map.of(
                "labels", view.points().stream().map(p -> p.date().format(LABEL)).toList(),
                "topWeight", view.points().stream().map(ProgressView.Point::topWeightKg).toList(),
                "e1rm", view.points().stream().map(p -> p.e1rmKg() == null ? null : p.e1rmKg()).toList()));
        return "app/progress-detail";
    }

    private AppUser user(Authentication auth) {
        return userService.getByEmail(auth.getName());
    }
}
