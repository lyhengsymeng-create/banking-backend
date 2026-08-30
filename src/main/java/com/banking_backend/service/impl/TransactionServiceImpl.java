package com.banking_backend.service.impl;

import com.banking_backend.dto.request.DepositRequest;
import com.banking_backend.dto.request.TransferRequest;
import com.banking_backend.dto.request.WithdrawalRequest;
import com.banking_backend.dto.response.TransactionResponse;
import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.Transaction;
import com.banking_backend.entity.TransactionType;
import com.banking_backend.exception.InsufficientBalanceException;
import com.banking_backend.exception.InvalidTransactionException;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.mapper.TransactionMapper;
import com.banking_backend.repository.AccountRepository;
import com.banking_backend.repository.TransactionRepository;
import com.banking_backend.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;


// This class contains business logi
@Service
// Lombok automatically generates a constructor
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;

    @Override
    @Transactional
    public TransactionResponse deposit(DepositRequest request) {
        Account account = accountRepository.findByAccountNumber(request.accountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found: " + request.accountNumber()));

        validateActive(account);

        account.setBalance(account.getBalance().add(request.amount()));
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .transactionReference(newReference())
                .type(TransactionType.DEPOSIT)
                .amount(request.amount())
                .description(request.description())
                .receiverAccount(account) // deposit don't sender
                .build();

        return transactionMapper.toResponse(transactionRepository.save(transaction));
    }

    @Override
    @Transactional
    public TransactionResponse withdraw(WithdrawalRequest request) {
        Account account = accountRepository.findByAccountNumber(request.accountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found: " + request.accountNumber()));

        validateActive(account);
        validateSufficientBalance(account, request.amount());

        account.setBalance(account.getBalance().subtract(request.amount()));
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .transactionReference(newReference())
                .type(TransactionType.WITHDRAWAL)
                .amount(request.amount())
                .description(request.description())
                .senderAccount(account) // withdrawal don't receiver
                .build();

        return transactionMapper.toResponse(transactionRepository.save(transaction));
    }



    @Override
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        if (request.senderAccountNumber().equals(request.receiverAccountNumber())) {
            throw new InvalidTransactionException("Sender and receiver account cannot be the same");
        }

        Account sender = accountRepository.findByAccountNumber(request.senderAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sender account not found: " + request.senderAccountNumber()));
        Account receiver = accountRepository.findByAccountNumber(request.receiverAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Receiver account not found: " + request.receiverAccountNumber()));

        validateActive(sender);
        validateActive(receiver);
        validateSufficientBalance(sender, request.amount());

        sender.setBalance(sender.getBalance().subtract(request.amount()));
        receiver.setBalance(receiver.getBalance().add(request.amount()));
        accountRepository.save(sender);
        accountRepository.save(receiver);

        Transaction transaction = Transaction.builder()
                .transactionReference(newReference())
                .type(TransactionType.TRANSFER)
                .amount(request.amount())
                .description(request.description())
                .senderAccount(sender)
                .receiverAccount(receiver)
                .build();

        return transactionMapper.toResponse(transactionRepository.save(transaction));
    }

    @Override
    public List<TransactionResponse> getHistory(String accountNumber) {
        if (!accountRepository.existsByAccountNumber(accountNumber)) {
            throw new ResourceNotFoundException("Account not found: " + accountNumber);
        }
        return transactionRepository.findByAccountNumber(accountNumber).stream()
                .map(transactionMapper::toResponse)
                .toList();
    }

    // Private helper methods — protect code dubplicat

    private void validateActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidTransactionException(
                    "Account " + account.getAccountNumber() + " is not ACTIVE (status: "
                            + account.getStatus() + ")");
        }
    }

    private void validateSufficientBalance(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance in account " + account.getAccountNumber());
        }
    }

    private String newReference() {
        return "TXN-" + UUID.randomUUID();
    }
}

