package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.dto.RegistrationForm;
import com.repup.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Creating and looking up accounts. */
@Service
public class UserService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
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
}
