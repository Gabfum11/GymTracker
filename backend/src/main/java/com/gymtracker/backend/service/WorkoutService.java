package com.gymtracker.backend.service;

import com.gymtracker.backend.dto.exercise.ExerciseOut;
import com.gymtracker.backend.dto.exercise.ParseProposal;
import com.gymtracker.backend.dto.exercise.ParsedExercise;
import com.gymtracker.backend.dto.workout.WorkoutDetail;
import com.gymtracker.backend.dto.workout.WorkoutOut;
import com.gymtracker.backend.dto.workout.WorkoutSummary;
import com.gymtracker.backend.dto.workoutSet.SetCreate;
import com.gymtracker.backend.dto.workoutSet.SetOut;
import com.gymtracker.backend.dto.workoutSet.UpdateSet;
import com.gymtracker.backend.model.Exercise;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.model.Workout;
import com.gymtracker.backend.model.WorkoutSet;
import com.gymtracker.backend.repository.ExerciseRepository;
import com.gymtracker.backend.repository.SetRepository;
import com.gymtracker.backend.repository.UserRepository;
import com.gymtracker.backend.repository.WorkoutRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class WorkoutService {
    private final WorkoutRepository workoutRepository;
    private final SetRepository setRepository;
    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseParserService exerciseParserService;

    public WorkoutService(ExerciseParserService exerciseParserService,WorkoutRepository workoutRepository, SetRepository setRepository, UserRepository userRepository, ExerciseRepository exerciseRepository) {
        this.workoutRepository = workoutRepository;
        this.setRepository = setRepository;
        this.userRepository = userRepository;
        this.exerciseRepository=exerciseRepository;
        this.exerciseParserService=exerciseParserService;
    }

    public WorkoutOut create(Long userId) {
        User user = userRepository.getReferenceById(userId);
        Workout workout = new Workout(OffsetDateTime.now(), null,
                user);
        Workout saved = workoutRepository.save(workout);
        return WorkoutOut.from(saved);
    }
    @Transactional
    public WorkoutOut finish(Long id,Long userId) {
        Workout existingWorkout =workoutRepository.findByIdAndUserId(id, userId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workout not found"));
        if(existingWorkout.getEndedAt()!=null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Workout already finished");
        }
        existingWorkout.setEndedAt(OffsetDateTime.now());
        return WorkoutOut.from(existingWorkout);
    }
    public void delete(Long id, Long userId) {
        Workout existingWorkout =workoutRepository.findByIdAndUserId(id, userId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workout not found"));
        workoutRepository.delete(existingWorkout);
    }

    public SetOut addSet(Long workoutId, Long userId,SetCreate data){
        Workout existingWorkout =workoutRepository.findByIdAndUserId(workoutId, userId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workout not found"));
        Exercise existingExercise=exerciseRepository.findById(data.exerciseId())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
        if(existingExercise.isWeighted() && data.weightKg()==null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Weight required");
        }
        int positon =setRepository.findMaxPosition(workoutId)+1;
        WorkoutSet saved=setRepository.save((new WorkoutSet(existingWorkout,existingExercise,positon,data.reps(),data.weightKg(),OffsetDateTime.now())));
        return SetOut.from(saved);
    }

    @Transactional
    public SetOut modifySet(Long workoutId, Long userId, Long setId, UpdateSet data) {
        WorkoutSet existingSet = setRepository.findByIdAndWorkoutIdAndWorkoutUserId(setId, workoutId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Set not found"));
        if (data.weightKg() != null) existingSet.setWeightKg(data.weightKg());
        if (data.reps() != null) existingSet.setReps(data.reps());
        return SetOut.from(existingSet);
    }

    public List<WorkoutOut> list(Long userId) {
        return workoutRepository.findByUserIdOrderByStartedAtDesc(userId).stream().map(WorkoutOut::from).toList();
    }

    public WorkoutDetail getWorkoutDetail(Long workoutId, Long userId) {
        Workout existingWorkout=workoutRepository.findByIdAndUserId(workoutId,userId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workout not found"));
        List<WorkoutSet> sets=setRepository.findByWorkoutIdOrderByPosition(workoutId);
        return WorkoutDetail.from(existingWorkout,sets);

    }
    public void deleteSet(Long workoutId, Long userId, Long setId) {
        WorkoutSet existingSet = setRepository.findByIdAndWorkoutIdAndWorkoutUserId(setId, workoutId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Set not found"));
        setRepository.delete(existingSet);
    }
    public ParseProposal parse(Long workoutId,Long userId,String text) {
        ParsedExercise parsedExercise;
        workoutRepository.findByIdAndUserId(workoutId,userId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workout not found"));
        try{
             parsedExercise=exerciseParserService.parse(text);
        }catch (RestClientException | JacksonException e) {
            /*
            Restclientexception->groq irraggiungibile, chiave sbagliata o limiti superati
            JacksonException->il modello ha restituito un JSOn che non corrisponde a parsedExcercise
             */
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Model not avaible,try again");
        }
        String name = parsedExercise.esercizioInInglese();
        ExerciseOut exercise = name == null ? null :
                exerciseRepository.findMostSimilar(name)
                        .map(e -> ExerciseOut.from(e))
                        .orElse(null);
        //se il modello non ha restituito il campo serie, la lista è null, quindi usiamo list.of cioè una lista vuota
        //altrimenti assegnamo a set
        List<ParsedExercise.Serie> sets = parsedExercise.serie() == null ? List.of() :
                parsedExercise.serie().stream().filter(s -> s.reps() != null).toList();

        if (exercise == null && sets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message not understood");
        }
        return new ParseProposal(exercise,sets);
    }
    @Transactional(readOnly = true)
    public WorkoutSummary getSummary(Long workoutId, Long userId){
        Workout existingWorkout = workoutRepository.findByIdAndUserId(workoutId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workout not found"));
        List<WorkoutSet> sets = setRepository.findByWorkoutIdOrderByPosition(workoutId);
        List<WorkoutSummary.ExerciseSummary> exercises=sets.stream()
                .collect(Collectors.groupingBy(s->s.getExercise().getId(),()-> new LinkedHashMap<Long,List<WorkoutSet>>(),Collectors.toList()))
                .values().stream()
                .map(group->new WorkoutSummary.ExerciseSummary(
                        group.get(0).getExercise().getId(),
                        group.get(0).getExercise().getName(),
                        group.stream().map(ws->SetOut.from(ws)).toList()
                )).toList();
        Long duration=existingWorkout.getEndedAt()==null ? null:
                Duration.between(existingWorkout.getStartedAt(),existingWorkout.getEndedAt()).toMinutes();
        return new WorkoutSummary(existingWorkout.getId(),duration,sets.size(),exercises.size(),exercises);
    }
}
