package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/** One completed set: exercise, set number, weight and reps. */
@Entity
@Table(name = "workout_set")
public class WorkoutSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "session_id")
    private WorkoutSession session;

    @ManyToOne(optional = false)
    @JoinColumn(name = "training_exercise_id")
    private TrainingExercise exercise;

    @Column(name = "set_number")
    private short setNumber;

    @Column(name = "weight_kg")
    private BigDecimal weightKg;

    private short reps;

    @Column(name = "completed_at")
    private Instant completedAt = Instant.now();

    protected WorkoutSet() {
    }

    public WorkoutSet(WorkoutSession session, TrainingExercise exercise, int setNumber, BigDecimal weightKg, int reps) {
        this.session = session;
        this.exercise = exercise;
        this.setNumber = (short) setNumber;
        update(weightKg, reps);
    }

    public void update(BigDecimal weightKg, int reps) {
        this.weightKg = weightKg;
        this.reps = (short) reps;
        this.completedAt = Instant.now();
    }

    public Long getId() { return id; }
    public WorkoutSession getSession() { return session; }
    public TrainingExercise getExercise() { return exercise; }
    public int getSetNumber() { return setNumber; }
    public BigDecimal getWeightKg() { return weightKg; }
    public int getReps() { return reps; }
    public Instant getCompletedAt() { return completedAt; }
}
