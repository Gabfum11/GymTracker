package com.gymtracker.backend.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name="sets")
public class WorkoutSet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="workout_id")
    private Workout workout;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="exercise_id")
    private Exercise exercise;
    private int position;
    private int reps;
    private BigDecimal weightKg;
    private OffsetDateTime createdAt;
    protected WorkoutSet() {}
    public WorkoutSet(Workout workout, Exercise exercise, int position, int reps, BigDecimal weightKg, OffsetDateTime createdAt) {
        this.workout = workout;
        this.exercise = exercise;
        this.position = position;
        this.reps = reps;
        this.weightKg = weightKg;
        this.createdAt = createdAt;
    }
    public Long getId() {
        return id;
    }

    public Exercise getExercise() {
        return exercise;
    }

    public int getPosition() {
        return position;
    }

    public int getReps() {
        return reps;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public void setReps(int reps) {
        this.reps = reps;
    }

    public void setWeightKg(BigDecimal weightKg) {
        this.weightKg = weightKg;
    }
}
