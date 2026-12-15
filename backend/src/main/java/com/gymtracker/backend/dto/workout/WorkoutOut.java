package com.gymtracker.backend.dto.workout;

import com.gymtracker.backend.model.Workout;

import java.time.OffsetDateTime;

public record WorkoutOut(Long id, OffsetDateTime startedAt, OffsetDateTime endedAt) {
    public static WorkoutOut from(Workout w){
        return new WorkoutOut(w.getId(),w.getStartedAt(),w.getEndedAt());
    }
}
