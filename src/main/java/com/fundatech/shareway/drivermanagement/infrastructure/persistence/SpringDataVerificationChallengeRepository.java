package com.fundatech.shareway.drivermanagement.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataVerificationChallengeRepository extends JpaRepository<VerificationChallenge, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from VerificationChallenge c where c.id = :id")
    Optional<VerificationChallenge> findByIdForUpdate(@Param("id") UUID id);

    List<VerificationChallenge> findByUserIdAndPurposeAndConsumedAtIsNull(UUID userId, VerificationPurpose purpose);
}
