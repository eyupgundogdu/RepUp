package com.repup.domain;

/** Training experience. Declared in order, so compareTo() means "less or more experienced". */
public enum Level {
    BEGINNER("Beginner", "Less than 6 months of regular training"),
    INTERMEDIATE("Intermediate", "6 months to 2 years"),
    ADVANCED("Advanced", "More than 2 years");

    private final String label;
    private final String hint;

    Level(String label, String hint) {
        this.label = label;
        this.hint = hint;
    }

    public String getLabel() { return label; }
    public String getHint() { return hint; }
}
