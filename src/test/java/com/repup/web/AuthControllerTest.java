package com.repup.web;

import com.repup.config.SecurityConfig;
import com.repup.dto.RegistrationForm;
import com.repup.service.EmailAlreadyUsedException;
import com.repup.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, AppController.class})
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private com.repup.service.WorkoutService workoutService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private com.repup.service.ProgramService programService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private com.repup.service.MuscleMapService muscleMaps;

    @Test
    void appPagesRequireLogin() throws Exception {
        mockMvc.perform(get("/app"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginPageIsPublicNoindexAndHasCsrfToken() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"robots\" content=\"noindex, nofollow\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    @WithMockUser("sam@example.com")
    void loggedInUserIsSentFromLoginToApp() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(redirectedUrl("/app"));
    }

    @Test
    void registrationRejectsInvalidInput() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", "not-an-email")
                        .param("displayName", "")
                        .param("password", "short")
                        .param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter a valid email address")))
                .andExpect(content().string(containsString("Use 8 to 72 characters")))
                .andExpect(content().string(containsString("Passwords do not match")));
        verify(userService, never()).register(any());
    }

    @Test
    void registrationShowsFriendlyMessageForDuplicateEmail() throws Exception {
        when(userService.register(any(RegistrationForm.class))).thenThrow(new EmailAlreadyUsedException());
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", "taken@example.com")
                        .param("displayName", "Sam")
                        .param("password", "longenough")
                        .param("confirmPassword", "longenough"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("An account with this email already exists")))
                .andExpect(content().string(containsString(">Log in instead</a>")));
    }

    @Test
    void oneTimeMessageIsShownOnceAsAPopUp() throws Exception {
        org.springframework.mock.web.MockHttpSession session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute("repup.toast", "You're logged in. Welcome back!");
        mockMvc.perform(get("/login").session(session))
                .andExpect(content().string(containsString("id=\"toast\" role=\"status\"")))
                .andExpect(content().string(containsString("You&#39;re logged in. Welcome back!")));
        mockMvc.perform(get("/login").session(session))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("id=\"toast\""))));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .param("email", "a@example.com")
                        .param("displayName", "Sam")
                        .param("password", "longenough")
                        .param("confirmPassword", "longenough"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser("sam@example.com")
    void logoutRequiresPostAndRedirectsHome() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(redirectedUrl("/?loggedOut"));
    }

    @Test
    void securityHeadersAreSent() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
    }

    @Test
    void fiveFailedLoginsBlockTheEmail() throws Exception {
        org.mockito.Mockito.when(userDetailsService.loadUserByUsername(org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new org.springframework.security.core.userdetails.UsernameNotFoundException("x"));
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/login").with(csrf()).param("email", "victim@example.com").param("password", "guess" + i))
                    .andExpect(redirectedUrl("/login?error"));
        }
        mockMvc.perform(post("/login").with(csrf()).param("email", "victim@example.com").param("password", "guess"))
                .andExpect(redirectedUrl("/login?locked"));
    }
}
