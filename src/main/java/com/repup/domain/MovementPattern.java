package com.repup.domain;

/** The kind of movement an exercise trains; programme templates are lists of these (SPEC §8). */
public enum MovementPattern {
    SQUAT, HINGE, LUNGE, HORIZONTAL_PUSH, VERTICAL_PUSH, HORIZONTAL_PULL, VERTICAL_PULL,
    CHEST_ISO, SHOULDER_ISO, BICEPS, TRICEPS, QUADS_ISO, HAMSTRINGS_ISO, CALVES, CORE
}
