package com.repup.web;

import com.repup.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Adds values every page layout needs to the model: the canonical URL, whether search engines
 * may index the page, and whether someone is logged in (for the header links).
 * It also registers {@link AppProperties}, so controller tests ({@code @WebMvcTest}) get it too.
 */
@ControllerAdvice
@EnableConfigurationProperties(AppProperties.class)
public class SeoModelAdvice {

    private final AppProperties appProperties;

    public SeoModelAdvice(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @ModelAttribute("baseUrl")
    public String baseUrl() {
        return appProperties.baseUrl();
    }

    /** Base URL plus the request path; query parameters are dropped on purpose. */
    @ModelAttribute("canonicalUrl")
    public String canonicalUrl(HttpServletRequest request) {
        return appProperties.baseUrl() + request.getRequestURI();
    }

    /** Private, form and error pages are kept out of search results (SPEC §11). */
    @ModelAttribute("noindex")
    public boolean noindex(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/app") || path.startsWith("/admin") || path.equals("/login") || path.equals("/register") || path.equals("/error");
    }

    @ModelAttribute("loggedIn")
    public boolean loggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
