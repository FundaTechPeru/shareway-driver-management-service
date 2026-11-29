package com.fundatech.shareway.drivermanagement.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;

public interface VerificationChallengeRepository {

    VerificationChallenge save(VerificationChallenge challenge);

    /** Loads a challenge with a write lock, so concurrent guesses on the same challenge are serialized. */
    Optional<VerificationChallenge> findByIdForUpdate(UUID id);

    /** Challenges of a user and purpose that were not used or replaced yet. */
    List<VerificationChallenge> findOpen(UUID userId, VerificationPurpose purpose);
}
