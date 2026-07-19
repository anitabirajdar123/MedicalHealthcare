# Phase 11 — Inventory Module

Procurement and stock control for medical equipment and consumables.

## Architecture

The module follows the established layered flow: `controller → service → service/impl → repository → entity`, with MapStruct mappers converting entities to DTOs so no entity is ever exposed over HTTP.

### Key decision: stock is derived, not stored

`InventoryItem` deliberately has **no quantity column**. Every receipt, issue, transfer, damage and correction is an immutable row in `stock_ledger_entries`, and the on-hand balance is `SUM(quantity_delta)` for an item/warehouse pair.

| | Mutable quantity column | Append-only ledger (chosen) |
|---|---|---|
| Audit trail | Lost on every update | Every change attributable to a user |
| Concurrency | Last write wins, silent loss | Rows only ever inserted |
| Regulatory fit | Weak | Full movement history for inspection |
| Read cost | Single column read | Aggregation, mitigated by index |

The aggregation cost is contained by `idx_stock_ledger_item_warehouse`, which leads with the exact pair every balance query filters on.

### Key decision: pessimistic lock on the item

Checking the balance and appending a row is a read-modify-write. Two concurrent issues could each observe sufficient stock and both succeed, driving the balance negative. `InventoryItemRepository.findByIdForUpdate` takes a `PESSIMISTIC_WRITE` lock, serialising movements **per item** — contention stays scoped to one article rather than the whole ledger.

### Key decision: one writer for the ledger

`StockService` is the only component that appends ledger rows. `PurchaseOrderService` books received goods by calling it rather than inserting directly, so the negative-stock, batch-tracking and expiry rules live in exactly one place.

## Data model

```mermaid
erDiagram
    HOSPITALS ||--o{ SUPPLIERS : has
    HOSPITALS ||--o{ WAREHOUSES : has
    HOSPITALS ||--o{ INVENTORY_ITEMS : has
    SUPPLIERS ||--o{ INVENTORY_ITEMS : "preferred supplier"
    SUPPLIERS ||--o{ PURCHASE_ORDERS : receives
    WAREHOUSES ||--o{ PURCHASE_ORDERS : "delivered to"
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_LINES : contains
    INVENTORY_ITEMS ||--o{ PURCHASE_ORDER_LINES : "ordered as"
    INVENTORY_ITEMS ||--o{ STOCK_LEDGER_ENTRIES : "moves via"
    WAREHOUSES ||--o{ STOCK_LEDGER_ENTRIES : "holds"
    INVENTORY_ITEMS ||--o{ STOCK_TRANSFERS : "transferred as"
```

Migration `V11__inventory_module.sql` creates seven tables with UUID primary keys, foreign keys to `hospitals`, and CHECK constraints enforcing non-negative quantities, receipt quantities within the ordered amount, distinct transfer warehouses, and a non-zero ledger delta.

## Purchase order lifecycle

```
DRAFT ──▶ SUBMITTED ──▶ APPROVED ──▶ PARTIALLY_RECEIVED ──▶ RECEIVED
  │           │            │                 │
  └───────────┴────────────┘                 │
              ▼                              │
          CANCELLED ◀────────────────────────┘ (not permitted once goods are received)
```

`PARTIALLY_RECEIVED` and `RECEIVED` are reachable **only** by receiving goods, never through the status endpoint. Transitions are enforced by an `EnumMap` of permitted targets, so an unlisted transition is rejected rather than silently applied.

## API

All endpoints sit under `/api/v1/inventory`, return the shared `ApiResponse<T>` envelope, and support pagination, sorting and filtering via `Pageable`.

| Method | Path | Roles |
|---|---|---|
| POST/PUT/DELETE | `/suppliers`, `/warehouses` | SUPER_ADMIN, HOSPITAL_ADMIN |
| POST/PUT | `/items` | SUPER_ADMIN, HOSPITAL_ADMIN, PHARMACIST |
| GET | `/suppliers`, `/warehouses`, `/items` | admin, clinical and finance roles |
| POST | `/stock/movements` | SUPER_ADMIN, HOSPITAL_ADMIN, PHARMACIST, NURSE |
| POST | `/stock/transfers` | SUPER_ADMIN, HOSPITAL_ADMIN, PHARMACIST |
| GET | `/stock/balance`, `/stock/balances`, `/stock/low-stock`, `/stock/movements` | read-access roles |
| POST | `/purchase-orders` | SUPER_ADMIN, HOSPITAL_ADMIN, PHARMACIST |
| PATCH | `/purchase-orders/{id}/status` | SUPER_ADMIN, HOSPITAL_ADMIN |
| POST | `/purchase-orders/{id}/receipts` | SUPER_ADMIN, HOSPITAL_ADMIN, PHARMACIST |

`DELETE` is a **soft delete** (`active = false`) throughout — hard deletion would orphan ledger history and purchase orders.

### Movement quantity convention

`quantity` is absolute for directional movement types (`RECEIPT`, `ISSUE`, `TRANSFER_IN/OUT`, `RETURN_TO_SUPPLIER`, `DAMAGE`). For `ADJUSTMENT` it is **signed**, because a physical stock count can correct in either direction. Zero is always rejected.

## Validation rules

- Outbound movements are refused when they would take the balance below zero.
- Batch-tracked items require a batch number and expiry date on inbound movements.
- Stock already past its expiry date cannot be received.
- Supplier, warehouse and item must all belong to the order's hospital.
- Received quantity may not exceed a line's outstanding quantity.
- Supplier, warehouse and item codes are unique per hospital, case-insensitively.
- Inactive items and warehouses cannot take movements.

## Related change

`GlobalExceptionHandler` gained an `AccessDeniedException` handler returning **403**. This phase introduces the first `@PreAuthorize` annotations in the codebase; method-security denials are thrown after the security filter chain, so the existing catch-all `Exception` handler would otherwise have reported every authorisation failure as a 500.
