package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.dto.RegistrationForm;
import com.repup.domain.UserProfile;
import com.repup.repository.AppUserRepository;
import com.repup.repository.UserProfileRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Creating and looking up accounts. */
@Service
public class UserService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileRepository profiles;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder, UserProfileRepository profiles) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.profiles = profiles;
    }

    /** Emails are compared case-insensitively, so we always store and look them up lower-cased. */
    public static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public AppUser register(RegistrationForm form) {
        String email = normaliseEmail(form.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        String hash = passwordEncoder.encode(form.password());
        return users.save(new AppUser(email, hash, form.displayName().trim()));
    }

    @Transactional(readOnly = true)
    public AppUser getByEmail(String email) {
        return users.findByEmail(normaliseEmail(email))
                .orElseThrow(() -> new IllegalStateException("Logged-in user no longer exists"));
    }

    @Transactional(readOnly = true)
    public String theme(Long userId) {
        return profiles.findByUserId(userId).map(UserProfile::getTheme).orElse("SYSTEM");
    }

    /** Saves display name and theme (the theme is also kept in the browser's localStorage). */
    @Transactional
    public void updateProfile(String email, String displayName, String theme) {
        AppUser user = getByEmail(email);
        user.setDisplayName(displayName.strip());
        users.save(user);
        UserProfile profile = profiles.findByUserId(user.getId()).orElseGet(() -> new UserProfile(user));
        profile.setTheme(theme);
        profiles.save(profile);
    }

    @Transactional
    public void updateTheme(String email, String theme) {
        AppUser user = getByEmail(email);
        UserProfile profile = profiles.findByUserId(user.getId()).orElseGet(() -> new UserProfile(user));
        profile.setTheme(theme);
        profiles.save(profile);
    }

    /** Returns false if the current password is wrong. */
    @Transactional
    public boolean changePassword(String email, String currentPassword, String newPassword) {
        AppUser user = getByEmail(email);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        return true;
    }

    /** Deletes the account and, through ON DELETE CASCADE, all its programmes and workouts. */
    @Transactional
    public boolean deleteAccount(String email, String password) {
        AppUser user = getByEmail(email);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            return false;
        }
        users.delete(user);
        return true;
    }
}
