package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One exercise on a programme day with its target: sets × rep range and rest time. */
@Entity
@Table(name = "program_exercise")
public class ProgramExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "program_day_id")
    private ProgramDay day;

    @ManyToOne(optional = false)
    @JoinColumn(name = "training_exercise_id")
    private TrainingExercise exercise;

    private short position;
    private short sets;

    @Column(name = "rep_min")
    private short repMin;

    @Column(name = "rep_max")
    private short repMax;

    @Column(name = "rest_seconds")
    private short restSeconds;

    protected ProgramExercise() {
    }

    ProgramExercise(ProgramDay day, TrainingExercise exercise, int position, int sets, int repMin, int repMax,
                    int restSeconds) {
        this.day = day;
        this.exercise = exercise;
        this.position = (short) position;
        this.sets = (short) sets;
        this.repMin = (short) repMin;
        this.repMax = (short) repMax;
        this.restSeconds = (short) restSeconds;
    }

    /** Custom programme editor: change the target. */
    public void changeTarget(int sets, int repMin, int repMax, int restSeconds) {
        this.sets = (short) sets;
        this.repMin = (short) repMin;
        this.repMax = (short) repMax;
        this.restSeconds = (short) restSeconds;
    }

    /** FR-18: replace the exercise with another one of the same movement pattern. */
    public void swapExercise(TrainingExercise replacement) {
        if (replacement.getPattern() != exercise.getPattern()) {
            throw new IllegalArgumentException("A swap must keep the same movement pattern");
        }
        this.exercise = replacement;
    }

    public Long getId() { return id; }
    public ProgramDay getDay() { return day; }
    public TrainingExercise getExercise() { return exercise; }
    public int getPosition() { return position; }
    public int getSets() { return sets; }
    public int getRepMin() { return repMin; }
    public int getRepMax() { return repMax; }
    public int getRestSeconds() { return restSeconds; }

    public void changeRestSeconds(int seconds) { this.restSeconds = (short) seconds; }
}
