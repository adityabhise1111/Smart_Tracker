# Product Requirements Document (PRD): Smart Expense & Splitwise Tracker

## 1. Overview
**Smart Expense & Splitwise Tracker** is a full-stack personal and group expense management web application built with **Java (Spring Boot)** on the backend and **React** on the frontend. It enables friends, roommates, and travel groups to log shared expenses, split costs flexibly, inspect real-time balances, export/import records via **CSV and JSON**, and minimize the number of settlement payments using a **Greedy Debt-Simplification Algorithm** powered by `HashMap` and `PriorityQueue`.

---

## 2. Goals & Core CS / Engineering Pillars
1. **Object-Oriented Design (OOP)**:
   - Encapsulated domain entities (`User`, `Group`, `Expense`, `ExpenseSplit`, `Settlement`, `DebtTransfer`).
   - Polymorphic **Strategy Pattern** (`SplitStrategy` implemented by `EqualSplitStrategy`, `ExactSplitStrategy`, `PercentageSplitStrategy`).
   - Interface-driven services and repositories (`DebtSimplifier`, `StorageRepository`).
2. **Java Collections**:
   - `HashMap`: $O(1)$ entity indexing, net-balance aggregation per member (`HashMap<String, Long>` in minor units/cents), and category spending summaries.
   - `PriorityQueue`: Dual-heap greedy matching (max-heap for net creditors, max-heap for net debtors) to compute the minimal set of settlement transactions in $O(N \log N)$ time.
3. **File I/O (CSV & JSON)**:
   - Persistent local JSON store (`backend/data/store.json`) with thread-safe atomic writes.
   - Export expenses and simplified debt plans to **CSV** and **JSON**.
   - Import bulk expenses from **CSV** and **JSON** files with schema/row validation.
4. **Full-Stack Architecture**:
   - Decoupled `backend/` (Spring Boot REST API) and `frontend/` (React SPA).

---

## 3. Target Users & Use Cases
- **Travel Groups / Friends**: Log shared hotel, flight, and meal expenses; settle up with the fewest possible bank transfers at the end of a trip.
- **Roommates**: Track monthly rent, utilities, and groceries with equal, exact, or percentage-based splits.
- **Personal Expense Tracking**: Filter expenses by category, inspect spending breakdowns, and export records to CSV/JSON for spreadsheets or backups.

---

## 4. Functional Requirements

### 4.1 User / Friend Management
- Create, list, and view friends/members (`id`, `name`, `email`, `avatarColor`, `createdAt`).
- Prevent duplicate emails or blank names with validation errors.

### 4.2 Group Management
- Create and list expense groups (`id`, `name`, `description`, `memberIds`, `createdAt`).
- Add existing friends to a group.
- Load an optional **Demo Dataset** (e.g., "Goa Weekend Trip" with 4 friends and sample multi-payer expenses) for instant testing.

### 4.3 Expense Logging & Split Strategies
- Add an expense to a group (or personal ledger):
  - `description`, `amount` (stored internally as exact integer minor units / cents to eliminate floating-point drift), `currency` (default USD / INR configurable), `category` (`FOOD`, `TRAVEL`, `STAY`, `UTILITIES`, `ENTERTAINMENT`, `SHOPPING`, `OTHER`), `paidByUserId`, `date`, `splitType`.
- Supported `splitType` modes:
  - **EQUAL**: Splits total evenly across selected participants (remainder cents distributed deterministically).
  - **EXACT**: User specifies exact amount per participant; sum must equal total expense amount.
  - **PERCENTAGE**: User specifies percentage per participant; percentages must sum to 100%.
- Delete an expense and automatically recalculate group balances & simplified debts.

### 4.4 Balance Calculation & Greedy Debt Simplification
- Compute each member's **net balance** using a `HashMap<String, Long>`:
  - `netBalance = totalPaid - totalShare + settlementsPaid - settlementsReceived`.
- **Greedy Debt-Simplification Algorithm** (`PriorityQueue`):
  1. Partition non-zero balances into:
     - `creditors` max-`PriorityQueue` (positive net balance, largest first)
     - `debtors` max-`PriorityQueue` (negative net balance, largest owed magnitude first)
  2. While both queues are non-empty:
     - Poll top `creditor` and top `debtor`.
     - Transfer `min(creditor.amount, debtor.amount)` from `debtor` to `creditor`.
     - Re-insert whichever still has a remaining non-zero balance back into its `PriorityQueue`.
- Expose **Simplification Metrics**:
  - Number of raw pairwise debts vs. simplified transactions count.
  - Exact list of `DebtTransfer(fromUser, toUser, amount)`.

### 4.5 Settle Up
- Record a `Settlement` (`fromUserId`, `toUserId`, `amount`, `note`, `settledAt`) directly from a suggested simplified transfer or manually.
- Recomputing balances after settlement reflects the updated zeroed/reduced debts.

### 4.6 File I/O: Persistence, CSV & JSON Import/Export
- **Automatic Persistence**: All mutations persist automatically to `backend/data/store.json` via Jackson `ObjectMapper` using atomic temp-file replacement.
- **CSV Export**:
  - Export group expenses (`id,groupId,description,category,amount,paidBy,date,splitType,participants`)
  - Export simplified debt settlements (`fromUser,toUser,amount`)
- **JSON Export**:
  - Export full group report (group metadata, members, expenses, net balances, simplified transfers).
- **CSV / JSON Import**:
  - Upload a `.csv` or `.json` file of expenses for a group; validate headers, member references, amounts, and split types; report row-level errors cleanly or commit valid rows.

### 4.7 Analytics & Dashboard
- Global overview: total expenses, total volume, active groups, friends count, overall "you are owed / net flows".
- Group analytics: category spending breakdown (computed via `HashMap`), top payer, expense count.

---

## 5. Non-Functional Requirements
- **Accuracy**: Monetary arithmetic must use integer cents (`long`) / `BigDecimal` rounding with exact remainder handling—never raw `double` arithmetic for splits.
- **Separation of Concerns**: Strict `backend/` and `frontend/` directories; clean layered backend (`model`, `strategy`, `algorithm`, `repository`, `service`, `controller`, `dto`, `exception`).
- **Validation & Error Handling**: Consistent JSON error responses (`400`, `404`, `409`) via `@RestControllerAdvice`.
- **Testability**: JUnit 5 unit tests for domain strategies, `GreedyDebtSimplifier`, File I/O, and Spring `MockMvc` API tests.

---

## 6. Out of Scope (v1)
- Multi-currency live FX conversion rates.
- OAuth / external email notifications.
- Relational database (intentionally using File I/O JSON persistence per project specification).
