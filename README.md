# Expense Tracker API

A REST API for tracking personal income and expenses, setting a monthly budget per category, and asking one question at the end of the month: where did the money actually go?

Built with Java 17 and Spring Boot 3, backed by JPA and an in-memory H2 database, with a layered design (controller, service, repository, DTO) and a test suite that covers every endpoint including the failure paths.

## What it does

- **Transactions.** Record income and expenses with an amount, category, date and note. Filter them by type, category, date range or free text, page through them, edit and delete them.
- **Budgets.** Set one spending limit per category per month, and ask for that month's budgets to see what has been spent, what is left, and by how much a category has been overspent.
- **Monthly report.** One call returns total income, total expenses, net, the count of transactions, a per-category spending breakdown and budget against actual for every budget set that month.

## Tech stack

| Piece | Choice |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Validation) |
| Database | H2 in-memory (dev and tests) |
| Build | Maven |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc |

## Running it

You need JDK 17 and Maven on the path.

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. The H2 console is at `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:expensetracker`, user `sa`, empty password).

Or build a jar and run that:

```bash
mvn clean package
java -jar target/expensetracker-1.0.0.jar
```

The database is in memory, so it starts empty on every run and disappears on shutdown.

## Endpoints

| Method | Path | What it does | Success |
| --- | --- | --- | --- |
| POST | `/api/transactions` | Create a transaction | 201 + `Location` header |
| GET | `/api/transactions` | List transactions, filtered and paginated | 200 |
| GET | `/api/transactions/{id}` | Fetch one transaction | 200 |
| PUT | `/api/transactions/{id}` | Replace a transaction | 200 |
| DELETE | `/api/transactions/{id}` | Delete a transaction | 204 |
| POST | `/api/budgets` | Create a monthly budget for a category | 201 + `Location` header |
| GET | `/api/budgets?month=yyyy-MM` | Budgets for a month with spending against each | 200 |
| GET | `/api/budgets/{id}` | Fetch one budget | 200 |
| PUT | `/api/budgets/{id}` | Update a budget | 200 |
| DELETE | `/api/budgets/{id}` | Delete a budget | 204 |
| GET | `/api/reports/monthly?month=yyyy-MM` | Monthly summary | 200 |

List filters on `GET /api/transactions`:

| Parameter | Example | Meaning |
| --- | --- | --- |
| `type` | `EXPENSE` | `INCOME` or `EXPENSE` |
| `category` | `Food` | exact category, case-insensitive |
| `from` / `to` | `2026-12-01` | inclusive date range |
| `q` | `groceries` | free text over note and category |
| `page` / `size` | `0` / `20` | zero-based page number and page size |
| `sort` | `date,desc` | any of `id, amount, type, category, date, createdAt, updatedAt` |

`month` on the budget and report endpoints defaults to the current month when omitted.

## Example calls

Create an income transaction:

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H 'Content-Type: application/json' \
  -d '{"amount":5000.00,"type":"INCOME","category":"salary","date":"2026-12-01","note":"monthly pay"}'
```

```json
{
  "id": 1,
  "amount": 5000.00,
  "type": "INCOME",
  "category": "Salary",
  "date": "2026-12-01",
  "note": "monthly pay",
  "createdAt": "2026-12-15T16:19:27.015811Z",
  "updatedAt": "2026-12-15T16:19:27.015811Z"
}
```

Create two expenses:

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H 'Content-Type: application/json' \
  -d '{"amount":300.00,"type":"EXPENSE","category":"food","date":"2026-12-03","note":"groceries"}'

curl -X POST http://localhost:8080/api/transactions \
  -H 'Content-Type: application/json' \
  -d '{"amount":120.00,"type":"EXPENSE","category":"transport","date":"2026-12-05","note":"metro card"}'
```

```json
{
  "id": 2,
  "amount": 300.00,
  "type": "EXPENSE",
  "category": "Food",
  "date": "2026-12-03",
  "note": "groceries",
  "createdAt": "2026-12-15T16:19:27.117258Z",
  "updatedAt": "2026-12-15T16:19:27.117258Z"
}
```

Set a monthly budget for two categories, the second one deliberately smaller than the spending that follows:

```bash
curl -X POST http://localhost:8080/api/budgets \
  -H 'Content-Type: application/json' \
  -d '{"category":"food","month":"2026-12","limit":500.00}'

curl -X POST http://localhost:8080/api/budgets \
  -H 'Content-Type: application/json' \
  -d '{"category":"transport","month":"2026-12","limit":100.00}'
```

```json
{
  "id": 1,
  "category": "Food",
  "month": "2026-12",
  "limit": 500.00,
  "createdAt": "2026-12-15T16:19:27.172124Z",
  "updatedAt": "2026-12-15T16:19:27.172124Z"
}
```

List the month's budgets to see what is left, and the overspend:

```bash
curl 'http://localhost:8080/api/budgets?month=2026-12'
```

```json
[
  {
    "budgetId": 1,
    "category": "Food",
    "month": "2026-12",
    "limit": 500.00,
    "spent": 300.00,
    "remaining": 200.00,
    "overBudget": false,
    "overBy": 0.00
  },
  {
    "budgetId": 2,
    "category": "Transport",
    "month": "2026-12",
    "limit": 100.00,
    "spent": 120.00,
    "remaining": -20.00,
    "overBudget": true,
    "overBy": 20.00
  }
]
```

Ask for the month:

```bash
curl 'http://localhost:8080/api/reports/monthly?month=2026-12'
```

```json
{
  "month": "2026-12",
  "totalIncome": 5000.00,
  "totalExpenses": 420.00,
  "net": 4580.00,
  "transactionCount": 3,
  "spendingByCategory": [
    { "category": "Food", "total": 300.00 },
    { "category": "Transport", "total": 120.00 }
  ],
  "budgetVsActual": [
    {
      "budgetId": 1,
      "category": "Food",
      "month": "2026-12",
      "limit": 500.00,
      "spent": 300.00,
      "remaining": 200.00,
      "overBudget": false,
      "overBy": 0.00
    },
    {
      "budgetId": 2,
      "category": "Transport",
      "month": "2026-12",
      "limit": 100.00,
      "spent": 120.00,
      "remaining": -20.00,
      "overBudget": true,
      "overBy": 20.00
    }
  ]
}
```

List the expenses, newest first, two at a time:

```bash
curl 'http://localhost:8080/api/transactions?type=EXPENSE&size=2'
```

```json
{
  "content": [
    {
      "id": 3,
      "amount": 120.00,
      "type": "EXPENSE",
      "category": "Transport",
      "date": "2026-12-05",
      "note": "metro card",
      "createdAt": "2026-12-15T16:19:27.129734Z",
      "updatedAt": "2026-12-15T16:19:27.129734Z"
    },
    {
      "id": 2,
      "amount": 300.00,
      "type": "EXPENSE",
      "category": "Food",
      "date": "2026-12-03",
      "note": "groceries",
      "createdAt": "2026-12-15T16:19:27.117259Z",
      "updatedAt": "2026-12-15T16:19:27.117259Z"
    }
  ],
  "page": 0,
  "size": 2,
  "totalElements": 2,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Update a transaction, then delete it:

```bash
curl -X PUT http://localhost:8080/api/transactions/3 \
  -H 'Content-Type: application/json' \
  -d '{"amount":95.00,"type":"EXPENSE","category":"transport","date":"2026-12-05","note":"metro card, cheaper pass"}'

curl -X DELETE http://localhost:8080/api/transactions/3 -i
```

`PUT` returns `200` with the updated transaction. `DELETE` returns `204 No Content`.

### When something goes wrong

Every failure returns the same body shape, so a client only has to parse one thing:

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H 'Content-Type: application/json' \
  -d '{"amount":-5,"type":"EXPENSE","category":"food","date":"2099-01-01"}'
```

```json
{
  "timestamp": "2026-12-15T16:19:27.399845Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/transactions",
  "fieldErrors": [
    { "field": "date", "message": "date cannot be in the future" },
    { "field": "amount", "message": "amount must be greater than zero" }
  ]
}
```

| Status | When |
| --- | --- |
| 400 | validation failure, malformed JSON, unknown enum value, bad date or month format, `from` after `to`, unknown sort field |
| 404 | no transaction or budget with that id, or no endpoint at that path |
| 405 | wrong HTTP method for the path |
| 409 | a budget already exists for that category and month |
| 500 | anything unexpected, logged server side with a generic message to the client |

## Data model

`transactions`

| Column | Type | Rules |
| --- | --- | --- |
| `id` | bigint, identity | primary key |
| `amount` | numeric(14,2) | greater than zero, at most two decimal places |
| `type` | varchar(10) | `INCOME` or `EXPENSE`, required |
| `category` | varchar(40) | required, trimmed, first letter capitalised |
| `txn_date` | date | required, not in the future |
| `note` | varchar(500) | optional |
| `created_at`, `updated_at` | timestamp | set by the entity on insert and update |

`budgets`

| Column | Type | Rules |
| --- | --- | --- |
| `id` | bigint, identity | primary key |
| `category` | varchar(40) | required, normalised the same way as transactions |
| `budget_month` | date | first day of the month, spoken as `yyyy-MM` over the API |
| `monthly_limit` | numeric(14,2) | greater than zero |
| `created_at`, `updated_at` | timestamp | set by the entity on insert and update |

Unique constraint on `(category, budget_month)`, so a category has exactly one budget per month. Indexes on transaction date, type and category, and on budget month.

## How it is put together

```
src/main/java/com/samjoshuajs/expensetracker/
  controller/   TransactionController, BudgetController, ReportController
  service/      TransactionService, BudgetService, ReportService
  repository/   TransactionRepository, BudgetRepository, TransactionSpecifications
  domain/       Transaction, Budget, TransactionType, YearMonthConverter
  dto/          request and response records, filter object, page wrapper
  exception/    ApiError, the custom exceptions, GlobalExceptionHandler
  util/         Money (two-decimal rounding), MonthParser
```

- **Controllers** own HTTP: paths, status codes, `Location` headers, binding query parameters.
- **Services** own the rules: normalising input, refusing a duplicate budget, working out remaining and overspend, building the monthly report.
- **Repositories** own persistence. The transaction list filters are built as a JPA `Specification`, so any combination of filters composes without a query method per combination. The report aggregates are JPQL projections.
- **DTOs** are records. Entities never leave the service layer, so the JSON shape is not tied to the table shape.
- **Errors** funnel through one `@RestControllerAdvice`, which maps each exception to a status and a message and keeps the body identical everywhere.
- **Money** is `BigDecimal` end to end, scaled to two decimals on the way in and out. No floating point anywhere near an amount.
- **Months** are `java.time.YearMonth` in the API and are stored as a SQL date through a JPA `AttributeConverter`, so `2026-12` reads naturally over HTTP while the column stays a plain date.

## Tests

```bash
mvn test
```

59 tests, all passing:

- **27 unit tests** for the service layer with Mockito, covering normalisation, the not-found paths, the duplicate budget rule, the remaining and overspend maths, and the report totals including a negative net and an empty month.
- **32 integration tests** with `@SpringBootTest` and MockMvc against a real H2 database, covering every endpoint and every error path: 201 with a `Location` header, validation with field-level messages, unknown enum values, malformed JSON, 404s, 409 on a duplicate budget, pagination, sorting, filters, and a bad sort field.

```
[INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## What the project demonstrates

- A complete REST API with the CRUD surface a real client needs, not just a demo endpoint.
- Correct HTTP semantics: 201 with `Location` on create, 204 on delete, 404 for missing resources, 409 for a genuine conflict, 400 with per-field messages for bad input.
- Layered design where each layer has one job, so a rule change touches one file.
- JPA beyond the basics: Specifications for composable filters, JPQL projections for aggregates, an `AttributeConverter`, a unique constraint that backs a business rule, and indexes that match the query patterns.
- Money handled as `BigDecimal` with explicit rounding, and dates handled with `java.time` rather than strings.
- Tests that assert behaviour over HTTP, including the error cases that are usually skipped.

## Possible next steps

- Swap H2 for PostgreSQL through a Spring profile and Flyway migrations.
- Add recurring transactions and a rolling 12-month trend report.
- Add users and authentication so more than one person can use it.
