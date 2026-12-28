package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    boolean existsByStudentIdAndCreatedAtAfter(Long studentId, LocalDateTime createdAt);

    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
            String tokenHash,
            LocalDateTime now
    );

    List<PasswordResetToken> findAllByStudentIdAndUsedAtIsNull(Long studentId);
}
