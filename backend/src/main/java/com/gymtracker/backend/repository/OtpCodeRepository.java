package com.gymtracker.backend.repository;
import com.gymtracker.backend.model.OtpCode;
import com.gymtracker.backend.model.User;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode,Long> {
    Optional<OtpCode> findFirstByUserEmailAndPurpose(String email, String purpose);
    @Transactional
    void deleteByUser(User user);

}
