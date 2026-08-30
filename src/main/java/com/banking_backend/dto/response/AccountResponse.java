package com.banking_backend.dto.response;

 import java.math.BigDecimal;

public record AccountResponse (
            Long id,
            String accountNumber,
            String accountType,
            BigDecimal balance,
            String status,
            Long customerId ) {

}

