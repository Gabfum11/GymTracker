package com.gymtracker.backend.service;

import com.gymtracker.backend.dto.exercise.ExerciseCreate;
import com.gymtracker.backend.dto.exercise.ExerciseOut;
import com.gymtracker.backend.dto.exercise.ExerciseUpdate;
import com.gymtracker.backend.repository.ExerciseRepository;
import org.springframework.http.HttpStatus;
import com.gymtracker.backend.model.Exercise;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
@Service
public class ExerciseService {
    private final ExerciseRepository exerciseRepository; //final vuol dire che una volta assegnato, il campo non può più cambiare

    public ExerciseService(ExerciseRepository exerciseRepository) { //dependency injection
        this.exerciseRepository = exerciseRepository;
    }

    public ExerciseOut create(ExerciseCreate data) {
        if (exerciseRepository.existsByName(data.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exercise already exists");
        }
        // 2. se isWeighted non è arrivato (null), usa true
        boolean isWeighted = data.isWeighted() != null ? data.isWeighted() : true;

        // 3. crea l'Entity e salvala
        Exercise exercise = new Exercise(data.name(), isWeighted);
        Exercise saved = exerciseRepository.save(exercise);

        // 4. trasforma l'Entity nel DTO di risposta
        return ExerciseOut.from(saved);
    }

    public ExerciseOut update(Long id, ExerciseUpdate data) {
        Exercise exercise = exerciseRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
        //findbyId restituisce un Optional<Exercise>
        if (exerciseRepository.existsByNameAndIdNot(data.name(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exercise already exists");
        }
        exercise.setName(data.name());
        Exercise saved =exerciseRepository.save(exercise);
        return ExerciseOut.from(saved);
    }
    /*
    risultato.orElseThrow(...)   // c'è? dammelo. Non c'è? lancia un errore
            risultato.isPresent()        // true o false
            risultato.orElse(altro)      // c'è? dammelo. Non c'è? usa "altro"
     */

    public List<ExerciseOut> list() {
        return exerciseRepository.findAllByOrderByNameAsc().stream().map(e->ExerciseOut.from(e)).toList();
        //.stream() -> trasforma la lista in un flusso di elementi su cui fare operazioni in sequenza
        //.map(ExerciseOut::from) ->applica from a ogni esercizio. ExerciseOut::from è un modo corto per scrivere la lambda e->ExerciseOut.from(e)
        //si fa questo map perchè il repository restituisce una List<Exercise>, mentre il service deve restituire una List<ExerciseOut
        //.toList() ->raccoglie i risultati in una nuova lista
        //
    }
    public List<ExerciseOut> search(String q) {
        return exerciseRepository.findMostSimilar(q).stream().map(e->ExerciseOut.from(e)).toList();
    }
}
