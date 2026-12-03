package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
//optional ->contenitore che può essere vuoto o contenere un User. è il modo che usa Java per dire "magari non c'è"

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
