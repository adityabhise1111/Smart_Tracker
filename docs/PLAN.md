# Implementation Plan: Smart Expense & Splitwise Tracker

## Repository Layout
```text
Smart_Tracker/
├── .gitignore
├── docs/
│   ├── PRD.md
│   └── PLAN.md
├── backend/          # Java 17+ / Spring Boot 3.x (Maven)
│   ├── pom.xml
│   ├── data/         # Runtime JSON persistence file
│   └── src/
│       ├── main/java/com/smarttracker/...
│       └── test/java/com/smarttracker/...
└── frontend/         # React + Vite SPA
    ├── package.json
    └── src/...
```

---

## Stage 0: Planning & PRD (Current)
- Create `.gitignore`, `docs/PRD.md`, and `docs/PLAN.md`.
- Commit Stage 0 to `main`.

## Stage 1: Backend Foundation, OOP Domain & Greedy Debt Simplifier
- Initialize Maven Spring Boot project in `backend/`.
- Implement OOP domain models:
  - `User`, `Group`, `Expense`, `ExpenseSplit`, `Settlement`, `DebtTransfer`, `Category`, `SplitType`, `TrackerStore`.
- Implement **Strategy Pattern** (`SplitStrategy`):
  - `EqualSplitStrategy`
  - `ExactSplitStrategy`
  - `PercentageSplitStrategy`
  - `SplitStrategyFactory`
- Implement **Greedy Debt-Simplification Engine**:
  - `DebtSimplifier` interface & `GreedyDebtSimplifier` using `HashMap<String, Long>` for net balances and two `PriorityQueue<BalanceNode>` instances (creditors & debtors).
  - Compute raw pairwise debt count vs. simplified transaction count.
- Write JUnit 5 tests covering split strategies, `HashMap` balance aggregation, and `PriorityQueue` greedy debt simplification edge cases.
- Commit Stage 1.

## Stage 2: File I/O Persistence, CSV/JSON Import & Export, and REST API
- Implement `StorageRepository` & `JsonFileStorageRepository` (thread-safe `ReentrantReadWriteLock`, atomic file write via temp file + `Files.move`).
- Implement `CsvIOService` & `JsonIOService` for CSV/JSON export & import of expenses and simplified debts.
- Implement Services (`UserService`, `GroupService`, `ExpenseService`, `SettlementService`, `AnalyticsService`, `DemoDataService`).
- Implement REST Controllers (`UserController`, `GroupController`, `ExpenseController`, `FileIOController`, `DemoController`) + `CorsConfig` + `GlobalExceptionHandler`.
- Write integration tests (`MockMvc` + temp-dir File I/O round-trip tests).
- Commit Stage 2.

## Stage 3: Frontend Foundation & Core Navigation (React + Vite)
- Scaffold React + Vite app in `frontend/`.
- Configure Vite proxy (`/api` -> `http://localhost:8080`) and API client service (`src/api/trackerApi.js`).
- Build responsive layout shell (Sidebar, Topbar, Summary Cards, Toast notifications) and Friend & Group management views (Create Friend, Create Group, Add Members, Load Demo Data).
- Commit Stage 3.

## Stage 4: Expense Splitting, Greedy Debt Visualizer & Analytics UI
- Build Add Expense modal with dynamic **Equal**, **Exact**, and **Percentage** split inputs and live balance validation.
- Build Group Workspace view:
  - Member Net Balances (`HashMap` breakdown)
  - **Greedy Simplification Panel**: raw debts vs. minimized transfers counter, visual transfer cards (`Debtor -> Creditor : $Amount`), one-click **Settle Up** action.
  - Expense Ledger with category filter and delete support.
  - Category Spending Analytics chart/bars.
- Commit Stage 4.

## Stage 5: CSV/JSON Import & Export UI, End-to-End Verification & Docs
- Add CSV/JSON Export buttons (Expenses CSV, Simplified Debts CSV, Full Group JSON) and CSV/JSON Import modal with sample template download.
- Add root `README.md` with setup, architecture, and algorithm explanation.
- Run full backend test suite (`mvn test`), frontend production build (`npm run build`), and end-to-end API/UI smoke verification.
- Commit Stage 5.
