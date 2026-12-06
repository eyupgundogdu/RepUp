package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.dto.ExerciseCard;
import com.repup.dto.ExerciseDetail;
import com.repup.dto.FilterOption;
import com.repup.service.ExerciseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExerciseController.class)
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
class ExerciseControllerTest {

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private ExerciseService exerciseService;

    @MockitoBean
    private com.repup.service.HistoryService historyService;

    @MockitoBean
    private com.repup.service.UserService userService;

    @Autowired
    private MockMvc mockMvc;

    private static final ExerciseCard BENCH =
            new ExerciseCard("bench-press", "Bench Press", null, "Chest", List.of("Chest"));

    @Test
    void libraryIsPublicAndPassesFiltersToService() throws Exception {
        when(exerciseService.search("bench", "chest", "barbell", 1))
                .thenReturn(new PageImpl<>(List.of(BENCH), PageRequest.of(1, 24), 30));
        when(exerciseService.muscleOptions()).thenReturn(List.of(new FilterOption("chest", "Chest")));
        when(exerciseService.equipmentOptions()).thenReturn(List.of(new FilterOption("barbell", "Barbell")));

        mockMvc.perform(get("/exercises").param("q", "bench").param("muscle", "chest")
                        .param("equipment", "barbell").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Exercise library")))
                .andExpect(content().string(containsString("href=\"/exercises/bench-press\"")))
                .andExpect(content().string(containsString("Page <span>2</span> of <span>2</span>")))
                // Previous-page link keeps the filters, so the URL can be shared.
                .andExpect(content().string(containsString("/exercises?q=bench&amp;muscle=chest&amp;equipment=barbell&amp;page=1")))
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://repup.example/exercises\">")))
                .andExpect(content().string(not(containsString("noindex"))));

        verify(exerciseService).search("bench", "chest", "barbell", 1);
    }

    @Test
    void detailPageShowsExerciseWithSeoTitle() throws Exception {
        when(exerciseService.findDetail("bench-press")).thenReturn(Optional.of(new ExerciseDetail(
                "bench-press", "Bench Press", "<p>Lie on the bench.</p>", null, "Chest",
                List.of("Chest"), List.of("Triceps"), List.of("Barbell", "Bench"), List.of())));

        mockMvc.perform(get("/exercises/bench-press"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Bench Press: muscles worked &amp; how to do it | RepUp</title>")))
                .andExpect(content().string(containsString("muscles worked (Chest)")))
                .andExpect(content().string(containsString("<p>Lie on the bench.</p>")))
                .andExpect(content().string(containsString("Barbell, Bench")))
                .andExpect(content().string(containsString("wger.de")))
                .andExpect(content().string(containsString("\"@type\":\"BreadcrumbList\"")))
                .andExpect(content().string(containsString("\"name\":\"Bench Press\"")));
    }

    @Test
    void unknownExerciseReturns404() throws Exception {
        when(exerciseService.findDetail(anyString())).thenReturn(Optional.empty());

        mockMvc.perform(get("/exercises/does-not-exist")).andExpect(status().isNotFound());
    }
}
