package com.repup.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** A user's weekly training programme. Only one is active; older ones are archived (FR-9). */
@Entity
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    private String name;

    @Column(name = "split_type")
    private String splitType;

    @Enumerated(EnumType.STRING)
    private Goal goal;

    @Enumerated(EnumType.STRING)
    private Level level;

    @Column(name = "days_per_week")
    private short daysPerWeek;

    private boolean active = true;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    @Column(name = "archived_at")
    private Instant archivedAt;

    @OneToMany(mappedBy = "program", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayIndex")
    private List<ProgramDay> days = new ArrayList<>();

    protected Program() {
    }

    public Program(AppUser user, String name, String splitType, Goal goal, Level level, int daysPerWeek) {
        this.user = user;
        this.name = name;
        this.splitType = splitType;
        this.goal = goal;
        this.level = level;
        this.daysPerWeek = (short) daysPerWeek;
    }

    public ProgramDay addDay(int dayIndex, String name) {
        ProgramDay day = new ProgramDay(this, dayIndex, name);
        days.add(day);
        return day;
    }

    public void archive() {
        this.active = false;
        this.archivedAt = Instant.now();
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public String getName() { return name; }
    public String getSplitType() { return splitType; }
    public Goal getGoal() { return goal; }
    public Level getLevel() { return level; }
    public int getDaysPerWeek() { return daysPerWeek; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getArchivedAt() { return archivedAt; }
    public List<ProgramDay> getDays() { return days; }
}
