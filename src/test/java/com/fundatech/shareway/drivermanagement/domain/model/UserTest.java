package com.fundatech.shareway.drivermanagement.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fundatech.shareway.drivermanagement.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void registersPassengerWithNormalizedData() {
        User user = User.registerPassenger("  Ana.Torres@UPC.edu.pe ", "hash", " Ana Torres ", " +51987654321 ");

        assertThat(user.getEmail()).isEqualTo("ana.torres@upc.edu.pe");
        assertThat(user.getFullName()).isEqualTo("Ana Torres");
        assertThat(user.getPhone()).isEqualTo("+51987654321");
        assertThat(user.getRole()).isEqualTo(Role.PASSENGER);
        assertThat(user.getDriverStatus()).isNull();
        assertThat(user.getCreatedAt()).isNotNull();
    }

    @Test
    void normalizesEmailToTrimmedLowerCase() {
        assertThat(User.normalizeEmail(" Luis.Rojas@UPC.EDU.PE ")).isEqualTo("luis.rojas@upc.edu.pe");
    }

    @Test
    void passengerBecomesDriverPendingVerification() {
        User user = passenger();

        user.registerAsDriver("Q12345678", new EmergencyContact("Rosa Diaz", "+51911222333", "Mother"));

        assertThat(user.isDriver()).isTrue();
        assertThat(user.getRole()).isEqualTo(Role.DRIVER);
        assertThat(user.getDriverStatus()).isEqualTo(DriverStatus.PENDING_VERIFICATION);
        assertThat(user.getLicenseNumber()).isEqualTo("Q12345678");
        assertThat(user.getEmergencyContact().getName()).isEqualTo("Rosa Diaz");
    }

    @Test
    void driverCannotRegisterAgain() {
        User user = passenger();
        user.registerAsDriver("Q12345678", new EmergencyContact("Rosa Diaz", "+51911222333", "Mother"));

        assertThatThrownBy(() -> user.registerAsDriver("Z87654321",
                new EmergencyContact("Rosa Diaz", "+51911222333", "Mother")))
                .isInstanceOf(ConflictException.class);
        assertThat(user.getLicenseNumber()).isEqualTo("Q12345678");
    }

    @Test
    void newPassengerStartsWithAnUnverifiedEmail() {
        User user = passenger();

        assertThat(user.isEmailVerified()).isFalse();

        user.markEmailVerified();

        assertThat(user.isEmailVerified()).isTrue();
    }

    @Test
    void administratorCreatedFromConfigurationIsVerified() {
        User admin = User.createAdmin("admin@shareway.pe", "hash", "ShareWay Administrator", "+51900000000");

        assertThat(admin.isEmailVerified()).isTrue();
    }

    @Test
    void masksTheLocalPartOfTheEmail() {
        assertThat(passenger().maskedEmail()).isEqualTo("c***@upc.edu.pe");
        assertThat(User.registerPassenger("l@gmail.com", "hash", "L", "+51987654321").maskedEmail())
                .isEqualTo("l***@gmail.com");
    }

    @Test
    void updateContactReplacesOnlyTheFieldsGiven() {
        User user = passenger();

        user.updateContact("Carlos A. Diaz", null);
        assertThat(user.getFullName()).isEqualTo("Carlos A. Diaz");
        assertThat(user.getPhone()).isEqualTo("+51987654321");

        user.updateContact(null, " +51999888777 ");
        assertThat(user.getFullName()).isEqualTo("Carlos A. Diaz");
        assertThat(user.getPhone()).isEqualTo("+51999888777");
    }

    @Test
    void changePasswordSwapsTheStoredHash() {
        User user = passenger();

        user.changePassword("new-hash");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void deleteAnonymizesTheAccountInPlace() {
        User driver = passenger();
        driver.registerAsDriver("Q12345678", new EmergencyContact("Rosa Diaz", "+51911222333", "Mother"));
        java.time.Instant now = java.time.Instant.parse("2026-11-30T12:00:00Z");

        driver.delete("deleted+whatever@shareway.invalid", "random-hash", now);

        assertThat(driver.isDeleted()).isTrue();
        assertThat(driver.getDeletedAt()).isEqualTo(now);
        assertThat(driver.getEmail()).isEqualTo("deleted+whatever@shareway.invalid");
        assertThat(driver.getFullName()).isEqualTo("Usuario eliminado");
        assertThat(driver.getPhone()).isEqualTo("000000000");
        assertThat(driver.getPasswordHash()).isEqualTo("random-hash");
        assertThat(driver.getLicenseNumber()).isNull();
        assertThat(driver.getEmergencyContact()).isNull();
    }

    @Test
    void anActiveUserIsNotDeleted() {
        assertThat(passenger().isDeleted()).isFalse();
    }

    private static User passenger() {
        return User.registerPassenger("carlos.diaz@upc.edu.pe", "hash", "Carlos Diaz", "+51987654321");
    }
}
