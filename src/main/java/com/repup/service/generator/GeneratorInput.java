package com.repup.service.generator;

import com.repup.domain.EquipmentAccess;
import com.repup.domain.Goal;
import com.repup.domain.Level;

/** The four onboarding answers. */
public record GeneratorInput(Goal goal, Level level, int daysPerWeek, EquipmentAccess equipmentAccess) {

    public GeneratorInput {
        if (daysPerWeek < 2 || daysPerWeek > 6) {
            throw new IllegalArgumentException("daysPerWeek must be between 2 and 6");
        }
    }
}
