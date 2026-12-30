package com.gymtracker.backend;

import com.gymtracker.backend.dto.exercise.ParsedExercise;
import com.gymtracker.backend.model.Exercise;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.ExerciseRepository;
import com.gymtracker.backend.repository.UserRepository;
import com.gymtracker.backend.service.ExerciseParserService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;
import java.util.List;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class WorkoutControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired ExerciseRepository exerciseRepository;
    @Autowired PasswordEncoder encoder;
    @Autowired UserRepository userRepository;
    @MockitoBean ExerciseParserService exerciseParserService;
    private String token;
    private Long squatId;

    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();
        exerciseRepository.deleteAll();
        squatId = exerciseRepository.save(new Exercise("Squat", true)).getId();
        makeUser("test@gmail.com", "test", "password123", true);
        token = loginAndGetToken("test@gmail.com", "password123");
    }

    private User makeUser(String email, String username, String password, boolean verified) {
        User user = new User(email, username, encoder.encode(password), "it");
        user.setVerified(verified);
        return userRepository.save(user);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" +
                                password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
    private Long createWorkoutandGetId(String token) throws Exception{
        String body=mockMvc.perform(post("/workouts")
                        .header("Authorization", "Bearer "+ token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
    private Long createSetandGetId(Long workoutId,String token) throws Exception{
        String body=mockMvc.perform(post("/workouts/"+workoutId+"/sets")
                .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+squatId+", \"reps\":10,\"weightKg\":12.5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void workout_ok() throws Exception{
        mockMvc.perform(post("/workouts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.endedAt").value(nullValue()));
    }
    @Test
    void workoutFinishedOk() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(patch("/workouts/" + id + "/finish")
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endedAt").exists());
    }
    @Test
    void workout_finished_two_times() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(patch("/workouts/" + id + "/finish")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endedAt").exists());
        mockMvc.perform(patch("/workouts/" + id + "/finish")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isConflict());
    }
    @Test
    void list_onlyOwnWorkouts() throws Exception{
        makeUser("other@gmail.com", "other", "password123", true);
        String otherToken = loginAndGetToken("other@gmail.com", "password123");
        createWorkoutandGetId(token);
        createWorkoutandGetId(token);
        Long otherId = createWorkoutandGetId(otherToken);

        mockMvc.perform(get("/workouts")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/workouts")
                        .header("Authorization", "Bearer "+otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(otherId));
    }
    @Test
    void workout_detail_ok() throws Exception{
        Long id=createWorkoutandGetId(token);
        createSetandGetId(id,token);
        createSetandGetId(id,token);
        mockMvc.perform(get("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets.length()").value(2))
                .andExpect(jsonPath("$.sets[0].reps").value(10))
                .andExpect(jsonPath("$.sets[1].weightKg").value(12.5))
                .andExpect(jsonPath("$.sets[1].position").value(2));
    }
    @Test
    void delete_workout() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(delete("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isNotFound());
    }
    @Test
    void getWorkoutsOtherUser() throws Exception{
        makeUser("other@gmail.com", "other", "password123", true);
        String otherToken = loginAndGetToken("other@gmail.com", "password123");
        Long id=createWorkoutandGetId(otherToken);
        mockMvc.perform(get("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isNotFound());
    }
    @Test
    void getInexistentWorkout() throws Exception{
        mockMvc.perform(get("/workouts/-1")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isNotFound());
    }
    @Test
    void createWithoutToken() throws Exception{
        mockMvc.perform(post("/workouts"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void addSetWithoutWeight() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(post("/workouts/"+id+"/sets")
                .header("Authorization", "Bearer "+token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"exerciseId\":"+squatId+", \"reps\":10}"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void addSetZeroReps() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(post("/workouts/"+id+"/sets")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+squatId+", \"reps\":0, \"weightKg\":12.5}"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void inexistentExercise() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(post("/workouts/"+id+"/sets")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+999+", \"reps\":5}"))
                .andExpect(status().isNotFound());
    }
    @Test
    void addSetOtherUser() throws Exception{
        makeUser("other@gmail.com", "other", "password123", true);
        String otherToken = loginAndGetToken("other@gmail.com", "password123");
        Long id=createWorkoutandGetId(otherToken);
        mockMvc.perform(post("/workouts/"+id+"/sets")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+squatId+", \"reps\":5, \"weightKg\":12.5}"))
                .andExpect(status().isNotFound());
    }
    @Test
    void modifySetReps() throws Exception{
        Long id=createWorkoutandGetId(token);
        Long setId=createSetandGetId(id,token);
        mockMvc.perform(patch("/workouts/"+id+"/sets/"+setId)
                .header("Authorization", "Bearer "+token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reps\":5}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/workouts/"+id)
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets[0].reps").value(5))
                .andExpect(jsonPath("$.sets[0].weightKg").value(12.5));
    }
    @Test
    void modifySetOtherWorkout() throws Exception{
        Long id=createWorkoutandGetId(token);
        Long idOtherWorkout=createWorkoutandGetId(token);
        Long setId=createSetandGetId(id,token);
        mockMvc.perform(patch("/workouts/"+idOtherWorkout+"/sets/"+setId)
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reps\":5}"))
                .andExpect(status().isNotFound());
    }
    @Test
    void delete_set_ok() throws Exception{
        Long id=createWorkoutandGetId(token);
        Long setId=createSetandGetId(id,token);
        mockMvc.perform(delete("/workouts/"+id+"/sets/"+setId)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/workouts/"+id)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets.length()").value(0));
    }

    @Test
    void setwithoutWeight_ok() throws Exception{
        Long id=createWorkoutandGetId(token);
        Long exerciseId=exerciseRepository.save(new Exercise("Trazioni", false)).getId();
        mockMvc.perform(post("/workouts/"+id+"/sets")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+exerciseId+", \"reps\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weightKg").value(nullValue()));
    }
    @Test
    void parse_finds_exercise() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        //stub di mockito: dice al finto ExerciseParsersService cosa restituire quando viene chiamato nel test
        when(exerciseParserService.parse(anyString())) //quando qualcuno chiama parse sul mock, con qualsiasi stringa
                .thenReturn(new ParsedExercise("squat", List.of(new ParsedExercise.Serie(100.0, 5))));
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"squat 100kg 5 reps\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercise.name").value("Squat"))
                .andExpect(jsonPath("$.sets[0].reps").value(5));
    }
    @Test
    void parse_other_user_workout() throws Exception{
        makeUser("other@gmail.com", "other", "password123", true);
        String otherToken = loginAndGetToken("other@gmail.com", "password123");
        Long otherWorkoutId=createWorkoutandGetId(otherToken);
        mockMvc.perform(post("/workouts/"+otherWorkoutId+"/parse")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"squat 100kg 5 reps\"}"))
                .andExpect(status().isNotFound());
    }
    @Test
    void parse_groq_down() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        when(exerciseParserService.parse(anyString()))
                .thenThrow(new RestClientException("Groq non risponde"));
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"squat 1x5 100kg\"}"))
                .andExpect(status().isServiceUnavailable());
    }
    @Test
    void parse_not_understood() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        when(exerciseParserService.parse(anyString()))
                .thenReturn(new ParsedExercise(null, List.of()));
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"ciao\"}"))
                .andExpect(status().isUnprocessableEntity());
    }
    @Test
    void sets_without_reps() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        when(exerciseParserService.parse(anyString()))
                .thenReturn(new ParsedExercise("Squat",List.of(new ParsedExercise.Serie(100.0, null),
                        new ParsedExercise.Serie(100.0,5))));
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"squat 100kg\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets.length()").value(1))
                .andExpect(jsonPath("$.sets[0].reps").value(5));
    }
    @Test
    void parse_empty_text() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"\"}"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void parse_without_token() throws Exception{
        Long workoutId = createWorkoutandGetId(token);
        mockMvc.perform(post("/workouts/" + workoutId + "/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"squat 100kg 5 reps\"}"))
                .andExpect(status().isUnauthorized());
    }
    private void addSet(Long workoutId, Long exerciseId, int reps, double weightKg) throws Exception{
        mockMvc.perform(post("/workouts/"+workoutId+"/sets")
                        .header("Authorization", "Bearer "+token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":"+exerciseId+", \"reps\":"+reps+", \"weightKg\":"+weightKg+"}"))
                .andExpect(status().isCreated());
    }
    @Test
    void summary_groups_sets_by_exercise_in_order() throws Exception{
        Long id=createWorkoutandGetId(token);
        Long pancaId=exerciseRepository.save(new Exercise("Panca", true)).getId();
        addSet(id, pancaId, 8, 80);
        addSet(id, squatId, 5, 100);
        addSet(id, pancaId, 10, 75);  // si torna alla panca: deve finire nel gruppo della panca
        mockMvc.perform(get("/workouts/"+id+"/summary")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSets").value(3))
                .andExpect(jsonPath("$.totalExercise").value(2))
                .andExpect(jsonPath("$.durationMinutes").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].name").value("Panca"))
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2))
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(8))
                .andExpect(jsonPath("$.exercises[0].sets[1].reps").value(10))
                .andExpect(jsonPath("$.exercises[1].name").value("Squat"))
                .andExpect(jsonPath("$.exercises[1].sets.length()").value(1));
    }
    @Test
    void summary_finished_has_duration() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(patch("/workouts/"+id+"/finish")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/workouts/"+id+"/summary")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(0));
    }
    @Test
    void summary_empty_workout() throws Exception{
        Long id=createWorkoutandGetId(token);
        mockMvc.perform(get("/workouts/"+id+"/summary")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSets").value(0))
                .andExpect(jsonPath("$.exercises.length()").value(0));
    }
    @Test
    void summary_other_user_workout() throws Exception{
        makeUser("other@gmail.com", "other", "password123", true);
        String otherToken = loginAndGetToken("other@gmail.com", "password123");
        Long otherId=createWorkoutandGetId(otherToken);
        mockMvc.perform(get("/workouts/"+otherId+"/summary")
                        .header("Authorization", "Bearer "+token))
                .andExpect(status().isNotFound());
    }
}
