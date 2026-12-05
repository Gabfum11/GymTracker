package com.gymtracker.backend.service;


import com.gymtracker.backend.dto.user.UserCreate;
import com.gymtracker.backend.dto.user.UserOut;
import com.gymtracker.backend.dto.user.VerifyOtpRequest;
import com.gymtracker.backend.model.OtpCode;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.OtpCodeRepository;
import com.gymtracker.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final OtpCodeRepository otpCodeRepository;
    private final OtpService otpService;
    private final EmailService emailService;
    private static final int MAX_OTP_ATTEMPTS=5;


    public UserService(UserRepository userRepository, PasswordEncoder encoder, OtpCodeRepository otpCodeRepository, OtpService otpService, EmailService emailService) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.otpCodeRepository = otpCodeRepository;
        this.otpService = otpService;
        this.emailService = emailService;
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
            emailService.sendOtp(saved.getEmail(), code, saved.getLanguage());
        }catch (RestClientException e){
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email not sent, try again");
        }
        return UserOut.from(saved);
    }
    @Transactional(noRollbackFor = ResponseStatusException.class)
    //in questo modo non serve usare il metodo save per salvare i campi aggiornati
    //norollBackFor permette di salvare il numero di tentativi e lanciare l'eccezione
    public void verifyOtp(VerifyOtpRequest data)
    {
        OtpCode code= otpCodeRepository.findFirstByUserEmailAndPurpose(data.email(),data.purpose())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid code"));
        //con una mail diversa restituiamo sempre il messaggio codice non valido, cosi chi prova ad accedere non scopre se la mail esiste o no
        //lo scoprirebbe se per esempio restituissimo Email not registered
        if(code.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw  new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Code expired");
        }
        if(code.getAttempts()>=MAX_OTP_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Too many attempts");
        }
        if(!otpService.verify(data.otp(),code.getOtpHash())){
            code.incrementAttempts();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid code");
        }
        if(code.getPurpose().equals("email_verification")) {
            code.getUser().setVerified(true);
        }
        otpCodeRepository.deleteByUser(code.getUser());
    }



}
