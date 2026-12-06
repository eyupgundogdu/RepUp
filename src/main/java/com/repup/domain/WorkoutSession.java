package com.repup.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One workout: started from a programme day, finished when the user taps "Finish workout". */
@Entity
@Table(name = "workout_session")
public class WorkoutSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne
    @JoinColumn(name = "program_day_id")
    private ProgramDay programDay;

    @Column(name = "day_name")
    private String dayName;

    @Column(name = "started_at")
    private Instant startedAt = Instant.now();

    @Column(name = "finished_at")
    private Instant finishedAt;

    private String notes;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("setNumber")
    private List<WorkoutSet> sets = new ArrayList<>();

    protected WorkoutSession() {
    }

    public WorkoutSession(AppUser user, ProgramDay programDay) {
        this.user = user;
        this.programDay = programDay;
        this.dayName = programDay.getName();
    }

    public void finish(String notes) {
        this.finishedAt = Instant.now();
        this.notes = notes;
    }

    public boolean isFinished() { return finishedAt != null; }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public ProgramDay getProgramDay() { return programDay; }
    public String getDayName() { return dayName; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getNotes() { return notes; }
    public List<WorkoutSet> getSets() { return sets; }
}
