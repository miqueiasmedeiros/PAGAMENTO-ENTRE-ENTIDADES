package com.payment.repositories;


import com.payment.domain.transaction.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ITransactionRepo extends JpaRepository<Transaction, Long> {
}
