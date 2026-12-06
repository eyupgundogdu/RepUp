package com.repup.web;

import com.repup.config.AppProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@Controller
public class HomeController {

    private final AppProperties appProperties;

    public HomeController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping("/")
    public String home(Model model) {
        String base = appProperties.baseUrl();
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
