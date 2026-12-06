package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.domain.AppUser;
import com.repup.dto.RestForm;
import com.repup.service.ProgramService;
import com.repup.service.UserService;
import com.repup.service.wger.WgerSyncService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({SettingsController.class, AdminController.class})
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
class SettingsAndAdminControllerTest {

    @MockitoBean private UserDetailsService userDetailsService;
    @MockitoBean private UserService userService;
    @MockitoBean private ProgramService programService;
    @MockitoBean private WgerSyncService wgerSyncService;
    @Autowired private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AppUser sam = new AppUser("sam@example.com", "hash", "Sam");
        ReflectionTestUtils.setField(sam, "id", 7L);
        when(userService.getByEmail("sam@example.com")).thenReturn(sam);
        when(userService.theme(7L)).thenReturn("SYSTEM");
        when(programService.restTimes(7L)).thenReturn(new RestForm(120, null));
    }

    @Test
    @WithMockUser("sam@example.com")
    void settingsShowsTheRestTimerChoices() throws Exception {
        mockMvc.perform(get("/app/settings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rest timer")))
                .andExpect(content().string(containsString("selected=\"selected\">2 min</option>")))
                .andExpect(content().string(containsString("<option value=\"90\">1 min 30 s</option>")));
    }

    @Test
    @WithMockUser("sam@example.com")
    void savingRestTimesUpdatesTheProgramme() throws Exception {
        mockMvc.perform(post("/app/settings/rest").with(csrf())
                        .param("compoundSeconds", "180").param("isolationSeconds", ""))
                .andExpect(redirectedUrl("/app/settings"));
        verify(programService).updateRestTimes(eq(7L), eq(new RestForm(180, null)));
    }

    @Test
    @WithMockUser("sam@example.com")
    void restTimesOutsideTheChoicesAreRejected() throws Exception {
        mockMvc.perform(post("/app/settings/rest").with(csrf()).param("compoundSeconds", "5"))
                .andExpect(status().isBadRequest());
        verify(programService, never()).updateRestTimes(any(), any());
    }

    @Test
    @WithMockUser(username = "sam@example.com", roles = "USER")
    void normalUsersCannotOpenTheAdminPage() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/wger-sync").with(csrf())).andExpect(status().isForbidden());
        verify(wgerSyncService, never()).syncInBackground();
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminCanStartTheWgerSync() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(content().string(containsString("No sync has finished yet.")));
        mockMvc.perform(post("/admin/wger-sync").with(csrf())).andExpect(redirectedUrl("/admin"));
        verify(wgerSyncService).syncInBackground();
    }
}
