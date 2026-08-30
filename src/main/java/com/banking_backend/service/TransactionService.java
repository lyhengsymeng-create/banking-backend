package com.banking_backend.service;

import com.banking_backend.dto.request.DepositRequest;
import com.banking_backend.dto.request.TransferRequest;
import com.banking_backend.dto.request.WithdrawalRequest;
import com.banking_backend.dto.response.TransactionResponse;

import java.util.List;

public interface TransactionService {
    TransactionResponse deposit(DepositRequest request);
    TransactionResponse withdraw(WithdrawalRequest request);
    TransactionResponse transfer(TransferRequest request);
    List<TransactionResponse> getHistory(String accountNumber);
}
