package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.WorkoutSet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SetRepository extends JpaRepository<WorkoutSet,Long> {
    List<WorkoutSet> findByWorkoutIdOrderByPosition(Long workoutId);
    @Query("select coalesce(max(s.position), 0) from WorkoutSet s where s.workout.id = :workoutId")
    int findMaxPosition(@Param("workoutId") Long workoutId);
    Optional<WorkoutSet> findByIdAndWorkoutIdAndWorkoutUserId(Long id, Long workoutId, Long userId);

}
