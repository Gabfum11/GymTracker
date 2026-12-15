package com.gymtracker.backend.dto.workoutSet;

import com.gymtracker.backend.model.WorkoutSet;

import java.math.BigDecimal;

public record SetOut(Long id, Long exerciseId, int position, int reps, BigDecimal weightKg) {
    public static SetOut from(WorkoutSet ws){
        return new SetOut(ws.getId(), ws.getExercise().getId(), ws.getPosition(), ws.getReps(), ws.getWeightKg());
    }
}
