package com.gymtracker.backend.dto.user;
import jakarta.validation.constraints.*;
public record UserCreate (
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size (min=8, max=72) String password,
    @NotBlank @Size (max=50) String username,
    @Pattern(regexp = "it|en") String language) {

    public UserCreate {
    if(email!=null) email=email.strip().toLowerCase();
    }
}
    //Pattern controlla che il testo corrisponda a un'espressione regolare. Qui accetta solo it e en

