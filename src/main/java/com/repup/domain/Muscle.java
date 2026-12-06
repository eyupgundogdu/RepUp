package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A muscle group from wger, e.g. "Chest". The slug is used in filter URLs (?muscle=chest). */
@Entity
public class Muscle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wger_id", nullable = false, unique = true)
    private int wgerId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String slug;

    @Column(name = "is_front", nullable = false)
    private boolean front;

    protected Muscle() {
    }

    public Muscle(int wgerId) {
        this.wgerId = wgerId;
    }

    public void update(String name, String slug, boolean front) {
        this.name = name;
        this.slug = slug;
        this.front = front;
    }

    public Long getId() { return id; }
    public int getWgerId() { return wgerId; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public boolean isFront() { return front; }
}
