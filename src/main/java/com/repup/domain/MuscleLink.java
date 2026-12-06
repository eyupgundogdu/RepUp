package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** One row of exercise_muscle: a muscle the exercise trains, as primary or secondary. */
@Embeddable
public class MuscleLink {

    @ManyToOne(optional = false)
    @JoinColumn(name = "muscle_id")
    private Muscle muscle;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    protected MuscleLink() {
    }

    public MuscleLink(Muscle muscle, boolean primary) {
        this.muscle = muscle;
        this.primary = primary;
    }

    public Muscle getMuscle() { return muscle; }
    public boolean isPrimary() { return primary; }
}
