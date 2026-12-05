package com.gymtracker.backend.model;
import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name="otp_codes")
public class OtpCode {
    @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String otpHash;
    private OffsetDateTime expiresAt;
    private int attempts=0;
    private String purpose;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="user_id")
    private User user;
    protected OtpCode() {}
    public OtpCode(User user, String purpose, OffsetDateTime expiresAt, String otpHash) {
        this.user = user;
        this.purpose = purpose;
        this.expiresAt = expiresAt;
        this.otpHash = otpHash;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public int getAttempts() {
        return attempts;
    }

    public User getUser() {
        return user;
    }
    public String getPurpose(){
        return purpose;
    }
    public void incrementAttempts() {
        attempts++;
    }
}
