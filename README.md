## Настройка окружения

1. Создайте в PostgreSQL две пустые базы данных:
    - `banking_app`
    - `banking_test`

2. Задайте переменные окружения:
    - `DB_URL=jdbc:postgresql://localhost:5432/banking_app`
    - `DB_TEST_URL=jdbc:postgresql://localhost:5432/banking_test`
    - `DB_USER=postgres`
    - `DB_PASSWORD=your_password_here`

3. Пример для PowerShell:
\$env:DB_URL="jdbc:postgresql://localhost:5432/banking_app"
\$env:DB_TEST_URL="jdbc:postgresql://localhost:5432/banking_test"
\$env:DB_USER="postgres"
\$env:DB_PASSWORD="your_password"

При запуске приложения и тестов таблицы создаются автоматически с помощью **Flyway**.

4. Запуск всех тестов (Unit + интеграционные): mvn clean test

5. *Запуск основного приложения: mvn compile exec:java "-Dexec.mainClass=com.fintech.banking.Main"

