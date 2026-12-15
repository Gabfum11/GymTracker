package com.gymtracker.backend.dto.user;

public record TokenOut(String accessToken, String refreshToken, String tokenType, Long expiresIn) {
    public TokenOut(String accessToken, String refreshToken, Long expiresIn) {
       this(accessToken,refreshToken,"bearer",expiresIn);
    }
}
