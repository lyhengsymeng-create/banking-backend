package com.banking_backend.service.impl;

import com.banking_backend.dto.request.DepositRequest;
import com.banking_backend.dto.request.TransferRequest;
import com.banking_backend.dto.request.WithdrawalRequest;
import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.Transaction;
import com.banking_backend.exception.InsufficientBalanceException;
import com.banking_backend.exception.InvalidTransactionException;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.exception.UnauthorizedException;
import com.banking_backend.mapper.TransactionMapper;
import com.banking_backend.repository.AccountRepository;
import com.banking_backend.repository.TransactionRepository;
import com.banking_backend.security.AuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private Account activeAccountA;
    private Account activeAccountB;

    @BeforeEach
    void setUp() {
        activeAccountA = Account.builder()
                .id(1L)
                .accountNumber("ACC0000000001")
                .balance(BigDecimal.valueOf(500))
                .status(AccountStatus.ACTIVE)
                .build();

        activeAccountB = Account.builder()
                .id(2L)
                .accountNumber("ACC0000000002")
                .balance(BigDecimal.valueOf(100))
                .status(AccountStatus.ACTIVE)
                .build();

        lenient().when(authorizationService.getAuthenticatedRole())
                .thenReturn(Role.ADMIN);

        // transactionMapper.toResponse() ត្រូវហៅជានិច្ចមុននឹង return —
        // ចាំបាច់ mock វាដើម្បីកុំឲ្យ NullPointerException ក្នុងគ្រប់ test
        lenient().when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(null);
    }

    // ===================== DEPOSIT =====================

    @Test
    @DisplayName("Should deposit successfully into an ACTIVE account")
    void shouldDepositSuccessfully() {
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));

        DepositRequest request = new DepositRequest("ACC0000000001", BigDecimal.valueOf(200), "salary");
        transactionService.deposit(request);

        // ផ្ទៀងផ្ទាត់ថា balance ត្រូវបានកែត្រឹមត្រូវ (500 + 200 = 700) មុននឹង save
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getBalance()).isEqualByComparingTo("700");

        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should reject deposit when account does not exist")
    void shouldRejectDepositWhenAccountNotFound() {
        when(accountRepository.findByAccountNumber("UNKNOWN")).thenReturn(Optional.empty());

        DepositRequest request = new DepositRequest("UNKNOWN", BigDecimal.TEN, "test");

        assertThrows(ResourceNotFoundException.class, () -> transactionService.deposit(request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject deposit when account is FROZEN")
    void shouldRejectDepositWhenAccountFrozen() {
        activeAccountA.setStatus(AccountStatus.FROZEN);
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));

        DepositRequest request = new DepositRequest("ACC0000000001", BigDecimal.TEN, "test");

        assertThrows(InvalidTransactionException.class, () -> transactionService.deposit(request));
    }

    // ===================== WITHDRAWAL =====================

    @Test
    @DisplayName("Should withdraw successfully when balance is sufficient")
    void shouldWithdrawSuccessfully() {
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));

        WithdrawalRequest request = new WithdrawalRequest("ACC0000000001", BigDecimal.valueOf(200), "rent");
        transactionService.withdraw(request);

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getBalance()).isEqualByComparingTo("300"); // 500 - 200
    }

    @Test
    @DisplayName("Should throw InsufficientBalanceException when withdrawal exceeds balance")
    void shouldRejectWithdrawalWhenInsufficientBalance() {
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));

        WithdrawalRequest request = new WithdrawalRequest("ACC0000000001", BigDecimal.valueOf(999), "test");

        assertThrows(InsufficientBalanceException.class, () -> transactionService.withdraw(request));
        verify(accountRepository, never()).save(any());
    }

    // ===================== TRANSFER =====================

    @Test
    @DisplayName("Should transfer successfully between two ACTIVE accounts")
    void shouldTransferSuccessfully() {
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));
        when(accountRepository.findByAccountNumber("ACC0000000002"))
                .thenReturn(Optional.of(activeAccountB));

        TransferRequest request = new TransferRequest(
                "ACC0000000001", "ACC0000000002", BigDecimal.valueOf(150), "gift");
        transactionService.transfer(request);

        assertThat(activeAccountA.getBalance()).isEqualByComparingTo("350"); // 500 - 150
        assertThat(activeAccountB.getBalance()).isEqualByComparingTo("250"); // 100 + 150

        verify(accountRepository, times(2)).save(any(Account.class));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should reject transfer to the same account")
    void shouldRejectTransferToSameAccount() {
        TransferRequest request = new TransferRequest(
                "ACC0000000001", "ACC0000000001", BigDecimal.TEN, "test");

        assertThrows(InvalidTransactionException.class, () -> transactionService.transfer(request));
        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("Should reject transfer when sender account is not ACTIVE")
    void shouldRejectTransferWhenSenderInactive() {
        activeAccountA.setStatus(AccountStatus.FROZEN);
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));
        when(accountRepository.findByAccountNumber("ACC0000000002"))
                .thenReturn(Optional.of(activeAccountB));

        TransferRequest request = new TransferRequest(
                "ACC0000000001", "ACC0000000002", BigDecimal.TEN, "test");

        assertThrows(InvalidTransactionException.class, () -> transactionService.transfer(request));
    }

    @Test
    @DisplayName("Should reject transfer when sender has insufficient balance")
    void shouldRejectTransferWhenInsufficientBalance() {
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));
        when(accountRepository.findByAccountNumber("ACC0000000002"))
                .thenReturn(Optional.of(activeAccountB));

        TransferRequest request = new TransferRequest(
                "ACC0000000001", "ACC0000000002", BigDecimal.valueOf(10000), "test");

        assertThrows(InsufficientBalanceException.class, () -> transactionService.transfer(request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject unsupported role when depositing")
    void shouldRejectUnsupportedRole() {
        when(authorizationService.getAuthenticatedRole()).thenReturn(null);
        when(accountRepository.findByAccountNumber("ACC0000000001"))
                .thenReturn(Optional.of(activeAccountA));

        DepositRequest request = new DepositRequest(
                "ACC0000000001", BigDecimal.TEN, "test");

        assertThrows(UnauthorizedException.class,
                () -> transactionService.deposit(request));

        assertThat(activeAccountA.getBalance()).isEqualByComparingTo("500");
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }
}

