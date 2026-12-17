package com.fintech.banking.service;

import com.fintech.banking.exception.AccountBlockedException;
import com.fintech.banking.exception.BankingBusinessException;
import com.fintech.banking.exception.EntityNotFoundException;
import com.fintech.banking.exception.InsufficientFundsException;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.Operation;
import com.fintech.banking.model.enums.AccountStatus;
import com.fintech.banking.repository.jdbc.JDBCAccountRepository;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;
import com.fintech.banking.repository.jdbc.JDBCOperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ServiceAccountTest {

    @Mock
    private Connection connection;

    @Mock
    private DataSource dataSource;

    @Mock
    private JDBCOperationRepository operationRepository;

    @Mock
    private JDBCAccountRepository accountRepository;

    @Mock
    private JDBCCustomerRepository customerRepository;

    private ServiceAccount serviceAccount;

    @BeforeEach
    void setUp() throws SQLException {
        lenient().when(dataSource.getConnection()).thenReturn(connection);
        serviceAccount = new ServiceAccount(dataSource,accountRepository,operationRepository,customerRepository);
    }

    @Test
    void shouldExceptionWhenCustomerNotFoundCreateAccount(){
        when(customerRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,()->serviceAccount.createAccount(99));

        verify(accountRepository,never()).save(any());
    }

    @Test
    void shouldIncBalanceCorrectlyOnDeposit(){
        Account account = new Account(1L, 10L, "40817810000000000001",
                new BigDecimal("1000.00"), "RUB", AccountStatus.ACTIVE, OffsetDateTime.now());
        when(accountRepository.findByNumber("40817810000000000001")).thenReturn(Optional.of(account));
        when(accountRepository.findByIdForUpdate(connection,account.id())).thenReturn(Optional.of(account));

        serviceAccount.deposit(new BigDecimal("250.50"),account.accountNumber());

        verify(accountRepository).updateBalance(connection,account.id(),new BigDecimal("1250.50"));
        verify(operationRepository).save(eq(connection), any(Operation.class));
    }

    @Test
    void shouldThrowExceptionWhenInsufficientFundsOnWithdrawal() {
        Account account = new Account(1L, 10L, "40817810000000000001",
                new BigDecimal("300.00"), "RUB", AccountStatus.ACTIVE, OffsetDateTime.now());

        when(accountRepository.findByNumber(account.accountNumber())).thenReturn(Optional.of(account));
        when(accountRepository.findByIdForUpdate(connection,account.id())).thenReturn(Optional.of(account));

        assertThrows(InsufficientFundsException.class,()-> serviceAccount.withdrawal(new BigDecimal("500.00"),account.accountNumber()));

        verify(accountRepository,never()).updateBalance(any(),anyLong(),any());
        verify(operationRepository,never()).save(any(),any());
    }

    @Test
    void shouldThrowExceptionWhenAccountIsBlockedOnDeposit() {
        Account blockedAccount = new Account(1L, 10L, "40817810000000000001",
                new BigDecimal("1000.00"), "RUB", AccountStatus.BLOCKED, OffsetDateTime.now());

        when(accountRepository.findByNumber(blockedAccount.accountNumber())).thenReturn(Optional.of(blockedAccount));
        when(accountRepository.findByIdForUpdate(connection,blockedAccount.id())).thenReturn(Optional.of(blockedAccount));

        assertThrows(AccountBlockedException.class,()-> serviceAccount.deposit(new BigDecimal("200.00"),blockedAccount.accountNumber()));

        verify(accountRepository,never()).updateBalance(any(),anyLong(),any());
        verify(operationRepository,never()).save(any(),any());
    }

    @Test
    void shouldThrowExceptionWhenTransferToSameAccount() {
        assertThrows(BankingBusinessException.class,
                () -> serviceAccount.transfer(new BigDecimal("100.00"), "40817810000000000001", "40817810000000000001"));

        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldThrowExceptionWhenInsufficientFundsOnTransfer() {
        Account from = new Account(1L, 10L, "ACC-001", new BigDecimal("100.00"), "RUB", AccountStatus.ACTIVE, OffsetDateTime.now());
        Account to = new Account(2L, 11L, "ACC-002", new BigDecimal("500.00"), "RUB", AccountStatus.ACTIVE, OffsetDateTime.now());

        when(accountRepository.findByNumber(from.accountNumber())).thenReturn(Optional.of(from));
        when(accountRepository.findByNumber(to.accountNumber())).thenReturn(Optional.of(to));
        when(accountRepository.findByIdForUpdate(connection,from.id())).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(connection, to.id())).thenReturn(Optional.of(to));

        assertThrows(InsufficientFundsException.class,()->serviceAccount.transfer(new BigDecimal("500.00"),from.accountNumber(),to.accountNumber()));

        verify(accountRepository,never()).updateBalance(any(),anyLong(),any());
        verify(operationRepository,never()).save(any(),any());
    }
}
