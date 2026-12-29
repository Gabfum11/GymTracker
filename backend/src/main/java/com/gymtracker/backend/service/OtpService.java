package com.gymtracker.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.security.MessageDigest;

@Service
public class OtpService {
    private final SecureRandom random = new SecureRandom();
    private final String secret;

    public OtpService(@Value("${app.otp.secret}") String secret) {
        this.secret = secret;
    }

    public String generate() {
        return String.valueOf(random.nextInt(900000) + 100000);
    }
    public String generateToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
    public String hash(String otp) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(otp.getBytes()));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean verify(String otp, String savedHash) {
        return MessageDigest.isEqual(hash(otp).getBytes(), savedHash.getBytes());
    }
}
