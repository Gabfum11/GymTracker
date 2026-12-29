package com.gymtracker.backend.dto.exercise;

import java.util.List;

public record ParsedExercise(String esercizioInInglese, List<Serie> serie) {
    public record Serie(Double weightKg,Integer reps){} //con integer, se il modello non mette le ripetizione gli assegna null(con int 0)
}
