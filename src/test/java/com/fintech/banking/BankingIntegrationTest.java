package com.fintech.banking;

import com.fintech.banking.config.DatabaseConfig;
import com.fintech.banking.exception.InsufficientFundsException;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.AccountStatement;
import com.fintech.banking.model.Customer;
import com.fintech.banking.model.enums.OperationType;
import com.fintech.banking.repository.jdbc.JDBCAccountRepository;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;
import com.fintech.banking.repository.jdbc.JDBCOperationRepository;
import com.fintech.banking.service.ServiceAccount;
import com.fintech.banking.service.ServiceCustomer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class BankingIntegrationTest {
    private ServiceCustomer serviceCustomer;
    private ServiceAccount serviceAccount;
    private JDBCAccountRepository accountRepository;

    @BeforeAll
    static void initDatabase() {
        DatabaseConfig.migrate();
    }

    @BeforeEach
    void setUp() throws SQLException {
        DataSource dataSource = DatabaseConfig.getDataSource();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE operations, accounts, customers RESTART IDENTITY CASCADE");
        }

        JDBCCustomerRepository customerRepository = new JDBCCustomerRepository(dataSource);
        accountRepository = new JDBCAccountRepository(dataSource);
        JDBCOperationRepository operationRepository = new JDBCOperationRepository(dataSource);

        serviceCustomer = new ServiceCustomer(customerRepository);
        serviceAccount = new ServiceAccount(dataSource, accountRepository, operationRepository, customerRepository);
    }

    @Test
    void fullAccountLifecycle_shouldPersistInDatabaseAndBuildStatement() {
        Customer customer = serviceCustomer.registerClient("Алексей Смирнов", "alexey@test.ru");
        assertNotNull(customer.id());

        Account account = serviceAccount.createAccount(customer.id());
        assertNotNull(account.id());

        serviceAccount.deposit(new BigDecimal("1000.00"), account.accountNumber());
        serviceAccount.withdrawal(new BigDecimal("350.00"), account.accountNumber());

        Account updated = accountRepository.findByNumber(account.accountNumber()).orElseThrow();
        assertEquals(new BigDecimal("650.00"), updated.balance());

        AccountStatement statement = serviceAccount.extract(
                OffsetDateTime.now().minusMinutes(5),
                OffsetDateTime.now().plusMinutes(5),
                account.accountNumber()
        );
        assertEquals(2, statement.operations().size());
        assertEquals(new BigDecimal("1000.00"), statement.totalsByType().get(OperationType.DEPOSIT));
        assertEquals(new BigDecimal("350.00"), statement.totalsByType().get(OperationType.WITHDRAW));
    }

    @Test
    void transfer_shouldUpdateBothBalancesAndRecordOperations() {
        Customer c1 = serviceCustomer.registerClient("Отправитель", "sender@test.ru");
        Customer c2 = serviceCustomer.registerClient("Получатель", "receiver@test.ru");

        Account from = serviceAccount.createAccount(c1.id());
        Account to = serviceAccount.createAccount(c2.id());

        serviceAccount.deposit(new BigDecimal("2000.00"), from.accountNumber());
        serviceAccount.transfer(new BigDecimal("750.00"), from.accountNumber(), to.accountNumber());

        Account updatedFrom = accountRepository.findByNumber(from.accountNumber()).orElseThrow();
        Account updatedTo = accountRepository.findByNumber(to.accountNumber()).orElseThrow();

        assertEquals(new BigDecimal("1250.00"), updatedFrom.balance());
        assertEquals(new BigDecimal("750.00"), updatedTo.balance());
    }

    @Test
    void transfer_shouldRollback_whenInsufficientFunds() {
        Customer c1 = serviceCustomer.registerClient("Клиент 1", "c1@test.ru");
        Customer c2 = serviceCustomer.registerClient("Клиент 2", "c2@test.ru");

        Account from = serviceAccount.createAccount(c1.id());
        Account to = serviceAccount.createAccount(c2.id());

        serviceAccount.deposit(new BigDecimal("100.00"), from.accountNumber());

        assertThrows(InsufficientFundsException.class,
                () -> serviceAccount.transfer(new BigDecimal("900.00"), from.accountNumber(), to.accountNumber()));

        Account unchangedFrom = accountRepository.findByNumber(from.accountNumber()).orElseThrow();
        Account unchangedTo = accountRepository.findByNumber(to.accountNumber()).orElseThrow();

        assertEquals(new BigDecimal("100.00"), unchangedFrom.balance());
        assertEquals(new BigDecimal("0.00"), unchangedTo.balance());
    }
}
