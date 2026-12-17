package com.fintech.banking.service;

import com.fintech.banking.exception.*;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.AccountStatement;
import com.fintech.banking.model.Operation;
import com.fintech.banking.model.enums.AccountStatus;
import com.fintech.banking.model.enums.OperationType;
import com.fintech.banking.repository.jdbc.JDBCAccountRepository;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;
import com.fintech.banking.repository.jdbc.JDBCOperationRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

/** Account save(Account account);
 Optional<Account> findById(long id);
 Optional<Account> findByNumber(String accountNumber);
 List<Account> findByCustomerId(long customerId);
 Optional<Account> findByIdForUpdate(Connection connection, long id);
 void updateBalance(Connection connection,long id, BigDecimal amount);
 void updateStatus(Connection connection,long id,AccountStatus newStatus);*/
public class ServiceAccount {
    BigDecimal MAX_NUMERIC_19_2 = new BigDecimal("99999999999999999.99");

    private final DataSource dataSource;
    private final JDBCOperationRepository operationRepository;
    private final JDBCAccountRepository accountRepository;
    private final JDBCCustomerRepository customerRepository;

    public ServiceAccount(DataSource source, JDBCAccountRepository repository, JDBCOperationRepository operationRepository, JDBCCustomerRepository customerRepository){
        this.accountRepository = repository;
        this.customerRepository = customerRepository;
        this.operationRepository = operationRepository;
        this.dataSource = source;
    }

    public Account createAccount(long customerId) {
        if (customerId == 0) {
            throw new BankingBusinessException("Передан пустой id ");
        }
        if (customerRepository.findById(customerId).isEmpty()) {
            throw new EntityNotFoundException("Клиент с таким Id уже есть в базе.");
        }

        String accNums = generatorNums();
        Account newAccount = new Account(null, customerId, accNums, new BigDecimal("0.00"), "RUB", AccountStatus.ACTIVE, null);

        return accountRepository.save(newAccount);
    }
//Счёт и интервал [from, to); сортировка по created_at, затем id. Показать
//суммы по типам и список операций.
    public AccountStatement extract(OffsetDateTime from, OffsetDateTime to, String accNum){
        if (from == null || to == null || from.isAfter(to)){
            throw new BankingBusinessException("Невалидные параметры дат.");
        }
        if (accNum == null || accNum.isBlank()){
            throw new BankingBusinessException("Невалидный параметр номера счета.");
        }
        Account account = accountRepository.findByNumber(accNum).orElseThrow(()->new EntityNotFoundException("Счет не найден в базе."));

                List<Operation> operations = operationRepository.findByAccountIdAndPeriod(account.id(),from,to);
                Map<OperationType,BigDecimal>mapByTotalOperations  = operations.stream().collect(Collectors.toMap(Operation::operationType,Operation::amount, BigDecimal::add));

                return new AccountStatement(account,from,to,mapByTotalOperations,operations);
    }

    public void stateBlocked(String accNum){
        if (accNum == null || accNum.isBlank()){
            throw new BankingBusinessException("Невалидные параметры");
        }

        Account account = accountRepository.findByNumber(accNum).orElseThrow(()->new EntityNotFoundException("Счет не найден."));


        try (Connection connection = dataSource.getConnection()){
            connection.setAutoCommit(false);
            try {
                accountRepository.findByIdForUpdate(connection,account.id());
                Account forUpdate = accountRepository.findByNumber(accNum).orElseThrow(()->new EntityNotFoundException("Счет не найден."));
                if (forUpdate.status().equals(AccountStatus.BLOCKED)){
                    connection.commit();
                    return;
                }
                accountRepository.updateStatus(connection,forUpdate.id(),AccountStatus.BLOCKED);
                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }finally {
                connection.setAutoCommit(true);
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка операции блокировки.",e);
        }
    }

    public void transfer(BigDecimal amount,String from, String to){
        if (from == null || to == null || from.isBlank() || to.isBlank()){
            throw new BankingBusinessException("Невалидные параметры отправителя/получателя.");
        }

        if (from.trim().equals(to.trim())) {
            throw new BankingBusinessException("Счет получателя должен отличаться.");
        }

        validateAmount(amount);

        if (accountRepository.findByNumber(from).isEmpty() || accountRepository.findByNumber(to).isEmpty()){
            throw new EntityNotFoundException("В базе не найден счет отправителя/получателя.");
        }

        Account accFrom = accountRepository.findByNumber(from).orElseThrow(() -> new EntityNotFoundException("Счет не найден."));
        Account accTo = accountRepository.findByNumber(to).orElseThrow(() -> new EntityNotFoundException("Счет не найден."));


        try(Connection connection = dataSource.getConnection()){
            connection.setAutoCommit(false);
            try {

                long min = Math.min(accFrom.id(),accTo.id());
                long max = Math.max(accFrom.id(),accTo.id());

                Account fLock = accountRepository.findByIdForUpdate(connection, min).orElseThrow(()->new EntityNotFoundException("Account not found."));
                Account sLock = accountRepository.findByIdForUpdate(connection, max).orElseThrow(()->new EntityNotFoundException("Account not found."));

                Account fromTransfer = accFrom.id().equals(min) ? fLock : sLock;
                Account toTransfer = accTo.id().equals(min) ? fLock : sLock;

                if (fromTransfer.status().equals(AccountStatus.BLOCKED) || toTransfer.status().equals(AccountStatus.BLOCKED)) {
                    throw new AccountBlockedException("Перевод не может быть выполнен. Причина: Blocked");
                }

                if (fromTransfer.balance().compareTo(amount) < 0) {
                    throw new InsufficientFundsException("Средств не достаточно. ");
                }

                BigDecimal out = fromTransfer.balance().subtract(amount);
                BigDecimal in = toTransfer.balance().add(amount);

                if (in.compareTo(MAX_NUMERIC_19_2) > 0){
                    throw new BankingBusinessException("Итоговый баланс получателя вышел за пределы допустимого значения.");
                }

                accountRepository.updateBalance(connection, fromTransfer.id(), out);
                accountRepository.updateBalance(connection, toTransfer.id(), in);

                UUID uuid = UUID.randomUUID();
                Operation outOp = new Operation(null, accFrom.id(), OperationType.TRANSFER_OUT, amount, uuid, null);
                Operation inOP = new Operation(null, accTo.id(), OperationType.TRANSFER_IN, amount, uuid, null);
                operationRepository.saveAllBatch(connection,List.of(outOp,inOP));

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }finally {
                connection.setAutoCommit(true);
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка выполнения перевода",e);
        }
    }

    public void withdrawal(BigDecimal amount,String accountNumber){
        validateAmount(amount);
        if (accountNumber == null || accountNumber.isBlank()){
            throw new BankingBusinessException("Переданный параметр номер счета - null");
        }

        Account account = accountRepository.findByNumber(accountNumber).orElseThrow(()-> new EntityNotFoundException("Аккаунт не найден."));
        try(Connection connection = dataSource.getConnection()){
            connection.setAutoCommit(false);
            try {
                Account forUpdate = accountRepository.findByIdForUpdate(connection,account.id()).orElseThrow(()->new EntityNotFoundException("Аккаунт не найден"));
                if (!forUpdate.status().equals(AccountStatus.ACTIVE)){
                    throw new AccountBlockedException("Снятие ограничено блокировкой.");
                }
                if (forUpdate.balance().compareTo(amount) < 0){
                    throw new BankingBusinessException("Сумма недостаточная для снятия.");
                }

                BigDecimal newBalance = forUpdate.balance().subtract(amount);
                accountRepository.updateBalance(connection,forUpdate.id(),newBalance);
                operationRepository.save(connection,new Operation(null,forUpdate.id(),OperationType.WITHDRAW,amount,null,null));
                connection.commit();
            }catch (Exception e){
                connection.rollback();
                throw e;
            }finally {
                connection.setAutoCommit(true);
            }

        }catch (SQLException e){
            throw new DataSqlException("Ошибка списания",e);
        }
    }

    public void deposit(BigDecimal amount, String accountNumber) {
        validateAmount(amount);

        if (accountNumber == null || accountNumber.isBlank()){
            throw new BankingBusinessException("Номер счета не может быть пустым.");
        }

        Account account = accountRepository.findByNumber(accountNumber).orElseThrow(()->new EntityNotFoundException("Такого аккаунта в базе нет."));

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Account forUpdate = accountRepository.findByIdForUpdate(connection, account.id())
                        .orElseThrow(() -> new EntityNotFoundException("Аккаунт не найден."));

                if (forUpdate.status() != AccountStatus.ACTIVE) {
                    throw new AccountBlockedException("Пополнение заблокированного аккаунта невозможно.");
                }

                BigDecimal newBalance = forUpdate.balance().add(amount);
                if (newBalance.compareTo(MAX_NUMERIC_19_2) > 0) {
                    throw new BankingBusinessException("Итоговый баланс за пределами допустимых размеров.");
                }

                accountRepository.updateBalance(connection, forUpdate.id(), newBalance);
                operationRepository.save(connection, new Operation(
                        null, forUpdate.id(), OperationType.DEPOSIT, amount, null, null
                ));

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataSqlException("Ошибка пополнения счета.", e);
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new BankingBusinessException("Сумма операции не может быть null.");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingBusinessException("Сумма операции должна быть больше 0.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BankingBusinessException("Сумма не может содержать более 2 знаков после запятой: " + amount);
        }
        if (amount.compareTo(MAX_NUMERIC_19_2) > 0) {
            throw new BankingBusinessException("Сумма превышает предел NUMERIC(19,2).");
        }
    }

    public List<Account> allAccountNumbers(long customerId){
        if (customerRepository.findById(customerId).isEmpty()) {
        throw new EntityNotFoundException("Клиент с ID=" + customerId + " не найден.");
    }
        return accountRepository.findByCustomerId(customerId);
    }

    public Account findById(long id){
        return accountRepository.findById(id).orElseThrow(()-> new EntityNotFoundException("Аккаунт по id не найден."));
    }

    public Account findByAccountNumber(String accountNum){
        if (accountNum == null || accountNum.isBlank()) {
            throw new BankingBusinessException("Номер счёта не может быть пустым.");
        }
        return accountRepository.findByNumber(accountNum.trim()).orElseThrow(()-> new EntityNotFoundException("Счёт по номеру " + accountNum + " не найден в базе."));
    }

    private String generatorNums(){
        SecureRandom random = new SecureRandom();
        String candidate = String.format("%020d", new BigInteger(64, random));

        while (accountRepository.findByNumber(candidate).isPresent()) {
            candidate = String.format("%020d", new BigInteger(64, random));
        }

        return candidate;
    }
}
