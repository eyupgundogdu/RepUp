package com.repup.dto;

import java.util.List;

/** Everything the custom programme editor page shows. */
public record ProgramEditorView(Long id, String name, boolean active, List<Day> days,
                                List<OptionGroup> exerciseOptions, MuscleMapView muscleMap) {

    public record Day(Long id, String name, List<Item> items) {
    }

    public record Item(Long id, String name, String muscles, int sets, int repMin, int repMax, int restSeconds) {
    }

    /** Exercises grouped by main muscle for the "add exercise" drop-down. */
    public record OptionGroup(String label, List<Option> options) {
    }

    public record Option(Long id, String name) {
    }
}
