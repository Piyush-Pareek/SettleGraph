# SettleGraph: Group Expense Splitter

**Live demo:** https://settlegraph.onrender.com (free hosting: the first load can take up to a minute while the server wakes up)

A REST API for splitting shared expenses in a group (hostel room, trip, flatmates).
Members add expenses like *"Rahul paid ₹900 for dinner, split between 3"*. SettleGraph tracks who owes whom
and works out a short list of payments that settles everyone.

**Stack:** Java 17 · Spring Boot 3 · Spring Data JPA · MySQL 8 · Maven · JUnit 5 / MockMvc (H2 for tests) · vanilla HTML/CSS/JS frontend

## Features

- **REST API + MySQL:** create groups, add members, add expenses (equal or exact splits), view balances.
  Data lives in five tables: `groups`, `members`, `expenses`, `expense_splits`, `settlements` (see [`schema.sql`](schema.sql)).
- **Greedy settle-up with two priority queues:** each member's net balance is computed. Debtors go into one max-heap
  and creditors into another, then the biggest debtor repeatedly pays the biggest creditor until everyone is at zero.
  **O(N log N)**, and never more than **N − 1** payments.
- **`@Transactional` settlement:** all payments from one settle-up are saved in a single transaction. If anything fails
  halfway, every payment is rolled back. A row lock on the group (`SELECT … FOR UPDATE`) stops two concurrent
  settle requests from paying the same debts twice.
- **Exact money:** amounts are stored as whole paise (`BIGINT`), never `double`. ₹100 split 3 ways becomes
  33.34 + 33.33 + 33.33, so not a single paisa is lost.

## Web app

Open **http://localhost:8080** after starting the server. It's a single page with no build step and no framework
([`static/index.html`](src/main/resources/static/index.html)) that calls the REST API:

- create and switch between groups
- add people and expenses, choosing who the cost is split between (shows the per-person share as you type)
- balances as a diverging bar chart (green = gets money back, red = owes)
- settle-up plan from `GET /settle/preview`, then **Mark as settled** records the payments in one transaction

<!-- Add a screenshot here, e.g. ![SettleGraph](docs/screenshot.png) -->

## How the settle-up works

```
net balance = paid for expenses − own share of expenses (+ settlement payments sent − received)

net > 0  → creditor (gets money back)     net < 0 → debtor (owes money)

debtors   max-heap: [Neha 450, Amit 150]
creditors max-heap: [Rahul 600]

round 1: Neha → Rahul ₹450   (Neha now 0, Rahul 150 left → pushed back)
round 2: Amit → Rahul ₹150   (both 0)
done: 2 payments
```

Each round zeroes at least one person, so there are at most N − 1 rounds of O(log N) heap work.

> **Honest note:** finding the *absolute* minimum number of payments is NP-hard (it means splitting people into
> zero-sum subgroups). This greedy is the standard practical approach. It is optimal in common cases and never needs
> more than N − 1 payments, but some inputs exist where a cleverer grouping saves a payment.

The algorithm lives in [`SettlementAlgorithm.java`](src/main/java/com/piyush/settlegraph/service/SettlementAlgorithm.java)
as plain Java with no Spring, so it is unit-tested on its own.

## API

| Method | Endpoint | Body | What it does |
|---|---|---|---|
| POST | `/groups` | `{"name":"Room 204"}` | Create a group |
| GET | `/groups` | | List all groups with their members |
| GET | `/groups/{id}` | | Group with its members |
| POST | `/groups/{id}/members` | `{"name":"Rahul"}` | Add a member |
| POST | `/groups/{id}/expenses` | see below | Add an expense |
| GET | `/groups/{id}/expenses` | | List expenses |
| GET | `/groups/{id}/balances` | | Each member's net balance |
| GET | `/groups/{id}/settle/preview` | | Payments that *would* be made (saves nothing) |
| POST | `/groups/{id}/settle` | | Compute and record the payments (transactional) |

Expense body (split equally between everyone if no split is given):

```json
{ "description": "Dinner", "amount": 900, "paidBy": 1 }
{ "description": "Cab", "amount": 300, "paidBy": 2, "splitBetween": [2, 3] }
{ "description": "Groceries", "amount": 500, "paidBy": 1, "exactSplits": { "1": 100, "2": 400 } }
```

Errors come back as `{"error": "..."}` with status 400 (bad input) or 404 (unknown group).

### Example session

```bash
curl -X POST localhost:8080/groups -H 'Content-Type: application/json' -d '{"name":"Room 204"}'
curl -X POST localhost:8080/groups/1/members -H 'Content-Type: application/json' -d '{"name":"Rahul"}'
curl -X POST localhost:8080/groups/1/members -H 'Content-Type: application/json' -d '{"name":"Amit"}'
curl -X POST localhost:8080/groups/1/members -H 'Content-Type: application/json' -d '{"name":"Neha"}'
curl -X POST localhost:8080/groups/1/expenses -H 'Content-Type: application/json' \
     -d '{"description":"Dinner","amount":900,"paidBy":1}'
curl localhost:8080/groups/1/balances
# [{"memberId":1,"name":"Rahul","net":600.00,"status":"gets back"},
#  {"memberId":2,"name":"Amit","net":-300.00,"status":"owes"},
#  {"memberId":3,"name":"Neha","net":-300.00,"status":"owes"}]
curl -X POST localhost:8080/groups/1/settle
# {"paymentCount":2,"payments":[{"fromName":"Amit","toName":"Rahul","amount":300.00,...}, ...]}
```

## Run it

Requirements: JDK 17+, Maven, MySQL 8 running locally.

```bash
# the database is created automatically on first run (createDatabaseIfNotExist=true)
export DB_USERNAME=root DB_PASSWORD=yourpassword
mvn spring-boot:run          # web app + API on http://localhost:8080
```

Configure with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (see `src/main/resources/application.properties`).

No MySQL? Run it on an in-memory H2 database instead (data is lost when it stops):

```bash
mvn spring-boot:run -Dspring-boot.run.useTestClasspath=true \
  -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:h2:mem:demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1 --spring.datasource.username=sa --spring.datasource.password= --spring.jpa.hibernate.ddl-auto=create-drop"
```

## Deploy (Render, free)

The repo includes a [`Dockerfile`](Dockerfile) and a [`render.yaml`](render.yaml) Blueprint:
Render → **New → Blueprint** → pick this repo → **Apply**.

The free live demo runs with the `demo` Spring profile: an in-memory H2 database (MySQL mode) that starts with a
sample "Goa trip" group, and the page shows a note that data resets when the server restarts or sleeps.
To use a real MySQL database instead, remove `SPRING_PROFILES_ACTIVE` and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## Tests

```bash
mvn test   # uses in-memory H2, no MySQL needed
```

- `SettlementAlgorithmTest`: worked examples plus 500 random groups. Checks that everyone ends at exactly zero
  and there are at most N − 1 payments.
- `GroupApiTest`: full HTTP flow with MockMvc (expenses → balances → settle → all zero), uneven splits, validation errors.
- `SettlementRollbackTest`: makes the 2nd payment save fail on purpose and checks that the 1st payment was rolled back.

CI runs `mvn verify` on every push (GitHub Actions).

## Project layout

```
src/main/java/com/piyush/settlegraph/
├── model/        JPA entities: Group, Member, Expense, ExpenseSplit, Settlement
├── repository/   Spring Data repositories + aggregate (SUM ... GROUP BY) queries
├── service/      SettlementAlgorithm (heaps), LedgerService, SettlementService (@Transactional)
├── dto/          request/response records
└── web/          GroupController, ApiExceptionHandler
```

## Possible extensions

- Users and authentication (currently anyone can call the API)
- Delete or edit expenses (needs care once settlements exist)
- Multiple currencies
- An exact minimum-payments solver (bitmask DP over zero-sum subsets) for small groups, to compare against the greedy
