package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.repository.ExerciseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SeoController.class)
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
class SeoControllerTest {

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private ExerciseRepository exerciseRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void robotsBlocksPrivateAreaAndPointsToSitemap() throws Exception {
        mockMvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Disallow: /app/")))
                .andExpect(content().string(containsString("Disallow: /api/")))
                .andExpect(content().string(containsString("Sitemap: https://repup.example/sitemap.xml")));
    }

    @Test
    void sitemapListsStaticPagesAndEveryExercise() throws Exception {
        ExerciseRepository.SitemapEntry bench = new ExerciseRepository.SitemapEntry() {
            public String getSlug() { return "bench-press"; }
            public Instant getLastSyncedAt() { return Instant.parse("2026-12-01T03:00:00Z"); }
        };
        when(exerciseRepository.findSitemapEntries()).thenReturn(List.of(bench));

        mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/xml"))
                .andExpect(content().string(containsString("<loc>https://repup.example/</loc>")))
                .andExpect(content().string(containsString("<loc>https://repup.example/exercises</loc>")))
                .andExpect(content().string(containsString(
                        "<loc>https://repup.example/exercises/bench-press</loc><lastmod>2026-12-01</lastmod>")));
    }
}
