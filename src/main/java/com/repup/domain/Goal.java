package com.repup.domain;

/** What the user trains for. Decides rep ranges and rest times (SPEC §8). */
public enum Goal {
    STRENGTH("Get stronger"),
    MUSCLE("Build muscle");

    private final String label;

    Goal(String label) { this.label = label; }

    public String getLabel() { return label; }
}
