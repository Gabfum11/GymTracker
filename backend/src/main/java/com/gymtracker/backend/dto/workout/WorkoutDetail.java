package com.gymtracker.backend.dto.workout;

import com.gymtracker.backend.dto.workoutSet.SetOut;
import com.gymtracker.backend.model.Workout;
import com.gymtracker.backend.model.WorkoutSet;

import java.time.OffsetDateTime;
import java.util.List;

public record WorkoutDetail(Long id, OffsetDateTime startedAt,
                            OffsetDateTime endedAt, List<SetOut> sets) {
    public static WorkoutDetail from(Workout w, List<WorkoutSet>
            sets) {
        return new WorkoutDetail(w.getId(), w.getStartedAt(), w.getEndedAt(),
                sets.stream().map(s->SetOut.from(s)).toList());
    }
}
