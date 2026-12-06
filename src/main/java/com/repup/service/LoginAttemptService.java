package com.repup.service;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing (SPEC §12): after 5 failed logins for the same email within
 * 15 minutes, that email is blocked for 15 minutes. Kept in memory, which is enough for one server.
 */
@Service
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int failures, Instant firstFailure, Instant lockedUntil) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String email) {
        Attempts a = attempts.get(UserService.normaliseEmail(email));
        return a != null && a.lockedUntil() != null && clock.instant().isBefore(a.lockedUntil());
    }

    public void loginFailed(String email) {
        Instant now = clock.instant();
        attempts.compute(UserService.normaliseEmail(email), (key, a) -> {
            if (a == null || now.isAfter(a.firstFailure().plus(WINDOW))) {
                return new Attempts(1, now, null); // start a new 15-minute window
            }
            int failures = a.failures() + 1;
            return new Attempts(failures, a.firstFailure(), failures >= MAX_FAILURES ? now.plus(WINDOW) : a.lockedUntil());
        });
        if (attempts.size() > 10_000) { // never let the map grow without limit
            attempts.entrySet().removeIf(e -> now.isAfter(e.getValue().firstFailure().plus(WINDOW.multipliedBy(2))));
        }
    }

    public void loginSucceeded(String email) {
        attempts.remove(UserService.normaliseEmail(email));
    }
}
