package com.gymtracker.backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank String resetToken,
        @NotBlank @Size(min=8, max=72) String new_password
) {
    public ResetPasswordRequest{
        if(email!=null) email=email.strip().toLowerCase();
    }
}
