package com.fintech.banking.repository;

import com.fintech.banking.model.Account;
import com.fintech.banking.model.enums.AccountStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface AccountRepository {
   Account save(Account account);
   Optional<Account> findById(long id);
   Optional<Account> findByNumber(String accountNumber);
   List<Account> findByCustomerId(long customerId);
   Optional<Account> findByIdForUpdate(Connection connection, long id);
   void updateBalance(Connection connection,long id, BigDecimal amount);
   void updateStatus(Connection connection,long id,AccountStatus newStatus);
}
