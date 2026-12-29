package com.gymtracker.backend.dto.exercise;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

//il limite di lunghezza evita di mandare a Groq testi enormi
public record ParseRequest(@NotBlank @Size(max = 200) String text) {}
