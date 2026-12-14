
package com.banking_backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStaffRequest(

    @NotBlank(message = "Username is required") @Size(min = 4, max = 30, message = "Username must be between 4 and 30 characters") String username,

    @NotBlank(message = "Email is required") @Email(message = "Email must be valid") String email,

    @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password

) {}
