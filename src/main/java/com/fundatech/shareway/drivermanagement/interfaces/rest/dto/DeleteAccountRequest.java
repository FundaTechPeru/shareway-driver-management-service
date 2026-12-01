package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code POST /api/v1/users/me/deletion}. The password is the owner's current one, which the service
 * verifies before anonymizing the row. {@code POST} on a subresource is used (not {@code DELETE} with a body)
 * because some proxies and HTTP clients drop the body of a {@code DELETE}.
 */
public record DeleteAccountRequest(
        @NotBlank
        String password) {
}
