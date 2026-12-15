package com.banking_backend.repository;

import com.banking_backend.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;


public interface TransactionRepository  extends JpaRepository <Transaction,Long> , JpaSpecificationExecutor<Transaction>{
    Optional<Transaction> findByTransactionReference (String reference);
    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN t.senderAccount sender
            LEFT JOIN t.receiverAccount receiver
            WHERE sender.accountNumber = :accountNumber
               OR receiver.accountNumber = :accountNumber
            ORDER BY t.createdAt DESC
            """)
    List<Transaction> findByAccountNumber(
            @Param("accountNumber") String accountNumber);

}
