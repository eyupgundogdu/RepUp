package com.repup.web;

import com.repup.config.AppProperties;
import com.repup.dto.ExerciseCard;
import com.repup.dto.ExerciseDetail;
import com.repup.service.ExerciseService;
import com.repup.service.HistoryService;
import com.repup.service.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Public exercise library (SPEC §6). Filters live in the query string (?q=&muscle=&equipment=&page=),
 * so every filtered list has a shareable URL.
 */
@Controller
public class ExerciseController {

    private final ExerciseService exerciseService;
    private final AppProperties appProperties;
    private final HistoryService historyService;
    private final UserService userService;

    public ExerciseController(ExerciseService exerciseService, AppProperties appProperties,
                              HistoryService historyService, UserService userService) {
        this.exerciseService = exerciseService;
        this.appProperties = appProperties;
        this.historyService = historyService;
        this.userService = userService;
    }

    @GetMapping("/exercises")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String muscle,
                       @RequestParam(defaultValue = "") String equipment,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {
        Page<ExerciseCard> results = exerciseService.search(q, muscle, equipment, page - 1);
        model.addAttribute("results", results);
        model.addAttribute("q", q);
        model.addAttribute("muscle", muscle);
        model.addAttribute("equipment", equipment);
        model.addAttribute("page", page);
        model.addAttribute("muscleOptions", exerciseService.muscleOptions());
        model.addAttribute("equipmentOptions", exerciseService.equipmentOptions());
        return "exercises/list";
    }

    @GetMapping("/exercises/{slug}")
    public String detail(@PathVariable String slug, Authentication authentication, Model model,
                         jakarta.servlet.http.HttpServletRequest request) {
        java.util.Optional<String> moved = exerciseService.redirectSlug(slug);
        if (moved.isPresent()) {
            // A duplicate hidden by the library clean-up: 301 tells search engines the page moved for good.
            request.setAttribute(org.springframework.web.servlet.View.RESPONSE_STATUS_ATTRIBUTE, HttpStatus.MOVED_PERMANENTLY);
            return "redirect:/exercises/" + moved.get();
        }
        ExerciseDetail exercise = exerciseService.findDetail(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("exercise", exercise);
        model.addAttribute("ogImage", exercise.imageUrl());
        if (authentication != null && !(authentication instanceof AnonymousAuthenticationToken)) {
            Long userId = userService.getByEmail(authentication.getName()).getId();
            historyService.personalBest(userId, slug).ifPresent(best -> model.addAttribute("personalBest", best));
        }
        // JSON-LD breadcrumb (Home > Exercises > this exercise) so Google can show the path in results.
        String base = appProperties.baseUrl();
        model.addAttribute("structuredData", Map.of(
                "@context", "https://schema.org",
                "@type", "BreadcrumbList",
                "itemListElement", List.of(
                        crumb(1, "Home", base + "/"),
                        crumb(2, "Exercises", base + "/exercises"),
                        crumb(3, exercise.name(), base + "/exercises/" + exercise.slug()))));
        return "exercises/detail";
    }

    private static Map<String, Object> crumb(int position, String name, String url) {
        return Map.of("@type", "ListItem", "position", position, "name", name, "item", url);
    }
}
