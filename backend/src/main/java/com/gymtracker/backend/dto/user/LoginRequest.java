package com.gymtracker.backend.dto.user;
import jakarta.validation.constraints.*;
public record LoginRequest (
    @NotBlank@Email @Size(max = 255) String email,
    @NotBlank @Size(min=8, max=72) String password
)
{
    public LoginRequest{
        if(email!=null) email=email.strip().toLowerCase();
    }
}


