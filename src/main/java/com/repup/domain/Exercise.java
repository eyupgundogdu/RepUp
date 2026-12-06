package com.repup.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** An exercise copied from wger. Pages read this table, never the wger API directly. */
@Entity
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wger_id", nullable = false, unique = true)
    private int wgerId;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    /** Already sanitised with jsoup, so templates may render it with th:utext. */
    @Column(name = "description_html")
    private String descriptionHtml;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private ExerciseCategory category;

    @Column(name = "image_url")
    private String imageUrl;

    /** False for exercises hidden by LibraryCurationService (low quality, cardio or duplicate). */
    private boolean listed = true;

    @Column(name = "duplicate_of_id")
    private Long duplicateOfId;

    @Column(name = "last_synced_at", nullable = false)
    private Instant lastSyncedAt = Instant.now();

    @ElementCollection
    @CollectionTable(name = "exercise_muscle", joinColumns = @JoinColumn(name = "exercise_id"))
    private List<MuscleLink> muscles = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "exercise_equipment",
            joinColumns = @JoinColumn(name = "exercise_id"),
            inverseJoinColumns = @JoinColumn(name = "equipment_id"))
    private Set<Equipment> equipment = new LinkedHashSet<>();

    protected Exercise() {
    }

    public Exercise(int wgerId) {
        this.wgerId = wgerId;
    }

    public void update(String name, String slug, String descriptionHtml, ExerciseCategory category, String imageUrl,
                       List<MuscleLink> muscles, Set<Equipment> equipment) {
        this.name = name;
        this.slug = slug;
        this.descriptionHtml = descriptionHtml;
        this.category = category;
        this.imageUrl = imageUrl;
        this.muscles.clear();
        this.muscles.addAll(muscles);
        this.equipment.clear();
        this.equipment.addAll(equipment);
        this.lastSyncedAt = Instant.now();
    }

    public List<Muscle> getPrimaryMuscles() {
        return muscles.stream().filter(MuscleLink::isPrimary).map(MuscleLink::getMuscle).toList();
    }

    public List<Muscle> getSecondaryMuscles() {
        return muscles.stream().filter(l -> !l.isPrimary()).map(MuscleLink::getMuscle).toList();
    }

    public Long getId() { return id; }
    public int getWgerId() { return wgerId; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getDescriptionHtml() { return descriptionHtml; }
    public ExerciseCategory getCategory() { return category; }
    public String getImageUrl() { return imageUrl; }
    public boolean isListed() { return listed; }
    public Long getDuplicateOfId() { return duplicateOfId; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public List<MuscleLink> getMuscles() { return muscles; }
    public Set<Equipment> getEquipment() { return equipment; }
}
