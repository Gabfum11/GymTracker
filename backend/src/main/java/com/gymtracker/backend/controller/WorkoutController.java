package com.gymtracker.backend.controller;

import com.gymtracker.backend.dto.exercise.ParseProposal;
import com.gymtracker.backend.dto.exercise.ParseRequest;
import com.gymtracker.backend.dto.workout.WorkoutDetail;
import com.gymtracker.backend.dto.workout.WorkoutOut;
import com.gymtracker.backend.dto.workout.WorkoutSummary;
import com.gymtracker.backend.dto.workoutSet.SetCreate;
import com.gymtracker.backend.dto.workoutSet.SetOut;
import com.gymtracker.backend.dto.workoutSet.UpdateSet;
import com.gymtracker.backend.service.WorkoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/workouts")
public class WorkoutController {
    private final WorkoutService service;

    public WorkoutController(WorkoutService service) {
        this.service = service;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutOut create(@AuthenticationPrincipal Jwt jwt)
    {return service.create(Long.valueOf(jwt.getSubject()));}
    @PatchMapping("/{id}/finish")
    public WorkoutOut finish(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.finish(id, Long.valueOf(jwt.getSubject()));
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, Long.valueOf(jwt.getSubject()));
    }
    @PostMapping("/{id}/sets")
    @ResponseStatus(HttpStatus.CREATED)
    public SetOut addSet(@PathVariable Long id, @Valid @RequestBody SetCreate data, @AuthenticationPrincipal Jwt jwt) {
        return service.addSet(id, Long.valueOf(jwt.getSubject()), data);
    }
    @PatchMapping("/{id}/sets/{setId}")
    public SetOut modifySet(@PathVariable Long id, @PathVariable Long setId, @Valid @RequestBody UpdateSet data, @AuthenticationPrincipal Jwt jwt) {
        return service.modifySet(id,Long.valueOf(jwt.getSubject()),setId,data);
    }
    @DeleteMapping("/{id}/sets/{setId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSet(@PathVariable Long id, @PathVariable Long setId, @AuthenticationPrincipal Jwt jwt) {
         service.deleteSet(id, Long.valueOf(jwt.getSubject()), setId);
    }
    @GetMapping
    public List<WorkoutOut> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(Long.valueOf(jwt.getSubject()));
    }
    @GetMapping("/{id}")
    public WorkoutDetail get(@PathVariable Long id,
                             @AuthenticationPrincipal Jwt jwt) {
        return service.getWorkoutDetail(id, Long.valueOf(jwt.getSubject()));
    }
    @GetMapping("/{id}/summary")
    public WorkoutSummary summary(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.getSummary(id, Long.valueOf(jwt.getSubject()));
    }
    @PostMapping("/{id}/parse")
    public ParseProposal parse(@PathVariable Long id, @Valid @RequestBody ParseRequest data, @AuthenticationPrincipal Jwt jwt) {
        return service.parse(id, Long.valueOf(jwt.getSubject()), data.text());
    }


}
