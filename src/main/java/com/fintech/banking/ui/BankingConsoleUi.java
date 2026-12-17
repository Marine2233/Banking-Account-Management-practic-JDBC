package com.fintech.banking.ui;

import com.fintech.banking.exception.BankingBusinessException;
import com.fintech.banking.exception.DataSqlException;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.AccountStatement;
import com.fintech.banking.model.Customer;
import com.fintech.banking.model.Operation;
import com.fintech.banking.model.enums.OperationType;
import com.fintech.banking.service.ServiceAccount;
import com.fintech.banking.service.ServiceCustomer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class BankingConsoleUi {
    private final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Scanner scanner;
    private final ServiceAccount serviceAccount;
    private final ServiceCustomer customerService;

    public BankingConsoleUi(ServiceCustomer customerService, Scanner scanner, ServiceAccount serviceAccount) {
        this.customerService = customerService;
        this.scanner = scanner;
        this.serviceAccount = serviceAccount;
    }


    public void start() {
        while (true) {
            showMenu();
            String command = readLine("Выберите действие: ");

            if ("0".equals(command)) {
                System.out.println("Выход из программы...");
                return;
            }

            try {
                executeCommand(command);
            } catch (BankingBusinessException e) {
                System.out.println("\n[Внимание]: " + e.getMessage());
            } catch (DataSqlException e) {
                System.out.println("\n[Ошибка базы данных]: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("\n[Системная ошибка]: " + e.getMessage());
            }
        }
    }

    public void showMenu(){
        System.out.println("""
                
                ================ БАНКОВСКОЕ ПРИЛОЖЕНИЕ ================
                1. Регистрация клиента
                2. Открытие счёта клиенту
                3. Просмотр информации о счёте (по ID или номеру)
                4. Список счетов клиента
                5. Пополнение счёта (DEPOSIT)
                6. Списание со счёта (WITHDRAW)
                7. Перевод между счетами (TRANSFER)
                8. Блокировка счёта (BLOCKED)
                9. Выписка по счёту за период [from, to)
                0. Выход
                =======================================================
                """);
    }

    private void executeCommand(String command) {
        switch (command) {
            case "1" -> handleRegisterCustomer();
            case "2" -> handleOpenAccount();
            case "3" -> handleViewAccount();
            case "4" -> handleCustomerAccounts();
            case "5" -> handleDeposit();
            case "6" -> handleWithdraw();
            case "7" -> handleTransfer();
            case "8" -> handleBlockAccount();
            case "9" -> handleStatement();
            default -> System.out.println("Неизвестная команда. Пожалуйста, введите цифру от 0 до 9.");
        }
    }

    private void handleRegisterCustomer() {
        String fullName = readLine("Введите ФИО клиента: ");
        String email = readLine("Введите email: ");

        Customer customer = customerService.registerClient(fullName, email);
        System.out.printf("Клиент зарегистрирован! ID=%d | Имя: %s | Email: %s%n",
                customer.id(), customer.fullName(), customer.email());
    }

    private void handleOpenAccount() {
        long customerId = readLong("Введите ID клиента: ");
        Account account = serviceAccount.createAccount(customerId);
        System.out.println("Счёт успешно открыт:");
        printAccountCard(account);
    }

    private void handleViewAccount() {
        String searchType = readLine("Искать по: 1 — ID счёта, 2 — номеру счёта: ");
        Account account = switch (searchType) {
            case "1" -> serviceAccount.findById(readLong("Введите ID счёта: "));
            case "2" -> serviceAccount.findByAccountNumber(readLine("Введите номер счёта: "));
            default -> throw new BankingBusinessException("Неверный выбор: введите 1 или 2.");
        };
        printAccountCard(account);
    }

    private void handleCustomerAccounts() {
        long customerId = readLong("Введите ID клиента: ");
        List<Account> accounts = serviceAccount.allAccountNumbers(customerId);

        if (accounts.isEmpty()) {
            System.out.println("У клиента с ID=" + customerId + " пока нет открытых счетов.");
            return;
        }
        System.out.println("Счета клиента ID=" + customerId + ":");
        accounts.forEach(this::printAccountCard);
    }

    private void handleDeposit() {
        String accNum = readLine("Введите номер счёта для пополнения: ");
        BigDecimal amount = readAmount("Введите сумму пополнения: ");

        serviceAccount.deposit(amount, accNum);
        System.out.println("Счёт " + accNum + " успешно пополнен на " + amount + ".");
    }

    private void handleWithdraw() {
        String accNum = readLine("Введите номер счёта для списания: ");
        BigDecimal amount = readAmount("Введите сумму списания: ");

        serviceAccount.withdrawal(amount, accNum);
        System.out.println("Со счёта " + accNum + " успешно списано " + amount + ".");
    }

    private void handleTransfer() {
        String fromAcc = readLine("Введите номер счёта отправителя: ");
        String toAcc = readLine("Введите номер счёта получателя: ");
        BigDecimal amount = readAmount("Введите сумму перевода: ");

        serviceAccount.transfer(amount, fromAcc, toAcc);
        System.out.printf("Перевод на сумму %s со счёта %s на счёт %s выполнен успешно.%n",
                amount, fromAcc, toAcc);
    }

    private void handleBlockAccount() {
        String accNum = readLine("Введите номер счёта для блокировки: ");
        serviceAccount.stateBlocked(accNum);
        System.out.println("Счёт " + accNum + " переведён в статус BLOCKED.");
    }

    private void handleStatement() {
        String accNum = readLine("Введите номер счёта: ");
        OffsetDateTime from = readDate("Дата начала (ГГГГ-ММ-ДД): ");
        OffsetDateTime to = readDate("Дата окончания (ГГГГ-ММ-ДД): ").plusDays(1);

        AccountStatement statement = serviceAccount.extract(from, to, accNum);

        System.out.println("\n==================== ВЫПИСКА ПО СЧЁТУ ====================");
        printAccountCard(statement.account());
        System.out.printf("Интервал: [%s  ..  %s)%n",
                statement.from().format(DATE_TIME_FORMATTER),
                statement.to().format(DATE_TIME_FORMATTER));

        System.out.println("\n--- Суммы операций по типам ---");
        for (OperationType type : OperationType.values()) {
            BigDecimal total = statement.totalsByType().getOrDefault(type, new BigDecimal("0.00"));
            System.out.printf("%-14s : %s %s%n", type, total, statement.account().currency());
        }

        System.out.println("\n--- Список операций ---");
        if (statement.operations().isEmpty()) {
            System.out.println("За выбранный период операций не найдено.");
        } else {
            System.out.printf("%-5s | %-25s | %-12s | %-15s | %s%n",
                    "ID", "Дата и время", "Тип", "Сумма", "Transfer ID");
            System.out.println("-".repeat(95));
            for (Operation op : statement.operations()) {
                System.out.printf("%-5d | %-25s | %-12s | %-15s | %s%n",
                        op.id(),
                        op.createdAt().format(DATE_TIME_FORMATTER),
                        op.operationType(),
                        op.amount(),
                        op.transferId() != null ? op.transferId() : "-");
            }
        }
        System.out.println("============================================================");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private long readLong(String prompt) {
        String raw = readLine(prompt);
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new BankingBusinessException("Ошибка ввода: ожидалось целое число, получено '" + raw + "'.");
        }
    }

    private BigDecimal readAmount(String prompt) {
        String raw = readLine(prompt).replace(',', '.');
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            throw new BankingBusinessException("Ошибка ввода: некорректная сумма '" + raw + "'.");
        }
    }

    private OffsetDateTime readDate(String prompt) {
        String raw = readLine(prompt);
        try {
            LocalDate date = LocalDate.parse(raw);
            return date.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
        } catch (DateTimeParseException e) {
            throw new BankingBusinessException("Неверный формат даты. Введите ГГГГ-ММ-ДД (например, 2026-12-17).");
        }
    }

    private void printAccountCard(Account account) {
        System.out.printf("  ID=%d | Номер: %s | Баланс: %s %s | Статус: %s | Создан: %s%n",
                account.id(),
                account.accountNumber(),
                account.balance(),
                account.currency(),
                account.status(),
                account.createdAt().format(DATE_TIME_FORMATTER));
    }
}
