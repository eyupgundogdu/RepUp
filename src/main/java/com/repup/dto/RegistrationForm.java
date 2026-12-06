package com.repup.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What the registration form sends. Validated on the server with Bean Validation. */
public record RegistrationForm(
        @NotBlank(message = "Enter your email address")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Enter a display name")
        @Size(max = 60, message = "Use at most 60 characters")
        String displayName,

        @NotBlank(message = "Enter a password")
        @Size(min = 8, max = 72, message = "Use 8 to 72 characters")
        String password,

        String confirmPassword) {

    public static RegistrationForm empty() {
        return new RegistrationForm("", "", "", "");
    }

    @AssertTrue(message = "Passwords do not match")
    public boolean isPasswordConfirmed() {
        return password != null && password.equals(confirmPassword);
    }
}
