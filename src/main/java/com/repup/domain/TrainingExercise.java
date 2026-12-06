package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One exercise of our curated catalogue (seeded in V3__programs.sql). The generator picks from these.
 * {@link #getLibraryExercise()} is the matching wger exercise, linked by name after a sync (may be null).
 */
@Entity
@Table(name = "training_exercise")
public class TrainingExercise {

    @Id
    private Long id;

    private String slug;
    private String name;

    @Enumerated(EnumType.STRING)
    private MovementPattern pattern;

    @Column(name = "is_compound")
    private boolean compound;

    @Column(name = "primary_muscles")
    private String primaryMuscles = "";

    @Column(name = "secondary_muscles")
    private String secondaryMuscles = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "min_level")
    private Level minLevel;

    @Column(name = "fits_full_gym")
    private boolean fitsFullGym;

    @Column(name = "fits_dumbbells")
    private boolean fitsDumbbells;

    @Column(name = "fits_bodyweight")
    private boolean fitsBodyweight;

    @Column(name = "load_increment_kg")
    private BigDecimal loadIncrementKg;

    @Column(name = "sort_order")
    private int sortOrder;

    @Column(name = "wger_names")
    private String wgerNames;

    @ManyToOne
    @JoinColumn(name = "exercise_id")
    private Exercise libraryExercise;

    protected TrainingExercise() {
    }

    public Set<EquipmentAccess> getEquipmentAccess() {
        Set<EquipmentAccess> set = EnumSet.noneOf(EquipmentAccess.class);
        if (fitsFullGym) set.add(EquipmentAccess.FULL_GYM);
        if (fitsDumbbells) set.add(EquipmentAccess.DUMBBELLS);
        if (fitsBodyweight) set.add(EquipmentAccess.BODYWEIGHT);
        return set;
    }

    public List<String> getWgerNameCandidates() {
        return Arrays.stream(wgerNames.split("\\|")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    public void linkLibraryExercise(Exercise exercise) { this.libraryExercise = exercise; }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public MovementPattern getPattern() { return pattern; }
    public boolean isCompound() { return compound; }
    public java.util.List<MuscleGroup> getPrimaryMuscles() { return MuscleGroup.parseList(primaryMuscles); }
    public java.util.List<MuscleGroup> getSecondaryMuscles() { return MuscleGroup.parseList(secondaryMuscles); }
    public Level getMinLevel() { return minLevel; }
    public BigDecimal getLoadIncrementKg() { return loadIncrementKg; }
    public int getSortOrder() { return sortOrder; }
    public Exercise getLibraryExercise() { return libraryExercise; }
}
