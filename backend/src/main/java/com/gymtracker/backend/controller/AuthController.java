package com.gymtracker.backend.controller;

import com.gymtracker.backend.dto.user.*;
import com.gymtracker.backend.service.AuthService;
import com.gymtracker.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserService service;
    private final AuthService authService;

    public AuthController(UserService service, AuthService authService) {
        this.service = service;
        this.authService=authService;
    }
    @PostMapping("/register")
    public UserOut register(@Valid@RequestBody UserCreate data)
    {
        return service.register(data);
    }
    @PostMapping("/verify-otp")
    public void verifyOtp(@Valid@RequestBody VerifyOtpRequest data){
        service.verifyOtp(data);
    }
    @PostMapping("/login")
    public TokenOut login(@Valid@RequestBody LoginRequest data) { return authService.login(data);}
    @PostMapping("/refresh")
    public TokenOut refresh(@Valid@RequestBody RefreshRequest data) { return authService.refresh(data);}

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest data) {
        authService.logout(data);
    }
    @GetMapping("/me")
    public UserOut me(@AuthenticationPrincipal Jwt jwt) { //inietta il token nella richiesta
        return authService.me(Long.valueOf(jwt.getSubject()));
    }
}
