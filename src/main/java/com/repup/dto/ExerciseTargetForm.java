package com.repup.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Sets × rep range and rest for one exercise in the custom programme editor. */
public record ExerciseTargetForm(
        Long trainingExerciseId,
        @NotNull @Min(1) @Max(10) Integer sets,
        @NotNull @Min(1) @Max(50) Integer repMin,
        @NotNull @Min(1) @Max(50) Integer repMax,
        @NotNull @Min(30) @Max(600) Integer restSeconds) {

    @AssertTrue(message = "The lowest reps must not be higher than the highest reps")
    public boolean isRepRangeValid() {
        return repMin == null || repMax == null || repMin <= repMax;
    }
}
