package com.repup.web;

import com.repup.dto.RestForm;
import com.repup.service.ProgramService;

import com.repup.domain.AppUser;
import com.repup.dto.PasswordForm;
import com.repup.dto.ProfileForm;
import com.repup.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Settings (FR-17): name, theme, password, redo onboarding, delete account. */
@Controller
public class SettingsController {

    private final UserService userService;
    private final ProgramService programService;

    public SettingsController(UserService userService, ProgramService programService) {
        this.userService = userService;
        this.programService = programService;
    }

    /** Values shared by every render of the settings page. */
    private void addPageData(AppUser user, Model model) {
        model.addAttribute("restForm", programService.restTimes(user.getId()));
        model.addAttribute("restChoices", RestForm.CHOICES);
    }

    @GetMapping("/app/settings")
    public String settings(Authentication auth, Model model) {
        AppUser user = userService.getByEmail(auth.getName());
        model.addAttribute("profileForm", new ProfileForm(user.getDisplayName(), userService.theme(user.getId())));
        model.addAttribute("passwordForm", PasswordForm.empty());
        addPageData(user, model);
        return "app/settings";
    }

    @PostMapping("/app/settings/profile")
    public String saveProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                              Authentication auth, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("passwordForm", PasswordForm.empty());
            addPageData(userService.getByEmail(auth.getName()), model);
            return "app/settings";
        }
        userService.updateProfile(auth.getName(), form.displayName(), form.theme());
        redirect.addFlashAttribute("saved", "Your settings were saved.");
        redirect.addFlashAttribute("syncTheme", form.theme()); // theme.js copies it into localStorage
        return "redirect:/app/settings";
    }

    @PostMapping("/app/settings/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordForm form, BindingResult result,
                                 Authentication auth, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors() && !userService.changePassword(auth.getName(), form.currentPassword(), form.newPassword())) {
            result.rejectValue("currentPassword", "wrong", "Your current password is not correct");
        }
        if (result.hasErrors()) {
            AppUser user = userService.getByEmail(auth.getName());
            model.addAttribute("profileForm", new ProfileForm(user.getDisplayName(), userService.theme(user.getId())));
            addPageData(user, model);
            return "app/settings";
        }
        redirect.addFlashAttribute("saved", "Your password was changed.");
        return "redirect:/app/settings";
    }

    @PostMapping("/app/settings/rest")
    public String saveRestTimes(@ModelAttribute RestForm form, Authentication auth, RedirectAttributes redirect) {
        if (!form.isValid()) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        programService.updateRestTimes(userService.getByEmail(auth.getName()).getId(), form);
        redirect.addFlashAttribute("saved", "Your rest times were saved and applied to your programme.");
        return "redirect:/app/settings";
    }

    @PostMapping("/app/settings/delete")
    public String deleteAccount(@RequestParam String password, Authentication auth, HttpServletRequest request,
                                RedirectAttributes redirect) throws ServletException {
        if (!userService.deleteAccount(auth.getName(), password)) {
            redirect.addFlashAttribute("deleteError", "Your password is not correct, so the account was not deleted.");
            return "redirect:/app/settings#delete";
        }
        request.logout();
        return "redirect:/?deleted";
    }

    public record ThemeRequest(String theme) {
    }

    /** Called by theme.js when a logged-in user clicks the header theme toggle. */
    @PostMapping("/api/settings/theme")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveTheme(@RequestBody ThemeRequest body, Authentication auth) {
        if (body.theme() == null || !body.theme().matches("SYSTEM|LIGHT|DARK")) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        userService.updateTheme(auth.getName(), body.theme());
    }
}
