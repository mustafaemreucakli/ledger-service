# 0002. Account Balance Strategy

- **Status:** Accepted
- **Date:** 2026-12-01

## Context

In a double-entry ledger, an account's balance is the cumulative sum of all signed ledger entries posted to that account. Ledger entries are append-only and grow continuously over the lifetime of the system, whereas balance reads happen frequently—both for user balance queries and for synchronous validation during money movement (such as verifying sufficient funds before debiting a customer account).

There are two primary ways to serve balances: compute them on every read from the ledger entries table, or materialize the current balance on the account row. Changing this strategy later affects database schema, transaction boundaries, locking, query performance, and operational monitoring across nearly every module.

## Decision

We will store the current balance directly on the account row (in signed minor units, per [ADR-001](0001-money-representation.md)) and update it atomically within the **same database transaction** that inserts the corresponding ledger entries.

Specifically:

- The append-only ledger entries remain the immutable audit log and authoritative record of all balance changes.
- Every posted transaction inserts its zero-sum ledger entries and updates the affected accounts' materialized balances inside a single ACID database transaction.
- A periodic **reconciliation job** compares each account's stored balance against the sum of its ledger entries (`SUM(amount)`) and flags any discrepancy for investigation.

## Alternatives considered

- **Compute balance on every read (`SELECT SUM(amount) FROM ledger_entries WHERE account_id = ?`):** Eliminates the possibility of drift between entries and balance, but query cost grows linearly with the number of entries per account, degrades rapidly on high-traffic accounts (especially system accounts), and does not provide a single account row to lock cleanly during concurrent transfers.
- **Periodic balance snapshots plus delta summation:** Bounds the number of entries scanned per read, but introduces snapshot creation, retention, and boundary-coordination complexity while still requiring multi-row aggregation on every read and offering no simpler concurrency model for writes.
- **Asynchronously updated balance projection (eventual consistency):** Decouples write throughput from balance updates (for example, via an event stream), but introduces read-your-writes lag and makes synchronous sufficient-funds checks vulnerable to overdrafts or double-spending.

## Consequences

- **Easier:**
  - `O(1)` balance reads by account primary key regardless of transaction history length.
  - Straightforward row-level locking on the account row during concurrent transfers, enabling atomic sufficient-funds checks and preventing race conditions.
- **Harder / Trade-offs:**
  - Dual writes inside the transaction (inserting ledger entries and updating account balances) introduce a theoretical risk of drift if a bug or direct database modification bypasses the domain write path. This risk is mitigated by the mandatory reconciliation job.
  - High-volume accounts—most notably `SYSTEM` accounts participating in many concurrent transactions—can become write-contention hotspots under row-level locking. If throughput demands it later, techniques such as sharded system sub-accounts or deferred settlement can be evaluated in a follow-up ADR.
  - Future transfer implementations must acquire locks on involved accounts in a deterministic order (for example, ordered by account ID) to avoid deadlocks when two concurrent transfers touch the same pair of accounts in opposite directions.
