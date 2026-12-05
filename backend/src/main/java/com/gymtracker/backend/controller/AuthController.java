package com.gymtracker.backend.controller;

import com.gymtracker.backend.dto.user.UserCreate;
import com.gymtracker.backend.dto.user.UserOut;
import com.gymtracker.backend.dto.user.VerifyOtpRequest;
import com.gymtracker.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserService service;

    public AuthController(UserService service) {
        this.service = service;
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
}
