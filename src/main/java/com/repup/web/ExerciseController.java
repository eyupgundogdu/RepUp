package com.repup.web;

import com.repup.dto.ExerciseCard;
import com.repup.dto.ExerciseDetail;
import com.repup.service.ExerciseService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * Public exercise library (SPEC §6). Filters live in the query string (?q=&muscle=&equipment=&page=),
 * so every filtered list has a shareable URL.
 */
@Controller
public class ExerciseController {

    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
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
    public String detail(@PathVariable String slug, Model model) {
        ExerciseDetail exercise = exerciseService.findDetail(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("exercise", exercise);
        return "exercises/detail";
    }
}
