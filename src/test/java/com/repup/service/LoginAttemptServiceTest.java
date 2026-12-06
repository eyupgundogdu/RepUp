package com.repup.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptServiceTest {

    /** A clock the test can move forward. */
    private static class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-06T10:00:00Z");
        public ZoneOffset getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    private final TestClock clock = new TestClock();
    private final LoginAttemptService service = new LoginAttemptService(clock);

    @Test
    void blocksAfterFiveFailuresForFifteenMinutes() {
        for (int i = 0; i < 4; i++) service.loginFailed("sam@example.com");
        assertThat(service.isBlocked("sam@example.com")).isFalse();

        service.loginFailed("SAM@example.com"); // emails are compared case-insensitively
        assertThat(service.isBlocked("sam@example.com")).isTrue();
        assertThat(service.isBlocked("other@example.com")).isFalse();

        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertThat(service.isBlocked("sam@example.com")).isFalse();
    }

    @Test
    void successfulLoginResetsTheCounter() {
        for (int i = 0; i < 4; i++) service.loginFailed("sam@example.com");
        service.loginSucceeded("sam@example.com");
        service.loginFailed("sam@example.com");
        assertThat(service.isBlocked("sam@example.com")).isFalse();
    }

    @Test
    void failuresOutsideTheWindowStartANewCount() {
        for (int i = 0; i < 4; i++) service.loginFailed("sam@example.com");
        clock.now = clock.now.plus(Duration.ofMinutes(20));
        service.loginFailed("sam@example.com");
        assertThat(service.isBlocked("sam@example.com")).isFalse();
    }
}
