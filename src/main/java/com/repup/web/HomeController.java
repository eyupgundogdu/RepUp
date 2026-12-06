package com.repup.web;

import com.repup.config.AppProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@Controller
public class HomeController {

    private final AppProperties appProperties;
    private final com.repup.service.ExerciseService exerciseService;

    public HomeController(AppProperties appProperties, com.repup.service.ExerciseService exerciseService) {
        this.appProperties = appProperties;
        this.exerciseService = exerciseService;
    }

    /** Example week for the hero heatmap (landing.js then animates through more weeks). */
    private static com.repup.dto.MuscleMapView demoMap() {
        com.repup.service.MuscleLoad load = new com.repup.service.MuscleLoad();
        load.add(java.util.List.of(com.repup.domain.MuscleGroup.CHEST, com.repup.domain.MuscleGroup.LATS), java.util.List.of(com.repup.domain.MuscleGroup.SHOULDERS), 12);
        load.add(java.util.List.of(com.repup.domain.MuscleGroup.QUADS, com.repup.domain.MuscleGroup.TRICEPS, com.repup.domain.MuscleGroup.BICEPS), java.util.List.of(), 4);
        return load.toView();
    }

    @GetMapping("/")
    public String home(Model model) {
        String base = appProperties.baseUrl();
        model.addAttribute("exerciseCount", exerciseService.listedCount());
        model.addAttribute("demoMap", demoMap());
        // JSON-LD "WebSite" with a SearchAction: tells search engines our library has a search box.
        model.addAttribute("structuredData", Map.of(
                "@context", "https://schema.org",
                "@type", "WebSite",
                "name", "RepUp",
                "url", base + "/",
                "potentialAction", Map.of(
                        "@type", "SearchAction",
                        "target", Map.of("@type", "EntryPoint", "urlTemplate", base + "/exercises?q={search_term_string}"),
                        "query-input", "required name=search_term_string")));
        return "index";
    }
}
