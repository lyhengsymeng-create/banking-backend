package com.banking_backend.service.impl;

import com.banking_backend.dto.request.AccountRequest;
import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.AccountType;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.exception.UnauthorizedException;
import com.banking_backend.mapper.AccountMapper;
import com.banking_backend.repository.AccountRepository;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.security.AuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import java.math.BigDecimal;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceimplTest {
    // Create fake dependency
    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private AuthorizationService authorizationService;
    //inject mocks into real class
    @InjectMocks
    private AccountServiceImpl accountService;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = Customer.builder().id(1L).firstName("Sok").lastName("Dara").build();
        when(authorizationService.getAuthenticatedRole()).thenReturn(Role.ADMIN);
    }

    @Test
    @DisplayName("Should open a new account with zero balance and ACTIVE status")
    void shouldOpenAccountSuccessfully() {
        // when() define fake behavior
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(accountRepository.existsByAccountNumber(any())).thenReturn(false);//thenReturn Define what mock returns
        lenient().when(accountMapper.toResponse(any(Account.class))).thenReturn(null);

        AccountRequest request = new AccountRequest(1L, AccountType.SAVINGS);
        accountService.open(request);

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());

        Account saved = captor.getValue();
        assertThat(saved.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(saved.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(saved.getAccountType()).isEqualTo(AccountType.SAVINGS);
        assertThat(saved.getCustomer()).isEqualTo(customer);
    }

    @Test
    @DisplayName("Should reject opening an account for a non-existent customer")
    void shouldRejectOpenAccountWhenCustomerNotFound() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        AccountRequest request = new AccountRequest(99L, AccountType.CHECKING);

        assertThrows(ResourceNotFoundException.class, () -> accountService.open(request));
        //  verify() Don't complain about unused stubbing
        // never()Check method was never called
        //any()  Accept any argument
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should freeze an ACTIVE account")
    void shouldFreezeAccount() {
        Account account = Account.builder().id(5L).status(AccountStatus.ACTIVE).build();
        when(accountRepository.findById(5L)).thenReturn(Optional.of(account));
        lenient().when(accountMapper.toResponse(any(Account.class))).thenReturn(null);

        accountService.freeze(5L);

        assertThat(account.getStatus()).isEqualTo(AccountStatus.FROZEN);
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("Should activate a FROZEN account")
    void shouldActivateAccount() {
        Account account = Account.builder().id(5L).status(AccountStatus.FROZEN).build();
        when(accountRepository.findById(5L)).thenReturn(Optional.of(account));
        lenient().when(accountMapper.toResponse(any(Account.class))).thenReturn(null);

        accountService.activate(5L);

        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should throw when freezing a non-existent account")
    void shouldRejectFreezeWhenAccountNotFound() {
        when(accountRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> accountService.freeze(404L));
    }

    @Test
    @DisplayName("Should reject account listing for an unsupported role")
    void shouldRejectAccountListingForUnsupportedRole() {
        when(authorizationService.getAuthenticatedRole()).thenReturn(null);

        assertThrows(UnauthorizedException.class,
                () -> accountService.getAll(null, PageRequest.of(0, 10)));

        verify(accountRepository, never()).findAll(
                any(Specification.class), any(PageRequest.class));
    }
}

