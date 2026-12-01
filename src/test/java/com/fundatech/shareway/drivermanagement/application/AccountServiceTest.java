package com.fundatech.shareway.drivermanagement.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.EmergencyContact;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.repository.DriverAvailabilityRepository;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AccountServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final DriverAvailabilityRepository availabilityRepository = mock(DriverAvailabilityRepository.class);
    private final PasswordChangeNotifier passwordChangeNotifier = mock(PasswordChangeNotifier.class);
    private final AccountService service = new AccountService(userRepository, passwordEncoder,
            availabilityRepository, passwordChangeNotifier);

    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        user = User.registerPassenger("ana.torres@upc.edu.pe", "current-hash", "Ana Torres", "+51987654321");
        userId = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void updateProfileReplacesOnlyTheFieldsGiven() {
        User updated = service.updateProfile(userId, new UpdateProfileCommand("Ana M. Torres", null));

        assertThat(updated.getFullName()).isEqualTo("Ana M. Torres");
        assertThat(updated.getPhone()).isEqualTo("+51987654321");
        verify(userRepository).save(user);
    }

    @Test
    void updateProfileRejectsADeletedAccount() {
        markDeleted(user);

        assertThatThrownBy(() -> service.updateProfile(userId, new UpdateProfileCommand("x", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void changePasswordHashesTheNewPasswordAndSendsTheNotice() {
        when(passwordEncoder.matches("Secret123", "current-hash")).thenReturn(true);
        when(passwordEncoder.matches("Nueva456!", "current-hash")).thenReturn(false);
        when(passwordEncoder.encode("Nueva456!")).thenReturn("new-hash");

        service.changePassword(userId, "Secret123", "Nueva456!");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
        verify(passwordChangeNotifier).notifyPasswordChanged("ana.torres@upc.edu.pe", "Ana Torres");
    }

    @Test
    void changePasswordRejectsAnIncorrectCurrentPassword() {
        when(passwordEncoder.matches("WrongPwd1", "current-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(userId, "WrongPwd1", "Nueva456!"))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userRepository, never()).save(any());
        verify(passwordChangeNotifier, never()).notifyPasswordChanged(anyString(), anyString());
    }

    @Test
    void changePasswordRejectsANewPasswordEqualToTheCurrentOne() {
        when(passwordEncoder.matches("Secret123", "current-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(userId, "Secret123", "Secret123"))
                .isInstanceOf(PasswordUnchangedException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void changePasswordSucceedsEvenWhenTheNotifierThrows() {
        when(passwordEncoder.matches("Secret123", "current-hash")).thenReturn(true);
        when(passwordEncoder.matches("Nueva456!", "current-hash")).thenReturn(false);
        when(passwordEncoder.encode("Nueva456!")).thenReturn("new-hash");
        doThrow(new RuntimeException("Brevo is down")).when(passwordChangeNotifier)
                .notifyPasswordChanged(anyString(), anyString());

        service.changePassword(userId, "Secret123", "Nueva456!");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
    }

    @Test
    void deleteAccountAnonymizesAndClearsDriverAvailability() {
        user.registerAsDriver("Q12345678", new EmergencyContact("Rosa Diaz", "+51911222333", "Mother"));
        when(passwordEncoder.matches("Secret123", "current-hash")).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("anon-hash");

        service.deleteAccount(userId, "Secret123");

        assertThat(user.isDeleted()).isTrue();
        assertThat(user.getEmail()).isEqualTo("deleted+" + userId + "@shareway.invalid");
        assertThat(user.getLicenseNumber()).isNull();
        verify(availabilityRepository).deleteAllByDriverId(userId);
        verify(userRepository).save(user);
    }

    @Test
    void deleteAccountSkipsAvailabilityForAPassenger() {
        when(passwordEncoder.matches("Secret123", "current-hash")).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("anon-hash");

        service.deleteAccount(userId, "Secret123");

        verify(availabilityRepository, never()).deleteAllByDriverId(any());
    }

    @Test
    void deleteAccountRejectsAnIncorrectPassword() {
        when(passwordEncoder.matches("WrongPwd1", "current-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.deleteAccount(userId, "WrongPwd1"))
                .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteAccountRefusesAdminAccounts() {
        User admin = User.createAdmin("admin@shareway.pe", "current-hash", "Admin", "+51900000000");
        UUID adminId = UUID.randomUUID();
        ReflectionTestUtils.setField(admin, "id", adminId);
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.deleteAccount(adminId, "Secret123"))
                .isInstanceOf(AdminAccountDeletionException.class);

        // The password check never runs: an admin may not delete the account whatever the password.
        verify(passwordEncoder, never()).matches(eq("Secret123"), anyString());
        verify(userRepository, never()).save(any());
    }

    private static void markDeleted(User user) {
        user.delete("deleted+x@shareway.invalid", "x", java.time.Instant.now());
    }
}
