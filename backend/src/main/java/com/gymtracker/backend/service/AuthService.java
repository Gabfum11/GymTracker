package com.gymtracker.backend.service;

import com.gymtracker.backend.dto.user.LoginRequest;
import com.gymtracker.backend.dto.user.RefreshRequest;
import com.gymtracker.backend.dto.user.TokenOut;
import com.gymtracker.backend.dto.user.UserOut;
import com.gymtracker.backend.model.RefreshToken;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.RefreshTokenRepository;
import com.gymtracker.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final SecureRandom random = new SecureRandom();
    private static final long ACCESS_TOKEN_MINUTES = 15;
    private static final long REFRESH_TOKEN_DAYS = 30;
    private final String secret;

    public AuthService(@Value("${app.jwt.secret}") String secret, UserRepository userRepository, RefreshTokenRepository refreshTokenRepository, PasswordEncoder encoder, JwtEncoder jwtEncoder) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.secret=secret;
    }

    public TokenOut login(LoginRequest data){
        User user=userRepository.findByEmail(data.email())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Credentials"));
        if(!encoder.matches(data.password(), user.getHashedPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid Credentials");
        }
        if(!user.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Email not verified");
        }
        return issueTokens(user);
    }
    @Transactional
    public TokenOut refresh(RefreshRequest data){
        String tokenHash=hash(data.refreshToken());
        RefreshToken ref_token=refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        if(ref_token.isRevoked() || ref_token.getExpiresAt().isBefore(OffsetDateTime.now())){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        ref_token.setRevoked(true);
        return issueTokens(ref_token.getUser());
    }
    @Transactional
    public void logout(RefreshRequest data){
        String tokenHash=hash(data.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(t->t.setRevoked(true));

    }
    public UserOut me(Long userId){
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "User not found"));
        return UserOut.from(user);
    }

    private String createAccessToken(User user) {
        Instant now=Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ACCESS_TOKEN_MINUTES, ChronoUnit.MINUTES))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
    private TokenOut issueTokens(User user) {
        String accessToken = createAccessToken(user);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokenRepository.save(new RefreshToken(user, OffsetDateTime.now().plusDays(REFRESH_TOKEN_DAYS), hash(refreshToken), false));
        return new TokenOut(accessToken, refreshToken, ACCESS_TOKEN_MINUTES * 60);
    }
}
