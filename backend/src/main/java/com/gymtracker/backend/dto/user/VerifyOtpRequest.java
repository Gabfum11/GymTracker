package com.gymtracker.backend.dto.user;
import jakarta.validation.constraints.*;
public record VerifyOtpRequest(
    @NotBlank@Email String email,
    @Pattern(regexp = "\\d{6}") String otp,
    @NotBlank String purpose) {
    public  VerifyOtpRequest{
        if(email!=null) email=email.strip().toLowerCase();
    }
}

