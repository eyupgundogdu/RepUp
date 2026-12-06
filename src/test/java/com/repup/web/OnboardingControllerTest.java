package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.domain.AppUser;
import com.repup.domain.EquipmentAccess;
import com.repup.domain.Goal;
import com.repup.domain.Level;
import com.repup.dto.OnboardingForm;
import com.repup.dto.ProgramView;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({OnboardingController.class, ProgramController.class, AppController.class})
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
@WithMockUser("sam@example.com")
class OnboardingControllerTest {

    @MockitoBean
    private com.repup.service.WorkoutService workoutService;

    @MockitoBean private UserDetailsService userDetailsService;
    @MockitoBean private UserService userService;
    @MockitoBean private ProgramService programService;
    @MockitoBean private com.repup.service.MuscleMapService muscleMaps;
    @MockitoBean private com.repup.service.CustomProgramService customPrograms;
    @Autowired private MockMvc mockMvc;

    private AppUser sam;

    @BeforeEach
    void setUp() {
        sam = new AppUser("sam@example.com", "hash", "Sam");
        ReflectionTestUtils.setField(sam, "id", 7L);
        when(muscleMaps.thisWeek(any())).thenReturn(new com.repup.service.MuscleLoad().toView());
        when(userService.getByEmail("sam@example.com")).thenReturn(sam);
        when(programService.currentAnswers(7L)).thenReturn(OnboardingForm.empty());
    }

    @Test
    void popUpSurvivesTheRedirectFromDashboardToOnboarding() throws Exception {
        when(programService.hasCompletedOnboarding(7L)).thenReturn(false);
        when(programService.currentAnswers(7L)).thenReturn(OnboardingForm.empty());
        org.springframework.mock.web.MockHttpSession session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute("repup.toast", "Your account is ready. Welcome to RepUp!");
        mockMvc.perform(get("/app").session(session)).andExpect(redirectedUrl("/app/onboarding"));
        mockMvc.perform(get("/app/onboarding").session(session))
                .andExpect(content().string(containsString("Your account is ready. Welcome to RepUp!")));
    }

    @Test
    void newUserIsSentFromDashboardToOnboarding() throws Exception {
        when(programService.hasCompletedOnboarding(7L)).thenReturn(false);
        mockMvc.perform(get("/app")).andExpect(redirectedUrl("/app/onboarding"));
    }

    @Test
    void onboardingShowsTheFourQuestionsAndIsNoindex() throws Exception {
        mockMvc.perform(get("/app/onboarding"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What is your main goal?")))
                .andExpect(content().string(containsString("value=\"DUMBBELLS\"")))
                .andExpect(content().string(containsString("noindex")));
    }

    @Test
    void missingAnswersShowErrorsAndCreateNothing() throws Exception {
        mockMvc.perform(post("/app/onboarding").with(csrf()).param("goal", "MUSCLE"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "level", "daysPerWeek", "equipmentAccess"))
                .andExpect(content().string(containsString("Choose your experience level")));
        verify(programService, never()).completeOnboarding(any(), any());
    }

    @Test
    void validAnswersCreateAProgramme() throws Exception {
        mockMvc.perform(post("/app/onboarding").with(csrf())
                        .param("goal", "STRENGTH").param("level", "BEGINNER")
                        .param("daysPerWeek", "3").param("equipmentAccess", "FULL_GYM"))
                .andExpect(redirectedUrl("/app/program?created"));
        verify(programService).completeOnboarding(eq(sam),
                eq(new OnboardingForm(Goal.STRENGTH, Level.BEGINNER, 3, EquipmentAccess.FULL_GYM)));
    }

    @Test
    void dayCountOutsideTwoToSixIsRejected() throws Exception {
        mockMvc.perform(post("/app/onboarding").with(csrf())
                        .param("goal", "STRENGTH").param("level", "BEGINNER")
                        .param("daysPerWeek", "7").param("equipmentAccess", "FULL_GYM"))
                .andExpect(model().attributeHasFieldErrors("form", "daysPerWeek"));
    }

    @Test
    void programmePageShowsDaysAndExercises() throws Exception {
        when(programService.activeProgram(7L)).thenReturn(Optional.of(new ProgramView(1L, "Full Body – Strength",
                "Get stronger", "Beginner", "Full gym", List.of(new ProgramView.Day(10L, "Full Body A", List.of(
                new ProgramView.Item(5L, "Barbell Back Squat", "squats", 3, 4, 6, 180)))))));

        mockMvc.perform(get("/app/program"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Full Body – Strength")))
                .andExpect(content().string(containsString("href=\"/exercises/squats\"")))
                .andExpect(content().string(containsString("3 × 4–6")))
                .andExpect(content().string(containsString("3 min")));
    }

    @Test
    void dashboardShowsNextWorkoutWithStartButton() throws Exception {
        when(programService.hasCompletedOnboarding(7L)).thenReturn(true);
        when(workoutService.dashboard(7L)).thenReturn(new com.repup.dto.DashboardView(
                "Full Body – Strength", 10L, "Full Body A", null, null, null, null, 0));
        mockMvc.perform(get("/app"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Full Body A")))
                .andExpect(content().string(containsString("name=\"programDayId\" value=\"10\"")))
                .andExpect(content().string(containsString("No workouts yet")));
    }

    @Test
    void programmePageWithoutProgrammeGoesToOnboarding() throws Exception {
        when(programService.activeProgram(7L)).thenReturn(Optional.empty());
        mockMvc.perform(get("/app/program")).andExpect(redirectedUrl("/app/onboarding"));
    }

    @Test
    void swapKeepsTheUserOnOurOwnPages() throws Exception {
        mockMvc.perform(post("/app/program/exercises/5/swap").with(csrf())
                        .param("trainingExerciseId", "9").param("back", "https://evil.example"))
                .andExpect(redirectedUrl("/app/program"));
        verify(programService).swap(7L, 5L, 9L);

        mockMvc.perform(post("/app/program/exercises/5/swap").with(csrf())
                        .param("trainingExerciseId", "9").param("back", "/app/workouts/12"))
                .andExpect(redirectedUrl("/app/workouts/12"));
    }

    @Test
    void swapPageListsAlternatives() throws Exception {
        when(programService.swapOptions(7L, 5L)).thenReturn(new ProgramService.SwapOptions(5L, "Upper A",
                "Barbell Bench Press", List.of(new ProgramService.SwapOptions.Option(9L, "Dumbbell Bench Press"))));
        mockMvc.perform(get("/app/program/exercises/5/swap"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dumbbell Bench Press")))
                .andExpect(content().string(containsString("value=\"9\"")));
    }
}
