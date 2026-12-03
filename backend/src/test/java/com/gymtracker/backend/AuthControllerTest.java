package com.gymtracker.backend;

import com.gymtracker.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.http.MediaType;
import com.gymtracker.backend.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired UserRepository repository;
    @Autowired PasswordEncoder encoder;
    private User makeUser(String email, String password, boolean verified)
    {
        User user = new User(email, "test", encoder.encode(password), "it");
        user.setVerified(verified);
        return repository.save(user);
    }
    @BeforeEach
    void svuota() {
        repository.deleteAll();
    }
    @Test
    void new_User() throws Exception{
        mockMvc.perform(post("/auth/register").
                contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \" Test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("mario"))
                .andExpect(jsonPath("$.email").value("test@gmail.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.hashedPassword").doesNotExist());
    }
    @Test
    void password_saved_as_hash() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\",\"language\": \"it\"}"))
                .andExpect(status().isOk());
        //verifichiamo che sia salvato l'hash della password
        User saved = repository.findByEmail("test@gmail.com").orElseThrow();
        assertFalse(saved.isVerified());
        assertNotEquals("password123", saved.getHashedPassword());
        assertTrue(encoder.matches("password123", saved.getHashedPassword()));
    }
    @Test
    void email_already_verified() throws Exception{
        makeUser("test@gmail.com", "password123",true);
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\",\"language\": \"it\"}"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void user_not_verified_recreated() throws Exception {
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk());
        assertEquals(1,repository.count());
    }

    @Test
    void email_not_valid() throws Exception{
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Testgmailcom\", \"username\": \"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isBadRequest()); //viene bloccato dal dto
    }
    @Test
    void password_not_valid() throws Exception{
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Test@gmailcom\", \"username\": \"mario\", \"password\": \"123\", \"language\": \"it\" }"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void email_missing() throws Exception{
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"mario\", \"password\": \"123\", \"language\": \"it\" }"))
                .andExpect(status().isBadRequest()); //notBlanck blocca
    }
    @Test
    void language_not_valid() throws Exception {
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"mario\", \"password\": \"123\", \"language\": \"fr\" }"))
                .andExpect(status().isBadRequest());
    }
}
