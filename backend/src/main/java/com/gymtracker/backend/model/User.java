package com.gymtracker.backend.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String username;
    private String hashedPassword;
    private boolean isVerified=false;
    private String language="it";
    @CreationTimestamp
    @Column(updatable = false) //per proteggere la data da eventuali modifiche
    private OffsetDateTime createdAt;
    protected User() {}

    public User(String email, String username, String hashedPassword, String language) {
        this.email = email;
        this.username = username;
        this.hashedPassword = hashedPassword;
        this.language = language;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    public String getHashedPassword() {
        return hashedPassword;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public String getLanguage() {
        return language;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setVerified(boolean verified) {
        isVerified = verified;
    }

    public void setHashedPassword(String hashedPassword) {
        this.hashedPassword = hashedPassword;
    }
}
