package com.gymtracker.backend.dto.workout;

import com.gymtracker.backend.dto.workoutSet.SetOut;

import java.util.List;

public record WorkoutSummary(Long id, Long durationMinutes, int totalSets, int totalExercise, List<ExerciseSummary> exercises) {
    public record ExerciseSummary(Long exerciseId, String name, List<SetOut>
    sets) {}
}
