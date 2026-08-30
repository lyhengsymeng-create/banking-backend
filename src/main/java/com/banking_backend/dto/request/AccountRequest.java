package com.banking_backend.dto.request;

import com.banking_backend.entity.AccountType;
import jakarta.validation.constraints.NotNull;

public record AccountRequest(
        @NotNull(message = "Customer id is required")
        Long customerId,

        @NotNull(message = "Account type is required")
        AccountType accountType
) {}
