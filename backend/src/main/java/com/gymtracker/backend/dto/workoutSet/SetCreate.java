package com.gymtracker.backend.dto.workoutSet;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SetCreate(
        @NotNull @Positive Long exerciseId,
        @NotNull @Min(1) @Max(1000) Integer reps,
        @DecimalMin("0.0") @Digits(integer = 3, fraction = 2) BigDecimal weightKg
)
{}
