# Ledger Domain Model

This document defines the core accounting rules, ubiquitous language, and conceptual data relationships of the ledger service.

Related architecture decision records:

- [ADR-001: Money Representation](adr/0001-money-representation.md)
- [ADR-002: Account Balance Strategy](adr/0002-balance-strategy.md)

## Core Invariants

1. **Double-entry zero-sum rule:** Every transaction consists of at least two ledger entries in the same currency whose signed amounts sum to `0`.
2. **Signed minor-unit amounts:** Monetary amounts are stored as signed 64-bit integers in minor units (`long` / `BIGINT`). Negative amounts (`< 0`) represent outflows from an account; positive amounts (`> 0`) represent inflows to an account.
3. **Closed, single-currency accounts:** Only `TRY`, `USD`, and `EUR` are supported. Each account is bound to a single currency for its entire lifetime; no currency conversion occurs inside the ledger.
4. **Append-only ledger:** Posted transactions and ledger entries are immutable and never updated or deleted. Errors are corrected exclusively by posting a reversal transaction.
5. **Materialized and reconciled balance:** Each account stores its current balance on the account row, updated in the same database transaction as its ledger entries. A reconciliation job verifies that every account's stored balance matches the sum of its ledger entries.

## Glossary

| Term | Definition |
|---|---|
| **Account** | A single-currency container identified by a unique ID and classified by `AccountType` (`CUSTOMER` or `SYSTEM`). Holds a materialized current `balance` in minor units and can only receive ledger entries denominated in its own currency. |
| **Transaction** | An atomic, immutable business event representing a money movement (such as a transfer, deposit, withdrawal, or reversal). A transaction groups at least two ledger entries in the same currency whose signed amounts sum to zero. |
| **Ledger Entry** | A single immutable, signed posting against one account as part of a transaction. Negative amounts indicate funds leaving the account; positive amounts indicate funds entering the account. |
| **System Account** | An internal platform-owned account (`AccountType.SYSTEM`)—for example, funding/settlement, clearing, or fee accounts—used as the counterparty when money enters or leaves the ledger or when platform fees are collected, preserving the zero-sum double-entry invariant. |
| **Reversal** | A new transaction that offsets an earlier posted transaction by recording equal-and-opposite ledger entries (negating each original entry's signed amount) and referencing the original transaction. Reversals preserve a complete audit trail without mutating or deleting past entries. |
| **Balance** | The net monetary amount currently held in an account, expressed in signed minor units. Stored directly on the account row, updated atomically in the same database transaction as the ledger entries, and periodically checked by a reconciliation job against `SUM(ledger_entry.amount)`. |

## Conceptual Entity-Relationship Diagram

> **Note:** This diagram captures the conceptual domain relationships between accounts, transactions, and ledger entries. Physical database tables, constraints, indexes, and Flyway migrations are introduced in later tasks.

```mermaid
erDiagram
    ACCOUNT {
        id id PK
        account_type type "CUSTOMER or SYSTEM"
        currency currency "TRY, USD, or EUR (immutable)"
        bigint balance "Materialized balance in signed minor units"
    }

    TRANSACTION {
        id id PK
        id reverses_transaction_id FK "Nullable; references original transaction for reversals"
        timestamp created_at
    }

    LEDGER_ENTRY {
        id id PK
        id transaction_id FK
        id account_id FK
        bigint amount "Signed minor units (negative outflow, positive inflow)"
        currency currency "Must match account currency"
        timestamp created_at
    }

    ACCOUNT ||--o{ LEDGER_ENTRY : "records"
    TRANSACTION ||--|{ LEDGER_ENTRY : "contains (>= 2, sum = 0)"
    TRANSACTION |o--o| TRANSACTION : "reversed by"
```
