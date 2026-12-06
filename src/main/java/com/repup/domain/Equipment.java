package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A piece of equipment from wger, e.g. "Dumbbell". */
@Entity
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wger_id", nullable = false, unique = true)
    private int wgerId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String slug;

    protected Equipment() {
    }

    public Equipment(int wgerId) {
        this.wgerId = wgerId;
    }

    public void update(String name, String slug) {
        this.name = name;
        this.slug = slug;
    }

    public Long getId() { return id; }
    public int getWgerId() { return wgerId; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
}
