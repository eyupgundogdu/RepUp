package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.domain.AppUser;
import com.repup.dto.SetRequest;
import com.repup.service.NotFoundException;
import com.repup.service.UserService;
import com.repup.service.WorkoutService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkoutApiController.class)
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
@WithMockUser("sam@example.com")
class WorkoutApiControllerTest {

    @MockitoBean private UserDetailsService userDetailsService;
    @MockitoBean private UserService userService;
    @MockitoBean private WorkoutService workoutService;
    @Autowired private MockMvc mockMvc;

    private static final String BODY = "{\"trainingExerciseId\":3,\"setNumber\":1,\"weightKg\":60,\"reps\":10}";

    @BeforeEach
    void setUp() {
        AppUser sam = new AppUser("sam@example.com", "hash", "Sam");
        ReflectionTestUtils.setField(sam, "id", 7L);
        when(userService.getByEmail("sam@example.com")).thenReturn(sam);
    }

    @Test
    void savesASetForTheLoggedInUser() throws Exception {
        when(workoutService.saveSet(eq(7L), eq(5L), any())).thenReturn(42L);
        mockMvc.perform(post("/api/workouts/5/sets").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
        verify(workoutService).saveSet(7L, 5L, new SetRequest(3L, 1, new BigDecimal("60"), 10));
    }

    @Test
    void jsonRequestWithoutCsrfHeaderIsRejected() throws Exception {
        mockMvc.perform(post("/api/workouts/5/sets").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(workoutService);
    }

    @Test
    void someoneElsesWorkoutGives404() throws Exception {
        when(workoutService.saveSet(eq(7L), anyLong(), any())).thenThrow(new NotFoundException());
        mockMvc.perform(post("/api/workouts/999/sets").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidRepsGive400() throws Exception {
        mockMvc.perform(post("/api/workouts/5/sets").with(csrf().asHeader()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainingExerciseId\":3,\"setNumber\":1,\"weightKg\":60,\"reps\":500}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void finishedWorkoutCannotBeChanged() throws Exception {
        when(workoutService.saveSet(eq(7L), eq(5L), any())).thenThrow(new IllegalStateException("This workout is already finished"));
        mockMvc.perform(post("/api/workouts/5/sets").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }
}
