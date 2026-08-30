package com.banking_backend.mapper;

import com.banking_backend.dto.response.TransactionResponse;
import com.banking_backend.entity.Transaction;
import org.springframework.stereotype.Component;
@Component
public class TransactionMapper {

    public TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getType().name(),
                transaction.getAmount(),
                transaction.getDescription(),
               //This uses the ternary operator.
                transaction.getSenderAccount() != null ? transaction.getSenderAccount().getAccountNumber() : null,
                transaction.getReceiverAccount() != null  ? transaction.getReceiverAccount().getAccountNumber() : null,
                transaction.getCreatedAt()
        );
    }
}
