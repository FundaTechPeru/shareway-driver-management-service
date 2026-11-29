package com.fundatech.shareway.drivermanagement.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.VerificationChallengeRepository;
import org.springframework.stereotype.Repository;

@Repository
public class VerificationChallengeRepositoryAdapter implements VerificationChallengeRepository {

    private final SpringDataVerificationChallengeRepository jpaRepository;

    public VerificationChallengeRepositoryAdapter(SpringDataVerificationChallengeRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VerificationChallenge save(VerificationChallenge challenge) {
        return jpaRepository.save(challenge);
    }

    @Override
    public Optional<VerificationChallenge> findByIdForUpdate(UUID id) {
        return jpaRepository.findByIdForUpdate(id);
    }

    @Override
    public List<VerificationChallenge> findOpen(UUID userId, VerificationPurpose purpose) {
        return jpaRepository.findByUserIdAndPurposeAndConsumedAtIsNull(userId, purpose);
    }
}
