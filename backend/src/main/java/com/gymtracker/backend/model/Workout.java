package com.gymtracker.backend.model;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name="workouts")
public class Workout{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private OffsetDateTime startedAt;
    private OffsetDateTime endedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="user_id")
    private User user;
    protected Workout() {}
    public Workout(OffsetDateTime startedAt, OffsetDateTime endedAt, User user) {
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.user = user;
    }
    public Long getId() {
        return id;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public OffsetDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(OffsetDateTime endedAt) {
        this.endedAt = endedAt;
    }
}
