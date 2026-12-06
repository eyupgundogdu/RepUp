package com.repup.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Settings: change password. The current password is checked in the service. */
public record PasswordForm(
        @NotBlank(message = "Enter your current password") String currentPassword,
        @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String newPassword,
        String confirmPassword) {

    @AssertTrue(message = "The new passwords do not match")
    public boolean isPasswordConfirmed() {
        return newPassword != null && newPassword.equals(confirmPassword);
    }

    public static PasswordForm empty() {
        return new PasswordForm("", "", "");
    }
}
