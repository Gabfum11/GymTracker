package com.gymtracker.backend.dto.user;
import jakarta.validation.constraints.*;
public record RefreshRequest(@NotBlank String refreshToken) {}