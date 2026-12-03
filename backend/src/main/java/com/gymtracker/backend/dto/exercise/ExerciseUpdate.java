package com.gymtracker.backend.dto.exercise;
import jakarta.validation.constraints.*;
public record ExerciseUpdate(@NotBlank@Size(max=100) String name) {
}