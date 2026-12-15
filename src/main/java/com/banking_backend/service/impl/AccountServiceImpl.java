package com.banking_backend.service.impl;

import com.banking_backend.dto.request.AccountRequest;
import com.banking_backend.dto.response.AccountResponse;
import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.exception.UnauthorizedException;
import com.banking_backend.mapper.AccountMapper;
import com.banking_backend.repository.AccountRepository;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.security.AuthorizationService;
import com.banking_backend.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final AccountMapper accountMapper;
    private final AuthorizationService authorizationService;

    public AccountResponse open(AccountRequest request) {
        Role role = authorizationService.getAuthenticatedRole();
        Customer customer;

        if (role == Role.CUSTOMER) {
            customer = authorizationService.getAuthenticatedCustomer();
            if (!customer.getId().equals(request.customerId())) {
                throw new UnauthorizedException(
                        "Customers can only open accounts for themselves");
            }
        } else if (role == Role.ADMIN || role == Role.STAFF) {
            customer = customerRepository.findById(request.customerId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Customer not found with id: " + request.customerId()));
        } else {
            throw new UnauthorizedException(
                    "Only ADMIN, STAFF, or CUSTOMER can open accounts");
        }

        //Ensure that the new account number is not duplicated.
        String accountNumber;
        do {

                accountNumber = "ACC" + System.currentTimeMillis();


        } while (accountRepository.existsByAccountNumber(accountNumber));
        // this is builder pattern
        Account account = Account.builder()
                .accountNumber(accountNumber)
                .accountType(request.accountType())
                .balance(BigDecimal.ZERO) // start balance from 0.00
                .status(AccountStatus.ACTIVE)
                .customer(customer)
                .build();

        return accountMapper.toResponse(accountRepository.save(account));
    }

    @Override
    public AccountResponse getById(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));

        requireAccountAccess(account);

        return accountMapper.toResponse(account);
    }

    @Override
    public AccountResponse getByAccountNumber(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with number: " + accountNumber));

        requireAccountAccess(account);

        return accountMapper.toResponse(account);
    }
    @Override
    public Page<AccountResponse> getAll(AccountStatus status, Pageable pageable) {
        Specification<Account> spec = null;
        if (status != null) {
            spec = (root, query, cb) -> cb.equal(root.get("status"), status);
        }

        Role role = authorizationService.getAuthenticatedRole();
        if (role == Role.CUSTOMER) {
            Customer customer = authorizationService.getAuthenticatedCustomer();
            Specification<Account> customerSpec =
                    (root, query, cb) -> cb.equal(
                            root.get("customer").get("id"), customer.getId());
            spec = spec == null ? customerSpec : spec.and(customerSpec);
        } else if (role != Role.ADMIN && role != Role.STAFF) {
            throw new UnauthorizedException(
                    "Only ADMIN, STAFF, or CUSTOMER can list accounts");
        }

        return accountRepository.findAll(spec, pageable).map(accountMapper::toResponse);
    }

    @Override
    @Transactional
    public AccountResponse freeze(Long id) {
        requireOperationalRole();

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));
        account.setStatus(AccountStatus.FROZEN);//change active -> frozen
        return accountMapper.toResponse(accountRepository.save(account)); //Convert and return
    }

    @Override
    @Transactional
    public AccountResponse activate(Long id) {
        requireOperationalRole();

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));
        account.setStatus(AccountStatus.ACTIVE);
        return accountMapper.toResponse(accountRepository.save(account));
    }

    private void requireAccountAccess(Account account) {
        Role role = authorizationService.getAuthenticatedRole();
        if (role == Role.ADMIN || role == Role.STAFF) {
            return;
        }

        if (role == Role.CUSTOMER && authorizationService.owns(account)) {
            return;
        }

        throw new UnauthorizedException("You do not have access to this account");
    }

    private void requireOperationalRole() {
        Role role = authorizationService.getAuthenticatedRole();
        if (role != Role.ADMIN && role != Role.STAFF) {
            throw new UnauthorizedException(
                    "Only ADMIN or STAFF can perform this operation");
        }
    }
}
