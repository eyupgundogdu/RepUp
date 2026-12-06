package com.repup.web;

import com.repup.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The logged-in area. The dashboard grows with later features. */
@Controller
public class AppController {

    private final UserService userService;

    public AppController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/app")
    public String dashboard(Authentication authentication, Model model) {
        model.addAttribute("user", userService.getByEmail(authentication.getName()));
        return "app/dashboard";
    }
}
