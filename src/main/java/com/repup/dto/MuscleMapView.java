package com.repup.dto;

import java.util.List;

/** What the body diagram fragment needs: one entry per muscle group with its colour level. */
public record MuscleMapView(List<Entry> entries) {

    public enum Level {
        NONE("Not trained"), LOW("Low"), GOOD("Good"), HIGH("Very high"), PRIMARY("Main muscle"), SECONDARY("Helping muscle");

        private final String label;

        Level(String label) { this.label = label; }

        public String getLabel() { return label; }

        /** CSS class used by the SVG (mm-none, mm-low, ...). */
        public String getCss() { return "mm-" + name().toLowerCase(); }
    }

    public record Entry(String code, String label, double sets, Level level) {
        /** "12" or "7.5": half sets come from secondary muscles. */
        public String setsText() {
            return sets == Math.floor(sets) ? String.valueOf((long) sets) : String.valueOf(sets);
        }
    }

    private Entry entry(String code) {
        return entries.stream().filter(e -> e.code().equals(code)).findFirst().orElseThrow();
    }

    public String css(String code) { return entry(code).level().getCss(); }

    /** Tooltip text for one region, e.g. "Chest: 12 sets – Good". */
    public String title(String code) {
        Entry e = entry(code);
        if (isHighlight()) {
            return e.level() == Level.NONE ? e.label() : e.label() + " – " + e.level().getLabel();
        }
        return e.label() + ": " + e.setsText() + " sets – " + e.level().getLabel();
    }

    /** True for an exercise diagram (primary/secondary), false for a weekly heatmap. */
    public boolean isHighlight() {
        return entries.stream().anyMatch(e -> e.level() == Level.PRIMARY || e.level() == Level.SECONDARY);
    }

    /** Muscles trained a little (under 10 sets), for the hint under the heatmap. */
    public List<String> lowMuscles() {
        return entries.stream().filter(e -> e.level() == Level.LOW).map(Entry::label).toList();
    }

    public List<String> highMuscles() {
        return entries.stream().filter(e -> e.level() == Level.HIGH).map(Entry::label).toList();
    }
}
