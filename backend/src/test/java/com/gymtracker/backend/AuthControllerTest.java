package com.gymtracker.backend;

import com.gymtracker.backend.model.OtpCode;
import com.gymtracker.backend.model.RefreshToken;
import com.gymtracker.backend.repository.RefreshTokenRepository;
import com.gymtracker.backend.repository.UserRepository;
import com.gymtracker.backend.service.EmailService;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.http.MediaType;
import com.gymtracker.backend.model.User;

import static org.mockito.ArgumentMatchers.*;
import com.gymtracker.backend.repository.OtpCodeRepository;
import com.gymtracker.backend.service.OtpService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import java.nio.charset.StandardCharsets;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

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
    @Autowired RefreshTokenRepository refreshTokenRepository;
    @MockitoBean EmailService emailService;
    @Autowired JwtEncoder jwtEncoder;

    private User makeUser(String email, String password, boolean verified)
    {
        User user = new User(email, "test", encoder.encode(password), "it");
        user.setVerified(verified);
        return userRepository.save(user); //salva l'utente e lo restituisce
    }
    private String login(String email, String password) throws Exception{
        return mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" +
                                password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
    private String sha256(String value) throws Exception {
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\": \"" + refreshToken + "\"}"));
    }
    private String registerAndGetOtp() throws Exception{
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\":\"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("test@gmail.com"), captor.capture(), eq("it"), eq("email.otp"));
        return captor.getValue();
    }
    private String requestResetAndGetOtp(String email) throws Exception {
        mockMvc.perform(post("/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> captor= ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq(email),captor.capture(),eq("it"), eq("email.resetPassword"));
        return captor.getValue();
    }
    private String getResetToken(String email) throws Exception{
        String otpReset=requestResetAndGetOtp(email);
        String body=mockMvc.perform(post("/auth/verify-otp-reset")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"otp\":\"" + otpReset + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body,"$.resetToken");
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
        verify(emailService).sendOtp(eq("test@gmail.com"),anyString(),eq("it"),eq("email.otp"));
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
        String codice =registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"" + codice + "\"}"))
                .andExpect(status().isOk());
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
        verify(emailService).sendOtp(eq("test@gmail.com"),captor.capture(),eq("it"),eq("email.otp"));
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
                        anyString(), anyString()); //simulazione di brevo che non risponde

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"username\":\"mario\", \"password\": \"password123\", \"language\": \"it\" }"))
                .andExpect(status().isServiceUnavailable());
    }
    @Test
    void verify_otp_valid_code() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp-register")
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"" + codice + "\"}"))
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
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\"}"))
                .andExpect(status().isUnauthorized());
        OtpCode code = otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com",
                        "email_verification").orElseThrow();
        assertEquals(1, code.getAttempts());
    }
    @Test
    void verify_otp_too_many_attempts() throws Exception{
        registerAndGetOtp();
        for(int i=0;i<5;i++) {
            mockMvc.perform(post("/auth/verify-otp-register")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"000000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Too many attempts"));
    }
    @Test
    void verify_otp_expired() throws Exception{
        String codice=registerAndGetOtp();
        //Otpcode non ha un settere per la scadenza, quindi usiamo SQL per aggiornarlo direttamete dal eb
        jdbcTemplate.update("UPDATE otp_codes SET expires_at = now() - interval '1 minute'");
        //non usiamo where perchè nel db c'è solo quell'otp dato che svuotiamo il db dopo ogni test con beforeeach
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"otp\": \"" +
                                codice + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Code expired"));
    }
    @Test
    void invalid_email() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"t@gmail.com\", \"otp\": \"" +
                                codice + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid code"));
    }

    @Test
    void code_sended_two_times() throws Exception{
        String codice=registerAndGetOtp();
        mockMvc.perform(post("/auth/verify-otp-register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"otp\": \"" +
                        codice + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/verify-otp-register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"otp\": \"" + codice + "\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void otp_other_purpose_rejected() throws Exception{
        registerAndGetOtp();
        User user=userRepository.findByEmail("test@gmail.com").orElseThrow();
        otpRepository.deleteByUser(user);
        otpRepository.save(new OtpCode(user, "password_reset", OffsetDateTime.now().plusMinutes(10), otpService.hash("123456")));
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\", \"otp\": \"123456\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid code"));
        assertFalse(userRepository.findByEmail("test@gmail.com").orElseThrow().isVerified());
    }

    @Test
    void login_ok() throws Exception{
        makeUser("test@gmail.com","password123",true);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.tokenType").value("bearer"));
    }
    @Test
    void login_user_not_verified() throws Exception{
        makeUser("test@gmail.com","password123",false);
        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@gmail.com\", \"password\":\"password123\"}"))
                .andExpect(status().isForbidden());
    }
    @Test
    void login_saves_refresh_token_hash() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String body = login("test@gmail.com", "password123");
        String refreshToken = JsonPath.read(body, "$.refreshToken");
        // il token in chiaro non deve essere nel db
        assertTrue(refreshTokenRepository.findByTokenHash(refreshToken).isEmpty());
        RefreshToken saved =
                refreshTokenRepository.findByTokenHash(sha256(refreshToken)).orElseThrow();
        assertFalse(saved.isRevoked());
    }
    @Test
    void invalid_password() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"password\":\"password\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void nonExistentEmail() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"teste@gmail.com\", \"password\":\"password123\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void normalizedEmail() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \" Test@gmail.com \", \"password\":\"password123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_valid() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        String oldRefresh = JsonPath.read(login("test@gmail.com", "password123"),
                "$.refreshToken");

        String body = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + oldRefresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andReturn().getResponse().getContentAsString();

        String newRefresh = JsonPath.read(body, "$.refreshToken");

        // rotazione: il refresh token è nuovo
        assertNotEquals(oldRefresh, newRefresh);

        // quello vecchio è revocato, quello nuovo no
        assertTrue(refreshTokenRepository.findByTokenHash(sha256(oldRefresh)).orElseThrow
                ().isRevoked());
        assertFalse(refreshTokenRepository.findByTokenHash(sha256(newRefresh)).orElseThrow().isRevoked());
    }
    @Test
    void refresh_old_token_rejected() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        String oldRefresh = JsonPath.read(login("test@gmail.com", "password123"),
                "$.refreshToken");

        // primo uso: ok, il token viene revocato e sostituito
        refresh(oldRefresh).andExpect(status().isOk());

        // secondo uso dello stesso token: rifiutato
        refresh(oldRefresh).andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_invented_token() throws Exception {
        refresh("tokeninventato").andExpect(status().isUnauthorized());
    }
    @Test
    void refresh_expired_token() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        String raw = JsonPath.read(login("test@gmail.com", "password123"), "$.refreshToken");
        jdbcTemplate.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 day'");

        refresh(raw).andExpect(status().isUnauthorized());
    }
    @Test
    void logout_ok() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String refreshToken = JsonPath.read(login("test@gmail.com", "password123"),
                "$.refreshToken");

        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken + "\"}"))
                .andExpect(status().isNoContent());

        // dopo il logout il token non funziona più
        refresh(refreshToken).andExpect(status().isUnauthorized());
    }
    @Test
    void logout_nonExistentToken() throws Exception{
        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"inventato\"}"))
                .andExpect(status().isNoContent());
    }
    @Test
    void me_ok() throws Exception{
        User user=makeUser("test@gmail.com", "password123", true);
        String accessToken= JsonPath.read(login("test@gmail.com", "password123"),"$.accessToken");
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.email").value("test@gmail.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.hashedPassword").doesNotExist());
    }
    @Test
    void me_without_header() throws Exception{
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void me_invalid_header() throws Exception{
        mockMvc.perform(get("/auth/me")
                        .header("Authorization","Bearer tokenInventato"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void me_token_signed_with_other_key() throws Exception {
        User user = makeUser("test@gmail.com", "password123", true);

        // chiave diversa da JWT_SECRET, lunga almeno 32 byte
        SecretKey otherKey = new SecretKeySpec(

                "una-chiave-completamente-diversa-1234567890".getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");
        JwtEncoder fakeEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey));
        //serve un fake encoder perchè quello definito in security config firma sempre con
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(15, ChronoUnit.MINUTES))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String fakeToken = fakeEncoder.encode(JwtEncoderParameters.from(header,
                claims)).getTokenValue();
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + fakeToken))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void me_token_expired() throws Exception{
        User user = makeUser("test@gmail.com", "password123", true);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now.minus(20, ChronoUnit.MINUTES))
                .expiresAt(now.minus(5, ChronoUnit.MINUTES))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(header,
                claims)).getTokenValue();

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void testRefTokenUsedAsAccessToken() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String body = login("test@gmail.com", "password123");
        String refreshToken = JsonPath.read(body, "$.refreshToken");
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + refreshToken))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void me_deleted_user() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        String accessToken = JsonPath.read(login("test@gmail.com", "password123"),
                "$.accessToken");

        userRepository.deleteAll();   // l'utente sparisce, il token è ancora valido

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void passwordResetRequestOk() throws Exception{
        makeUser("test@gmail.com","password123",true);
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("test@gmail.com"), captor.capture(), eq("it"), eq("email.resetPassword"));
        String codice=captor.getValue();
        assertTrue(codice.matches("\\d{6}"));
        OtpCode saved = otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com", "password_reset")
                .orElseThrow();
        assertNotEquals(codice, saved.getOtpHash());                    // nel db non c'è il codice in chiaro
        assertTrue(otpService.verify(codice, saved.getOtpHash()));
    }
    @Test
    void forgotPasswordUserNotVerified() throws Exception{
        makeUser("test@gmail.com", "password123", false);

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\"}"))
                .andExpect(status().isOk());
        verify(emailService, never()).sendOtp(any(), any(), any(), any());
        assertTrue(otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com", "password_reset").isEmpty());
    }

    @Test
    void forgotPasswordNonExistentEmail() throws Exception{
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\"}"))
                .andExpect(status().isOk());
        verify(emailService, never()).sendOtp(any(), any(), any(), any());
    }
    @Test
    void forgotPasswordEmailnotNormalized() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\" Test@gmail.com \"}"))
                .andExpect(status().isOk());
        verify(emailService).sendOtp(eq("test@gmail.com"), any(), eq("it"), eq("email.resetPassword"));
    }
    @Test
    void forgotPasswordTwoRequest() throws Exception{
        /*
        l'utente clicca "password dimenticata", l'email tarda ad arrivare,
        quindi clicca di nuovo e riceve una seconda email. Ha due codici, ma deve valere
        solo l'ultimo.
        */
        makeUser("test@gmail.com", "password123", true);
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/auth/forgot-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"test@gmail.com\"}"))
                    .andExpect(status().isOk());
        }
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(2)).sendOtp(eq("test@gmail.com"), captor.capture(), eq("it"), eq("email.resetPassword"));
        //times(2) serve perchè di default ci si aspetta una sola chiamata
        String primo = captor.getAllValues().get(0);
        String secondo = captor.getAllValues().get(1);
        assertEquals(1, otpRepository.count());
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + primo
                                + "\"}"))
                .andExpect(status().isUnauthorized());   // il primo non vale più

        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" +
                                secondo + "\"}"))
                .andExpect(status().isOk());             // il secondo sì
    }
    @Test
    void forgotPasswordInvalidEmail() throws Exception{
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Testgmailcom\"}"))
                .andExpect(status().isBadRequest());
        verify(emailService, never()).sendOtp(any(), any(), any(), any());
    }
    @Test
    void verifyOtpResetOk() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        String token = getResetToken("test@gmail.com");
        assertTrue(token.matches("[0-9a-f]{64}")); //64 caratteri esadecimali
        OtpCode saved = otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com", "reset_token").orElseThrow();
        assertNotEquals(token, saved.getOtpHash());                 // non in chiaro
        assertTrue(otpService.verify(token, saved.getOtpHash()));   // ma è il suohash
        //assicuriamoci che l'otp sia stato cancellato
        assertTrue(otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com", "password_reset").isEmpty());
    }
    @Test
    void invalidCode() throws Exception {
        makeUser("test@gmail.com", "password123", true);
        requestResetAndGetOtp("test@gmail.com");
        mockMvc.perform(post("/auth/verify-otp-reset")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@gmail.com\",\"otp\":\"000000\"}"))
                .andExpect(status().isUnauthorized());
        OtpCode code=otpRepository.findFirstByUserEmailAndPurpose("test@gmail.com","password_reset").orElseThrow();
        assertEquals(1, code.getAttempts());
    }
    @Test
    void tooManyAttempts() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String otp=requestResetAndGetOtp("test@gmail.com");
        for(int i=0;i<5;i++) {
            mockMvc.perform(post("/auth/verify-otp-reset")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"test@gmail.com\",\"otp\":\"000000\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void otpResetCodeExpired() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String otp=requestResetAndGetOtp("test@gmail.com");
        jdbcTemplate.update("UPDATE otp_codes SET expires_at = now() - interval '1 minute'");
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void otpResetUsedTwoTimes() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String otpReset=requestResetAndGetOtp("test@gmail.com");
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + otpReset + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + otpReset + "\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void verifyOtpResetWithRegistrationOtp() throws Exception{
        String otp = registerAndGetOtp();   // OTP con purpose email_verification
        mockMvc.perform(post("/auth/verify-otp-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"otp\":\"" + otp +
                                "\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void resetPasswordOkNewLogin() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String token = getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+token+"\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"password\": \"Password124\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\", \"password\": \"password123\"}"))
                .andExpect(status().isUnauthorized());
        User saved = userRepository.findByEmail("test@gmail.com").orElseThrow();
        assertNotEquals("Password124", saved.getHashedPassword());
        assertTrue(encoder.matches("Password124", saved.getHashedPassword()));
    }
    @Test
    void InvalidTokenPasswordNotChange() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\"0000000000000000000000000000000000000000000000000000000000000000\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isUnauthorized());
        User saved = userRepository.findByEmail("test@gmail.com").orElseThrow();
        assertTrue(encoder.matches("password123", saved.getHashedPassword()));
    }
    @Test
    void ResetPasswordTokenExpired() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String token=getResetToken("test@gmail.com");
        jdbcTemplate.update("UPDATE otp_codes SET expires_at = now() - interval '1 minute'");
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+token+"\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void ResetPasswordTokenUsedTwoTimes() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String token=getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+token+"\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+token+"\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void invalidNewPassword() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String token=getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+token+"\",\"new_password\":\"24\"}"))
                .andExpect(status().isBadRequest());
    }
    @Test
    void otpUsedAsToken() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String otp=requestResetAndGetOtp("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\""+otp+"\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void resetPasswordRevokesOldRefreshTokens() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String oldRefresh = JsonPath.read(login("test@gmail.com", "password123"), "$.refreshToken");
        String body = refresh(oldRefresh).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String newRefresh = JsonPath.read(body, "$.refreshToken");
        String token = getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@gmail.com\",\"resetToken\":\"" + token
                                + "\",\"new_password\":\"Password124\"}"))
                .andExpect(status().isOk());
        refresh(newRefresh).andExpect(status().isUnauthorized());
    }
    @Test
    void otpResetPasswordUsedAsOtpRegistration() throws Exception{
        makeUser("test@gmail.com", "password123", true);
        String token = getResetToken("test@gmail.com");
        mockMvc.perform(post("/auth/verify-otp-register")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"test@gmail.com\", \"otp\": \"" + token+ "\"}"))
                .andExpect(status().isBadRequest());
    }
}
