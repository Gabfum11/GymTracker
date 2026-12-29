package com.gymtracker.backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
    @NotBlank @Email @Size(max = 255) String email)
{
    public ForgotPasswordRequest{
        if(email!=null) email=email.strip().toLowerCase();
    }
}
