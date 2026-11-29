package com.fundatech.shareway.drivermanagement.domain.model;

import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.fundatech.shareway.drivermanagement.shared.exception.ConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "license_number", unique = true, length = 12)
    private String licenseNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "driver_status", length = 30)
    private DriverStatus driverStatus;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "emergency_contact_id", unique = true)
    private EmergencyContact emergencyContact;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Whether the user confirmed the email with a one-time code. The column default is {@code true}, so when
     * Hibernate adds the column to an existing database every account created before email verification
     * existed is treated as verified. New passengers start unverified.
     */
    @ColumnDefault("true")
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    private User(String email, String passwordHash, String fullName, String phone, Role role, boolean emailVerified) {
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.phone = phone.trim();
        this.role = role;
        this.emailVerified = emailVerified;
        this.createdAt = Instant.now();
    }

    /** A self-registered passenger, pending email verification. */
    public static User registerPassenger(String email, String passwordHash, String fullName, String phone) {
        return new User(email, passwordHash, fullName, phone, Role.PASSENGER, false);
    }

    /** An administrator created from configuration; its email is trusted as verified. */
    public static User createAdmin(String email, String passwordHash, String fullName, String phone) {
        return new User(email, passwordHash, fullName, phone, Role.ADMIN, true);
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public void markEmailVerified() {
        this.emailVerified = true;
    }

    /** The email with most of the local part hidden, for example {@code l***@upc.edu.pe}. */
    public String maskedEmail() {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    public boolean isDriver() {
        return role == Role.DRIVER;
    }

    public void registerAsDriver(String licenseNumber, EmergencyContact emergencyContact) {
        if (isDriver()) {
            throw new ConflictException("User is already registered as a driver");
        }
        if (role != Role.PASSENGER) {
            throw new ConflictException("Only passengers can register as drivers");
        }
        this.licenseNumber = licenseNumber;
        this.emergencyContact = emergencyContact;
        this.role = Role.DRIVER;
        this.driverStatus = DriverStatus.PENDING_VERIFICATION;
    }

    /**
     * Marks the driver as VERIFIED when every document type required for verification has an approved document.
     *
     * @return {@code true} only if this call changed the status to VERIFIED
     */
    public boolean verifyIfRequirementsMet(Collection<DriverDocument> documents) {
        if (!isDriver() || driverStatus == DriverStatus.VERIFIED) {
            return false;
        }
        Set<DocumentType> approvedTypes = documents.stream()
                .filter(document -> Objects.equals(document.getDriverId(), id))
                .filter(DriverDocument::isApproved)
                .map(DriverDocument::getType)
                .collect(Collectors.toSet());
        if (!approvedTypes.containsAll(DocumentType.requiredForVerification())) {
            return false;
        }
        this.driverStatus = DriverStatus.VERIFIED;
        return true;
    }
}
