package com.fundatech.shareway.drivermanagement.application;

/**
 * Fields the user wants to replace on their profile. A {@code null} means the field stays as it is, so the
 * caller can send only the ones that actually changed. The controller rejects a command where both fields
 * are null before the service is called.
 */
public record UpdateProfileCommand(String fullName, String phone) {
}
