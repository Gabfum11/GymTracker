package com.gymtracker.backend;

import com.gymtracker.backend.model.OtpCode;
import com.gymtracker.backend.repository.UserRepository;
import com.gymtracker.backend.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.http.MediaType;
import com.gymtracker.backend.model.User;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.*;
import com.gymtracker.backend.repository.OtpCodeRepository;
import com.gymtracker.backend.service.OtpService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClientException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder encoder;
    @Autowired OtpService otpService;
    @Autowired OtpCodeRepository otpRepository;
    @Autowired JdbcTemplate jdbcTemplate;
    @MockitoBean EmailService emailService;
    private User makeUser(String email, String password, boolean verified)
    {
        User user = new User(email, "test", encoder.encode(password), "it");
        user.setVerified(verified);
        return userRepository.save(user);
    }
    private String registerAndGetOtp() throws Exception{
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\":\"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> captor =
                ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("test@gmail.com"), captor.capture(),
                eq("it"));
        return captor.getValue();
    }
    @BeforeEach
    void svuota() {
        userRepository.deleteAll();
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
        //verifichiamo che la funzione venga chiamata con questi parametri
        verify(emailService).sendOtp(eq("test@gmail.com"),anyString(),eq("it"));
    }
    @Test
    void password_saved_as_hash() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\",\"language\": \"it\"}"))
                .andExpect(status().isOk());
        //verifichiamo che sia salvato l'hash della password
        User saved = userRepository.findByEmail("test@gmail.com").orElseThrow();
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
        assertEquals(1,userRepository.count());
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
                        .content("{\"email\": \" Test@gmail.com\", \"username\": \"mario\", \"password\": \"123\", \"language\": \"it\" }"))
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
    @Test
    void code_sended() throws Exception {
        ArgumentCaptor<String> captor=ArgumentCaptor.forClass(String.class);
        mockMvc.perform(post("/auth/register").
                        contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Test@gmail.com\", \"username\": \"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk());
        verify(emailService).sendOtp(eq("test@gmail.com"),captor.capture(),eq("it"));
        String codice=captor.getValue();
        assertTrue(codice.matches("\\d{6}"));
        OtpCode saved = otpRepository.findAll().get(0);
        assertNotEquals(codice, saved.getOtpHash()); //veririchiamo che sia stato salvato solo l'hash
        assertTrue(otpService.verify(codice, saved.getOtpHash())); //verifichiamo che corrisponda
        assertEquals("email_verification", saved.getPurpose());
        Duration differenza = Duration.between(OffsetDateTime.now(),
                saved.getExpiresAt()); //calcola quanto tempo manca alla scadenza
        //verifichiamo che la scadenza sia compresa tra 9 e 10 minuti, dato che potrebbe non essere esattamente 10
        assertTrue(differenza.compareTo(Duration.ofMinutes(9)) > 0);
        assertTrue(differenza.compareTo(Duration.ofMinutes(10)) <= 0);
    }
    @Test
    void email_not_sent() throws Exception{
        doThrow(new RestClientException("Brevo non risponde"))
                .when(emailService).sendOtp(anyString(), anyString(),
                        anyString()); //simulazione di brevo che non risponde

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\":\"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isServiceUnavailable());
    }
    @Test
    void verify_otp_valid_code() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"" + codice + "\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isOk());
        assertTrue(userRepository.findByEmail("test@gmail.com").orElseThrow().isVerified());
        //orElseThrow restituisce l'utente se c'è, oppure lancia un'eccezione e il test fallisce
        //adesso proviamo ad aggiungere un utente con la stessa mail
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"username\":\"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void invalid_otp() throws Exception{
        registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isUnauthorized());
        OtpCode code = otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com",
                        "email_verification").orElseThrow();
        assertEquals(1, code.getAttempts());
    }
    @Test
    void verify_otp_too_many_attempts() throws Exception{
        String code=registerAndGetOtp();
        for(int i=0;i<5;i++) {
            mockMvc.perform(post("/auth/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\", \"purpose\": \"email_verification\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Too many attempts"));
    }
    @Test
    void verify_otp_expired() throws Exception{
        String codice=registerAndGetOtp();
        //Otpcode non ha un settere per la scadenza, quindi usiamo SQL per aggiornarlo direttamete dal eb
        jdbcTemplate.update("UPDATE otp_codes SET expires_at = now() - interval '1 minute'");
        //non usiamo where perchè nel db c'è solo quell'otp dato che svuotiamo il db dopo ogni test con beforeeach
        mockMvc.perform(post("/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"otp\": \"" +
                                codice + "\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Code expired"));
    }
    @Test
    void invalid_email() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"t@gmail.com\", \"otp\": \"" +
                                codice + "\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid code"));
    }

    @Test
    void code_sended_two_times() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"otp\": \"" +
                        codice + "\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"otp\": \"" +
                        codice + "\", \"purpose\": \"email_verification\"}"))
                .andExpect(status().isUnauthorized());
    }
}
