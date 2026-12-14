
package com.banking_backend.dto.response;

public record StaffResponse(
        Long id,
        String username,
        String email,
        String role,
        boolean enabled
) {
}
