# Smart Expense & Splitwise Tracker

A full-stack personal and group expense tracker built with **Java 21 + Spring Boot** (`backend/`) and **React + Vite** (`frontend/`), featuring Object-Oriented split strategies, **HashMap + PriorityQueue** greedy debt simplification, and **CSV / JSON File I/O**.

---

## Project Structure

```text
Smart_Tracker/
├── docs/
│   ├── PRD.md                 # Product Requirements Document
│   └── PLAN.md                # Phased Implementation Plan
├── backend/                   # Java 21 + Spring Boot 3.4.1 (Maven)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/smarttracker/
│       │   ├── algorithm/     # GreedyDebtSimplifier (HashMap + PriorityQueue)
│       │   ├── controller/    # REST API endpoints & GlobalExceptionHandler
│       │   ├── dto/           # Request/Response records
│       │   ├── exception/     # Custom domain exceptions
│       │   ├── model/         # OOP entities (User, Group, Expense, Settlement, TrackerStore)
│       │   ├── repository/    # JsonFileStorageRepository (atomic JSON File I/O)
│       │   ├── service/       # Business logic, Analytics, CSV/JSON FileIO, Demo seed
│       │   └── strategy/      # SplitStrategy (Equal, Exact, Percentage)
│       └── test/java/...      # JUnit 5 unit & MockMvc integration tests
└── frontend/                  # React 18 + Vite SPA
    ├── package.json
    └── src/
        ├── api/trackerApi.js  # REST client
        ├── components/        # Modals, DebtSimplifierPanel, ExpenseLedger, Analytics
        └── utils/formatters.js
```

---

## Core Engineering Highlights

1. **OOP & Strategy Pattern**:
   - `SplitStrategy` interface implemented by `EqualSplitStrategy`, `ExactSplitStrategy`, and `PercentageSplitStrategy`, resolved via `SplitStrategyFactory` (`EnumMap`).
   - Exact monetary arithmetic in integer minor units (`long amountCents`) to eliminate floating-point rounding errors.
2. **Collections (`HashMap` & `PriorityQueue`)**:
   - `GreedyDebtSimplifier` aggregates net balances per member using `HashMap<String, Long>` and tracks raw pairwise debts in a nested `HashMap`.
   - Partitions net creditors and net debtors into two max-heaps (`PriorityQueue<BalanceNode>`) to greedily settle the largest creditor with the largest debtor in $O(N \log N)$ time, minimizing total transactions.
   - `AnalyticsService` uses `HashMap` for category spending totals and a `PriorityQueue` max-heap to rank top spenders.
3. **File I/O (CSV & JSON)**:
   - `JsonFileStorageRepository` persists the full `TrackerStore` to `backend/data/store.json` using `ReentrantReadWriteLock` and atomic temp-file replacement.
   - `FileIOService` & `FileIOController` support exporting expenses (`.csv`), simplified debt transfers (`.csv`), and full group reports (`.json`), plus importing expenses from `.csv` and `.json` files.

---

## Running Locally

### 1. Backend (Spring Boot on port `8080`)
```bash
cd backend
mvn test
mvn spring-boot:run
```

### 2. Frontend (React + Vite on port `5173`)
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` and click **Load Demo Trip** in the sidebar to explore the pre-built *Goa Weekend Trip* dataset.
