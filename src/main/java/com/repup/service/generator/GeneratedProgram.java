package com.repup.service.generator;

import java.util.List;

/** The generator's result, before it is saved. */
public record GeneratedProgram(String name, String splitType, List<Day> days) {

    public record Day(String name, List<Slot> exercises) {
    }

    public record Slot(long catalogueId, String exerciseName, boolean compound, int sets, int repMin, int repMax,
                       int restSeconds) {
    }
}
