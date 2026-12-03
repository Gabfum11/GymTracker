package com.gymtracker.backend.dto.exercise;
import java.time.OffsetDateTime;
import com.gymtracker.backend.model.Exercise;

public record ExerciseOut(Long id, String name, boolean isWeighted, OffsetDateTime createdAt) {
    public static ExerciseOut from(Exercise e){ //from è un convenzione per dire : crea un ExerciseOut a partire da un Exercise
    return new ExerciseOut(e.getId(), e.getName(), e.isWeighted(), e.getCreatedAt());
    }
    //Exercise out è collegata a ciò che si manda al client
    //il repository resituisce un exercise, ma il controller deve rispondere con un exerciseOut
    //from prende un Exercise, crea un ExerciseOut nuovo con gli stessi dati e lo restituice
}

/*
Restituire un out invece di un entità funziona, ma:
-Con out il client riceve solo i campi nel dto: senza si manderebbe la password criptata
 */
