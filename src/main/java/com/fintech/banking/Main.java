package com.fintech.banking;

import com.fintech.banking.config.DatabaseConfig;
import com.fintech.banking.exception.BankingBusinessException;
import com.fintech.banking.exception.DataSqlException;
import com.fintech.banking.exception.InsufficientFundsException;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.AccountStatement;
import com.fintech.banking.model.Customer;
import com.fintech.banking.repository.jdbc.JDBCAccountRepository;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;
import com.fintech.banking.repository.jdbc.JDBCOperationRepository;
import com.fintech.banking.service.ServiceAccount;
import com.fintech.banking.service.ServiceCustomer;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Main {
    public static void main(String[] args) {
        DatabaseConfig.migrate();

        DataSource dataSource = DatabaseConfig.getDataSource();
        JDBCCustomerRepository customerRepo = new JDBCCustomerRepository(dataSource);
        JDBCAccountRepository accountRepo = new JDBCAccountRepository(dataSource);
        JDBCOperationRepository operationRepo = new JDBCOperationRepository(dataSource);

        ServiceCustomer serviceCustomer = new ServiceCustomer(customerRepo);
        ServiceAccount serviceAccount = new ServiceAccount(dataSource, accountRepo, operationRepo, customerRepo);

        try {
            // 2. Регистрация клиентов
            String suffix = String.valueOf(System.currentTimeMillis() % 10000);
            Customer alice = serviceCustomer.registerClient("Алиса Иванова", "alice" + suffix + "@bank.ru");
            Customer bob = serviceCustomer.registerClient("Борис Петров", "bob" + suffix + "@bank.ru");
            System.out.println("Зарегистрированы клиенты: " + alice.fullName() + " и " + bob.fullName());

            // 3. Открытие счетов
            Account aliceAcc = serviceAccount.createAccount(alice.id());
            Account bobAcc = serviceAccount.createAccount(bob.id());
            System.out.println("Открыты счета: " + aliceAcc.accountNumber() + " и " + bobAcc.accountNumber());

            // 4. Пополнение, перевод и снятие
            serviceAccount.deposit(new BigDecimal("5000.00"), aliceAcc.accountNumber());
            serviceAccount.transfer(new BigDecimal("1500.00"), aliceAcc.accountNumber(), bobAcc.accountNumber());
            serviceAccount.withdrawal(new BigDecimal("500.00"), aliceAcc.accountNumber());

            // 5. Получение выписки по счету Алисы
            AccountStatement statement = serviceAccount.extract(
                    OffsetDateTime.now().minusMinutes(5),
                    OffsetDateTime.now().plusMinutes(5),
                    aliceAcc.accountNumber()
            );
            System.out.println("\nВыписка по счету " + statement.account().accountNumber() + ":");
            System.out.println("Текущий баланс: " + statement.account().balance() + " " + statement.account().currency());
            System.out.println("Всего операций: " + statement.operations().size());
            statement.operations().forEach(op ->
                    System.out.println(" - " + op.operationType() + ": " + op.amount() + " (" + op.createdAt() + ")")
            );

            // 6. Демонстрация защиты от некорректной операции
            System.out.println("\nПопытка снять сумму больше остатка...");
            serviceAccount.withdrawal(new BigDecimal("99999.00"), aliceAcc.accountNumber());

        } catch (InsufficientFundsException e) {
            System.out.println("Ожидаемая бизнес-ошибка: " + e.getMessage());
        }
    }
}