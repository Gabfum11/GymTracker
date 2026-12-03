package com.gymtracker.backend.dto.user;

import com.gymtracker.backend.model.User;

public record UserOut(Long id, String email, String username, String language ) {
    public static UserOut from(User u) {
        return new UserOut(u.getId(), u.getEmail(), u.getUsername(), u.getLanguage());
    }
}
