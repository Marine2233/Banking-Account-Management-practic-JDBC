## Настройка окружения

1. Создайте в PostgreSQL две пустые базы данных:
    - `banking_app`
    - `banking_test`

2. Задайте переменные окружения:
    - `DB_URL=jdbc:postgresql://localhost:5432/banking_app`
    - `DB_TEST_URL=jdbc:postgresql://localhost:5432/banking_test`
    - `DB_USER=postgres`
    - `DB_PASSWORD=your_password_here`

При запуске приложения и тестов таблицы создаются автоматически с помощью **Flyway**.
