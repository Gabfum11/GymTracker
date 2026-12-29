package com.gymtracker.backend.dto.exercise;

import java.util.List;

//proposta mostrata nella card: non viene salvato niente finché l'utente non conferma
public record ParseProposal(ExerciseOut exercise, List<ParsedExercise.Serie> sets) {}
