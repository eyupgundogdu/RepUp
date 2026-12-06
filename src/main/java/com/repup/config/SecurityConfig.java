package com.repup.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import java.time.Duration;

/**
 * Who may open which page, and how logging in works (SPEC §12).
 * Public pages are open to everyone; everything under /app and /api needs a login.
 */
@Configuration
public class SecurityConfig {

    /**
     * Content-Security-Policy: the browser may only load scripts, styles and fonts from our own site.
     * The one inline script (the no-flash theme script in layout.html) is allowed by its SHA-256 hash.
     * Exercise images are hotlinked from wger.de.
     */
    static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self' 'sha256-itl8bNhUz+0cvkem/Ed2RBsdLTZ1wlO1XpKFstUATYY='",
            "style-src 'self'",
            "img-src 'self' data: https://wger.de",
            "font-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            UserDetailsService userDetailsService,
                                            com.repup.service.LoginAttemptService loginAttempts,
                                            @Value("${app.remember-me-key}") String rememberMeKey) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/app/**", "/api/**").authenticated()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .successHandler(successHandler(loginAttempts))
                        .failureHandler((request, response, exception) -> {
                            loginAttempts.loginFailed(request.getParameter("email"));
                            response.sendRedirect(request.getContextPath() + "/login?error");
                        })
                        .permitAll())
                // Blocked emails are stopped before the password is even checked (login rate limit).
                .addFilterBefore((servletRequest, servletResponse, chain) -> {
                    var request = (jakarta.servlet.http.HttpServletRequest) servletRequest;
                    var response = (jakarta.servlet.http.HttpServletResponse) servletResponse;
                    if ("POST".equals(request.getMethod()) && (request.getContextPath() + "/login").equals(request.getRequestURI())
                            && loginAttempts.isBlocked(request.getParameter("email"))) {
                        response.sendRedirect(request.getContextPath() + "/login?locked");
                        return;
                    }
                    chain.doFilter(servletRequest, servletResponse);
                }, org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
                .logout(logout -> logout
                        .logoutUrl("/logout")          // POST only, with the CSRF token
                        .logoutSuccessUrl("/?loggedOut")
                        .deleteCookies("JSESSIONID", "remember-me"))
                .rememberMe(remember -> remember
                        .key(rememberMeKey)
                        .userDetailsService(userDetailsService)
                        .tokenValiditySeconds((int) Duration.ofDays(14).toSeconds()))
                // Spring Security already rotates the session id on login (session fixation protection)
                // and keeps CSRF protection on for every POST/PUT/DELETE.
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CSP))
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    /** After a good login: reset the failure counter and go to the page the user wanted (or /app). */
    private static org.springframework.security.web.authentication.AuthenticationSuccessHandler successHandler(
            com.repup.service.LoginAttemptService loginAttempts) {
        var target = new org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler();
        target.setDefaultTargetUrl("/app");
        return (request, response, authentication) -> {
            loginAttempts.loginSucceeded(authentication.getName());
            com.repup.web.Toasts.add(request, "You're logged in. Welcome back!");
            target.onAuthenticationSuccess(request, response, authentication);
        };
    }

    /** BCrypt by default, stored with an {bcrypt} prefix so the algorithm can be upgraded later. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
