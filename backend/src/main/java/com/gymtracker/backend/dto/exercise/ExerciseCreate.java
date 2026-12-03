package com.gymtracker.backend.dto.exercise;

import jakarta.validation.constraints.*;

public record ExerciseCreate(
    @NotBlank@Size(max=100) String name, //Il campo non può essere vuoto
    Boolean isWeighted) {}

