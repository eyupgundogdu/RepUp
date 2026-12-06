package com.repup.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** JSON body of POST /api/workouts/{id}/sets and PUT /api/sets/{id}. */
public record SetRequest(
        Long trainingExerciseId,
        @Min(1) @Max(20) Integer setNumber,
        @NotNull @DecimalMin("0") @DecimalMax("999.99") BigDecimal weightKg,
        @NotNull @Min(0) @Max(100) Integer reps) {
}
