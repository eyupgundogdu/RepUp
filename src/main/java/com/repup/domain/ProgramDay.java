package com.repup.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/** One training day of a programme, e.g. "Upper A". */
@Entity
@Table(name = "program_day")
public class ProgramDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "program_id")
    private Program program;

    @Column(name = "day_index")
    private short dayIndex;

    private String name;

    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ProgramExercise> exercises = new ArrayList<>();

    protected ProgramDay() {
    }

    ProgramDay(Program program, int dayIndex, String name) {
        this.program = program;
        this.dayIndex = (short) dayIndex;
        this.name = name;
    }

    public void addExercise(TrainingExercise exercise, int sets, int repMin, int repMax, int restSeconds) {
        int next = exercises.stream().mapToInt(ProgramExercise::getPosition).max().orElse(0) + 1;
        exercises.add(new ProgramExercise(this, exercise, next, sets, repMin, repMax, restSeconds));
    }

    public void removeExercise(ProgramExercise exercise) { exercises.remove(exercise); }

    public void rename(String name) { this.name = name; }

    public Long getId() { return id; }
    public Program getProgram() { return program; }
    public int getDayIndex() { return dayIndex; }
    public String getName() { return name; }
    public List<ProgramExercise> getExercises() { return exercises; }
}
