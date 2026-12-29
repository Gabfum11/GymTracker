package com.gymtracker.backend.controller;

import com.gymtracker.backend.dto.exercise.ExerciseCreate;
import com.gymtracker.backend.dto.exercise.ExerciseOut;
import com.gymtracker.backend.dto.exercise.ExerciseUpdate;
import com.gymtracker.backend.service.ExerciseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/exercises")
public class ExerciseController {
    private final ExerciseService service;
    public  ExerciseController(ExerciseService service) {
        this.service=service;
    }
    @GetMapping
    public List<ExerciseOut> list() {
        return service.list();
    }
    @PostMapping
    public  ExerciseOut create(@Valid @RequestBody ExerciseCreate data) {
        return service.create(data);
    }
    @PatchMapping("/{id}")
    public ExerciseOut update(@PathVariable Long id, @Valid @RequestBody ExerciseUpdate data) {
        return service.update(id,data);
    }
    @GetMapping("/search")
    public List<ExerciseOut> search(@RequestParam String q){
        return service.search(q);
    }
}

/*
pathvariable -> il valore che arriva dall'URL
@requestBody ->il valore arriva dal corpo della richiesta, il JSON. Spring lo legge lo trasforma nel record: { "name": "Panca piana", "isWeighted": true }
valid ->controlla quell'oggetto con le regole scritte nel dto.
Se una regola non è rispettata, la richiesta si ferma con un errore 400 e il tuo metodo non viene eseguito
 */