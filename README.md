# Expense Tracker

Консольный трекер личных расходов и доходов на чистой Java 21 с хранением данных в PostgreSQL 16 через JDBC.  
Проект написан без фреймворков и ORM, чтобы показать уверенное владение Java Core, Stream API, JDBC, SQL и чистой слоистой архитектурой.

## Стек технологий

- **Java 21** (`record`, `switch`-выражения, `java.time`, Stream API, `BigDecimal`)
- **Maven** (сборка и запуск тестов)
- **PostgreSQL 16** + **Docker Compose**
- **JDBC** напрямую (`PreparedStatement`, `try-with-resources`, драйвер `org.postgresql:postgresql`)
- **JUnit 5** (модульные тесты с `InMemory`-репозиториями без необходимости поднимать БД)

## Возможности консольного меню

1. Добавить категорию (с проверкой непустого имени и регистронезависимой уникальности).
2. Добавить операцию (`INCOME` / `EXPENSE`) с валидацией суммы (`> 0`), даты и существования категории.
3. Показать операции с комбинируемыми фильтрами: по периоду дат, по категории и по типу.
4. Удалить операцию по `id`.
5. Отчёт: итоговый баланс (доходы минус расходы).
6. Отчёт: расходы по категориям за выбранный месяц (по убыванию суммы).
7. Отчёт: топ-5 самых крупных расходов за выбранный период.
8. Выход.

## Структура пакетов

```text
src/
├── main/java/io/github/red9xela/tracker/
│   ├── Main.java                       # Точка входа, ручная сборка зависимостей (Pure DI)
│   ├── config/
│   │   └── DatabaseConfig.java         # Чтение DB_URL, DB_USER, DB_PASSWORD из env
│   ├── exception/
│   │   ├── DataAccessException.java    # Обёртка над SQLException (RuntimeException)
│   │   ├── EntityNotFoundException.java
│   │   └── ValidationException.java
│   ├── model/
│   │   ├── Category.java               # record (id, name)
│   │   ├── Transaction.java            # record (id, type, amount, category, date, description)
│   │   └── TransactionType.java        # enum INCOME / EXPENSE
│   ├── repository/
│   │   ├── CategoryRepository.java     # Интерфейсы репозиториев
│   │   ├── TransactionRepository.java
│   │   ├── InMemoryCategoryRepository.java     # Для тестов и автономного запуска
│   │   ├── InMemoryTransactionRepository.java
│   │   ├── JdbcCategoryRepository.java         # Реализации для PostgreSQL
│   │   └── JdbcTransactionRepository.java
│   ├── service/
│   │   ├── TransactionService.java     # Бизнес-логика, валидация, фильтрация (Stream API)
│   │   └── ReportService.java          # Аналитические отчёты (Stream API)
│   └── ui/
│       └── ConsoleMenu.java            # Консольный ввод-вывод и парсинг пользовательского ввода
└── test/java/io/github/red9xela/tracker/service/
    ├── TransactionServiceTest.java
    └── ReportServiceTest.java
```

## Схема базы данных

Скрипт инициализации находится в [db/init.sql](db/init.sql) и автоматически выполняется при первом запуске контейнера PostgreSQL:

- **`categories`**
  - `id SERIAL PRIMARY KEY`
  - `name VARCHAR(100) NOT NULL UNIQUE` + функциональный уникальный индекс `idx_categories_name_lower` по `LOWER(name)`
- **`transactions`**
  - `id SERIAL PRIMARY KEY`
  - `type VARCHAR(10) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE'))`
  - `amount NUMERIC(19, 2) NOT NULL CHECK (amount > 0)`
  - `category_id INTEGER NOT NULL REFERENCES categories (id)`
  - `tx_date DATE NOT NULL`
  - `description TEXT`
  - Индексы: `idx_transactions_tx_date (tx_date)` и `idx_transactions_category_id (category_id)`

При первом старте в базу добавляются демонстрационные категории и несколько операций.

> **Важно:** `db/init.sql` выполняется PostgreSQL только один раз — при первом создании пустого тома `postgres_data`. Если вы изменили `db/init.sql` и хотите пересоздать базу с нуля, остановите контейнер с удалением тома и запустите заново:
> ```bash
> docker compose down -v
> docker compose up -d
> ```

## Как запустить

### 1. Запустить PostgreSQL в Docker
```bash
docker compose up -d
```

### 2. Настройки подключения (опционально)
Приложение читает параметры подключения из переменных окружения, а если они не заданы — использует значения по умолчанию из `docker-compose.yml`:

| Переменная | Значение по умолчанию |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/expense_tracker` |
| `DB_USER` | `tracker` |
| `DB_PASSWORD` | `tracker_password` |

### 3. Запустить тесты (работают без БД)
```bash
mvn test
```

### 4. Собрать и запустить приложение
- Через **IntelliJ IDEA**: запустить метод `main` в классе `io.github.red9xela.tracker.Main`.
- Или через **Maven** в терминале:
```bash
mvn compile exec:java -Dexec.mainClass="io.github.red9xela.tracker.Main"
```

Остановить контейнер БД после работы:
```bash
docker compose down
```

## Пример работы

```text
=== Трекер расходов и доходов ===
1. Добавить категорию
2. Добавить операцию
3. Показать операции (с фильтрами)
4. Удалить операцию по id
5. Отчёт: итоговый баланс
6. Отчёт: расходы по категориям за месяц
7. Отчёт: топ-5 самых крупных расходов за период
8. Выход
Выберите действие: 5
Итоговый баланс: 91779.50

Выберите действие: 6
Введите месяц (ГГГГ-ММ, Enter — текущий): 2026-11
Расходы по категориям за 2026-11:
- Еда: 5470.50
- Развлечения: 2400.00
- Транспорт: 350.00
```

## Что я бы улучшил дальше

1. **Пул соединений (HikariCP)** — вместо открытия нового соединения через `DriverManager` на каждый запрос.
2. **Testcontainers для тестов JDBC-слоя** — чтобы автоматически проверять `JdbcCategoryRepository` и `JdbcTransactionRepository` против реального PostgreSQL в Docker.
3. **SQL-агрегация и фильтрация по категории в БД** — перенести `SUM`, `GROUP BY`, `LIMIT` и фильтр по категории на сторону SQL при росте объёма данных, чтобы максимально задействовать индексы.
4. **REST API на Spring Boot** — вынести бизнес-логику в веб-сервис с контроллерами, DTO и централизованной обработкой ошибок.
