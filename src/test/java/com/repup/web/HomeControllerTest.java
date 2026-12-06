package com.repup.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.repup.config.SecurityConfig;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(HomeController.class)
@Import({SecurityConfig.class, com.repup.service.LoginAttemptService.class})
@TestPropertySource(properties = {"app.base-url=https://repup.example", "app.remember-me-key=test"})
class HomeControllerTest {

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private com.repup.service.ExerciseService exerciseService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homePageRendersInsideSharedLayout() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("<title>RepUp – Personalised strength-training planner")))
                .andExpect(content().string(containsString("<meta name=\"description\" content=\"RepUp builds")))
                .andExpect(content().string(containsString("Train with a plan.")))
                .andExpect(content().string(containsString("Skip to content")))
                .andExpect(content().string(containsString("id=\"theme-toggle\"")));
    }

    @Test
    void homePageHasSeoElements() throws Exception {
        mockMvc.perform(get("/").queryParam("utm_source", "test"))
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://repup.example/\">")))
                .andExpect(content().string(not(containsString("utm_source"))))
                .andExpect(content().string(containsString("\"@type\": \"Organization\"")))
                // Thymeleaf escapes "/" as "\/" inside scripts, which is still valid JSON.
                .andExpect(content().string(containsString("\"url\": \"https:\\/\\/repup.example\"")))
                .andExpect(content().string(containsString("\"@type\":\"WebSite\"")))
                .andExpect(content().string(containsString("search_term_string")))
                .andExpect(content().string(containsString("<meta property=\"og:image\" content=\"https://repup.example/og-image.png\">")))
                .andExpect(content().string(containsString("<meta name=\"twitter:card\" content=\"summary_large_image\">")));
    }

    @Test
    void themeIsAppliedInHeadBeforeStylesheet() throws Exception {
        String html = mockMvc.perform(get("/")).andReturn().getResponse().getContentAsString();
        int themeScript = html.indexOf("localStorage.getItem('theme')");
        int stylesheet = html.indexOf("rel=\"stylesheet\"");
        org.assertj.core.api.Assertions.assertThat(themeScript).isPositive().isLessThan(stylesheet);
    }
}
