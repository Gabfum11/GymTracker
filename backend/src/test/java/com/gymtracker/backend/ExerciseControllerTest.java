package com.gymtracker.backend;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasItem;

import com.gymtracker.backend.model.Exercise;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.ExerciseRepository;
import com.gymtracker.backend.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
public class ExerciseControllerTest {
    //autowired sostituisce il costruttore
    @Autowired MockMvc mockMvc; //il client
    @Autowired ExerciseRepository exerciseRepository;
    @Autowired PasswordEncoder encoder;
    @Autowired UserRepository userRepository;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        exerciseRepository.deleteAll();
        userRepository.deleteAll();
        makeUser("test@gmail.com", "password123", true);
        token = loginAndGetToken("test@gmail.com", "password123");
    }
    private User makeUser(String email, String password, boolean verified) {
        User user = new User(email, "test", encoder.encode(password), "it");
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

    @Test
    void createExercise() throws Exception { //mockMvc è dichiarato in modo da poter lanciare un'eccezione di tipo exception
        mockMvc.perform(post("/exercises")
                        .header("Authorization","Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON) //dice al server ch il corpo della richiesta è in formato JSON
                        .content("{\"name\": \"Squat\", \"isWeighted\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Squat"))
                .andExpect(jsonPath("$.isWeighted").value(true))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").exists());
    }
    @Test
    void create_exercise_empty_name() throws Exception {
       mockMvc.perform(post("/exercises").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
               .content("{\"name\": \"\"}")).andExpect(status().isBadRequest());
    }
    @Test
    void exercise_in_list() throws Exception{
        exerciseRepository.save(new Exercise("Stacco", true));
        mockMvc.perform(get("/exercises")
                        .header("Authorization", "Bearer " + token))//una get non ha un body, quindi non servono ne contentType nè content
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(hasItem("Stacco"))); //tra i nomi della lista c'è Stacco
    }
    @Test
    void exercise_duplicate() throws Exception{
        exerciseRepository.save(new Exercise("Panca", true));
        mockMvc.perform(post("/exercises").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Panca\"}")).andExpect(status().isConflict());
    }
    @Test
    void rename_exercise() throws Exception{
        Long id=exerciseRepository.save(new Exercise("Panca",true)).getId();
        mockMvc.perform(patch("/exercises/"+id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Croci ai cavi\"}")).andExpect(status().isOk());
    }
    @Test
    void rename_exercise_nonexistent_id() throws Exception{
        mockMvc.perform(patch("/exercises/99").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Croci ai cavi\"}")).andExpect(status().isNotFound());
    }
    @Test
    void rename_exercise_null_name() throws Exception{
        Long id=exerciseRepository.save(new Exercise("Panca",true)).getId();
        mockMvc.perform(patch("/exercises/"+id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"name\": null }")).andExpect(status().isBadRequest());
    }
    @Test
    void rename_name_already_used() throws Exception{
        Long id=exerciseRepository.save(new Exercise("Panca",true)).getId();
        exerciseRepository.save(new Exercise("Squat", true));
        mockMvc.perform(patch("/exercises/"+id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Squat\"}")).andExpect(status().isConflict());
    }
    @Test
    void exercises_without_token_returns_401() throws Exception {
        mockMvc.perform(get("/exercises"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void search_find_exercise() throws Exception{
        exerciseRepository.save(new Exercise("Dumbbell Incline Bench Press",true));
        mockMvc.perform(get("/exercises/search").param("q", "incline bench")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dumbbell Incline Bench Press"));
    }
    @Test
    void search_nonsense_empty() throws Exception {
        exerciseRepository.save(new Exercise("Squat", true));
        mockMvc.perform(get("/exercises/search").param("q", "xqzvkw")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
    @Test
    void search_without_token() throws Exception {
        mockMvc.perform(get("/exercises/search").param("q", "squat"))
                .andExpect(status().isUnauthorized());
    }

}
