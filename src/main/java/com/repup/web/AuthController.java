package com.repup.web;

import com.repup.dto.RegistrationForm;
import com.repup.service.EmailAlreadyUsedException;
import com.repup.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/** Login and registration pages. The login POST itself is handled by Spring Security. */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        return isLoggedIn(authentication) ? "redirect:/app" : "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication authentication, Model model) {
        if (isLoggedIn(authentication)) {
            return "redirect:/app";
        }
        model.addAttribute("form", RegistrationForm.empty());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult result,
                           HttpServletRequest request) throws ServletException {
        if (result.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.register(form);
        } catch (EmailAlreadyUsedException e) {
            result.rejectValue("email", "duplicate", "An account with this email already exists.");
            request.setAttribute("emailTaken", true); // the page then shows a "Log in instead" link
            return "auth/register";
        }
        // Log the new user straight in, through Spring Security (a new session id is issued).
        request.login(UserService.normaliseEmail(form.email()), form.password());
        Toasts.add(request, "Your account is ready. Welcome to RepUp!");
        return "redirect:/app";
    }

    private static boolean isLoggedIn(Authentication authentication) {
        return authentication != null && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
