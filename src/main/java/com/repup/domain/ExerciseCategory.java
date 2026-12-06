package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A wger category such as "Arms" or "Legs". */
@Entity
@Table(name = "exercise_category")
public class ExerciseCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wger_id", nullable = false, unique = true)
    private int wgerId;

    @Column(nullable = false)
    private String name;

    protected ExerciseCategory() {
    }

    public ExerciseCategory(int wgerId) {
        this.wgerId = wgerId;
    }

    public void setName(String name) { this.name = name; }

    public Long getId() { return id; }
    public int getWgerId() { return wgerId; }
    public String getName() { return name; }
}
