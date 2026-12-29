package com.gymtracker.backend.service;


import com.gymtracker.backend.dto.user.*;
import com.gymtracker.backend.model.OtpCode;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.OtpCodeRepository;
import com.gymtracker.backend.repository.RefreshTokenRepository;
import com.gymtracker.backend.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.OffsetDateTime;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final OtpCodeRepository otpCodeRepository;
    private final OtpService otpService;
    private final EmailService emailService;
    private final RefreshTokenRepository refreshTokenRepository;
    private static final int MAX_OTP_ATTEMPTS=5;
    private static final Logger log = LoggerFactory.getLogger(UserService.class);


    public UserService(UserRepository userRepository, PasswordEncoder encoder, OtpCodeRepository otpCodeRepository, OtpService otpService, EmailService emailService, RefreshTokenRepository refreshTokenRepository) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.otpCodeRepository = otpCodeRepository;
        this.otpService = otpService;
        this.emailService = emailService;
        this.refreshTokenRepository=refreshTokenRepository;
    }

    public UserOut register(UserCreate data)
    {
        User existingUser=userRepository.findByEmail(data.email()).orElse(null);
        if(existingUser !=null){
            if(existingUser.isVerified())
            {
                throw  new ResponseStatusException(HttpStatus.BAD_REQUEST,"Email Already registered");
            }
            userRepository.delete(existingUser);
            userRepository.flush();
        }
        String language = data.language() !=null ? data.language(): "it";
        User user = new User(data.email(), data.username(), encoder.encode(data.password()), language);
        User saved = userRepository.save(user);
        String code=otpService.generate();
        otpCodeRepository.save(new OtpCode(saved, "email_verification", OffsetDateTime.now().plusMinutes(10), otpService.hash(code)));
        try{
            emailService.sendOtp(saved.getEmail(), code, saved.getLanguage(),"email.otp");
        }catch (RestClientException e){
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email not sent, try again");
        }
        return UserOut.from(saved);
    }
    @Transactional(noRollbackFor = ResponseStatusException.class)
    //in questo modo non serve usare il metodo save per salvare i campi aggiornati
    //norollBackFor permette di salvare il numero di tentativi e lanciare l'eccezione
    public void verifyOtpRegister(VerifyOtpRequest data)
    {
        OtpCode code = checkOtp(data.email(), data.otp(), "email_verification");
        code.getUser().setVerified(true);
        otpCodeRepository.deleteByUser(code.getUser());
    }

    private OtpCode checkOtp(String email, String otp, String purpose)
    {
        OtpCode code = otpCodeRepository.findFirstByUserEmailAndPurpose(email, purpose)
                        .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid code"));
                                //con una mail diversa restituiamo sempre il messaggiocodice non valido, cosi chi prova ad accedere non scoprese la mail esiste o no
        if(code.getExpiresAt().isBefore(OffsetDateTime.now()))
        {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Code expired");
        }
        if(code.getAttempts()>=MAX_OTP_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Too many attempts");
        }
        if(!otpService.verify(otp, code.getOtpHash())){
            code.incrementAttempts();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid code");
        }
        return code; //serve per associarlo all'utente registrato
    }
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void forgotPasswordRequest(ForgotPasswordRequest data){
        User existingUser=userRepository.findByEmail(data.email()).orElse(null);
        if(existingUser!=null)
        {
            if(existingUser.isVerified()){
                otpCodeRepository.deleteByUser(existingUser);
                String code =otpService.generate();
                otpCodeRepository.save(new OtpCode(existingUser, "password_reset", OffsetDateTime.now().plusMinutes(10), otpService.hash(code)));
                //invio mail
                try{
                    emailService.sendOtp(existingUser.getEmail(),code,existingUser.getLanguage(),"email.resetPassword");
                }
                catch (RestClientException e)
                {
                    log.error("Reset password email not sent", e);
                }
            }
        }
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    //noRollbackFor: se il codice è sbagliato, incrementAttempts viene salvato lo stesso
    public ResetTokenOut verifyOtpResetPassword(VerifyOtpRequest data){
        OtpCode code = checkOtp(data.email(), data.otp(), "password_reset");
        User user=code.getUser();
        otpCodeRepository.deleteByUser(user);
        String token=otpService.generateToken();
        //un token di reset ha esattamente delle cose che ha un otp
        otpCodeRepository.save(new OtpCode(user,"reset_token",OffsetDateTime.now().plusMinutes(10),otpService.hash(token)));
        return new ResetTokenOut(token);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void resetPassword(ResetPasswordRequest data){
        OtpCode code=checkOtp(data.email(), data.resetToken(), "reset_token");
        User user=code.getUser();
        user.setHashedPassword(encoder.encode(data.new_password()));
        refreshTokenRepository.revokeAllByUserId(user.getId());
        otpCodeRepository.deleteByUser(code.getUser());

    }



}
