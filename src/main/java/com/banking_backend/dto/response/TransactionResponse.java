package com.banking_backend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse (
        Long id,
        String transactionReference,
        String type,
        BigDecimal amount,
        String description,
        String senderAccountNumber,
        String receiverAccountNumber,
        LocalDateTime createdAt

){}
