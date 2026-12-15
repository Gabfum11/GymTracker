package com.gymtracker.backend.model;
import jakarta.persistence.*; //importa tutte le annotazioni JPA
import java.time.OffsetDateTime;
@Entity
@Table(name="refresh_tokens")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private  Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="user_id")
    private User user;
    private OffsetDateTime expiresAt;
    @Column(nullable = false, unique = true)
    private String tokenHash;
    private boolean revoked;
    protected RefreshToken() {}

    public RefreshToken( User user, OffsetDateTime expiresAt, String tokenHash, boolean revoked) {
        this.user = user;
        this.expiresAt = expiresAt;
        this.tokenHash = tokenHash;
        this.revoked = revoked;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public void setRevoked(boolean revoked) {
        this.revoked = revoked;
    }
}
