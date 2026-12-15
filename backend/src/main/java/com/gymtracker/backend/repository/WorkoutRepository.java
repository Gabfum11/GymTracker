package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.Workout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutRepository extends JpaRepository<Workout,Long> {
    // per aprire e chiudere un workout
    Optional<Workout> findByIdAndUserId(Long id, Long userId);
    List<Workout> findByUserIdOrderByStartedAtDesc(Long userId);



}
