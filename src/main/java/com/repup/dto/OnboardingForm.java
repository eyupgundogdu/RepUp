package com.repup.dto;

import com.repup.domain.EquipmentAccess;
import com.repup.domain.Goal;
import com.repup.domain.Level;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** The four onboarding questions (FR-7). Spring converts "MUSCLE" etc. to the enums. */
public record OnboardingForm(
        @NotNull(message = "Choose your goal") Goal goal,
        @NotNull(message = "Choose your experience level") Level level,
        @NotNull(message = "Choose how many days you can train")
        @Min(value = 2, message = "Choose between 2 and 6 days") @Max(value = 6, message = "Choose between 2 and 6 days")
        Integer daysPerWeek,
        @NotNull(message = "Choose where you train") EquipmentAccess equipmentAccess) {

    public static OnboardingForm empty() {
        return new OnboardingForm(null, null, null, null);
    }
}
