package com.banking_backend.repository;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account,Long>, JpaSpecificationExecutor<Account> {
    Optional<Account> findByAccountNumber ( String accountNumber);
    boolean existsByAccountNumber (String accountNumber);
    List<Account> findByCustomer_Id(Long customerId);
    List<Account> findByStatus(AccountStatus status);


}
