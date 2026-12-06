package com.repup.dto;

import java.util.List;

/** The weekly programme as the /app/program page shows it. */
public record ProgramView(Long id, String name, String goal, String level, String equipment, List<Day> days) {

    public record Day(Long id, String name, List<Item> exercises) {
    }

    /** librarySlug is null when the catalogue exercise is not linked to a wger page. */
    public record Item(Long programExerciseId, String name, String librarySlug, int sets, int repMin, int repMax, int restSeconds) {

        public String reps() {
            return repMin == repMax ? String.valueOf(repMin) : repMin + "–" + repMax;
        }

        public String rest() {
            return restSeconds % 60 == 0 ? (restSeconds / 60) + " min" : restSeconds + " s";
        }
    }
}
