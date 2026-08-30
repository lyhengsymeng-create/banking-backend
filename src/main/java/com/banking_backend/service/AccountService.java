package com.banking_backend.service;

import com.banking_backend.dto.request.AccountRequest;
import com.banking_backend.dto.response.AccountResponse;
import com.banking_backend.entity.AccountStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;


public interface AccountService {
    AccountResponse open(AccountRequest request);
    AccountResponse getById(Long id);
    AccountResponse getByAccountNumber (String accountNumber);
    Page<AccountResponse> getAll(AccountStatus status , Pageable  pageable);
    AccountResponse freeze(Long id);
    AccountResponse activate (Long id);


}
