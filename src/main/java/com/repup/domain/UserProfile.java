package com.repup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** Onboarding answers and preferences; one row per user, created on first onboarding. */
@Entity
@Table(name = "user_profile")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Enumerated(EnumType.STRING)
    private Goal goal;

    @Enumerated(EnumType.STRING)
    private Level level;

    @Column(name = "days_per_week")
    private Short daysPerWeek;

    @Enumerated(EnumType.STRING)
    @Column(name = "equipment_access")
    private EquipmentAccess equipmentAccess;

    @Column(nullable = false)
    private String theme = "SYSTEM";

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted;

    protected UserProfile() {
    }

    public UserProfile(AppUser user) {
        this.user = user;
    }

    public void completeOnboarding(Goal goal, Level level, int daysPerWeek, EquipmentAccess access) {
        this.goal = goal;
        this.level = level;
        this.daysPerWeek = (short) daysPerWeek;
        this.equipmentAccess = access;
        this.onboardingCompleted = true;
    }

    public void setTheme(String theme) { this.theme = theme; }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public Goal getGoal() { return goal; }
    public Level getLevel() { return level; }
    public Integer getDaysPerWeek() { return daysPerWeek == null ? null : daysPerWeek.intValue(); }
    public EquipmentAccess getEquipmentAccess() { return equipmentAccess; }
    public String getTheme() { return theme; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
}
