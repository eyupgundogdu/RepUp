package com.repup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Settings: display name and theme. */
public record ProfileForm(
        @NotBlank(message = "Enter a display name") @Size(max = 60, message = "Use at most 60 characters") String displayName,
        @Pattern(regexp = "SYSTEM|LIGHT|DARK", message = "Choose a theme") String theme) {
}
