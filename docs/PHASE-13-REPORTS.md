# Phase 13 — Reporting Module

Operational and financial reports with PDF and Excel export.

## Key decision: one table shape, not a DTO per report

Every report produces the same `ReportTable`: columns, rows, summary figures and a period. Reports differ in *what* they contain, not in *how* they are structured.

The alternative — a bespoke response type per report, each with its own PDF and Excel rendering — would mean N × 3 pieces of formatting code, and every new report would require touching both exporters. With a shared shape:

- a report is written **once**, as a query plus column definitions;
- `ExcelReportExporter` and `PdfReportExporter` work for **every** report, present and future;
- adding a format means adding one `ReportExporter`, changing no reports;
- the frontend can render any report with a single generic table component.

Row values stay **typed** (`Number`, `String`, temporal) rather than pre-formatted strings, so JSON consumers receive real numbers, Excel cells stay sortable and summable, and each exporter applies its own formatting.

## Available reports

| Report | Period-based | Source |
|---|---|---|
| REVENUE | yes | Billings grouped by status |
| PATIENT | yes | Registrations grouped by gender |
| DOCTOR | yes | Appointments per doctor + indicative consultation revenue |
| APPOINTMENT | yes | Appointments grouped by status |
| LABORATORY | yes | Lab orders by test and status |
| PHARMACY | **snapshot** | Medicine master holdings and value |
| INVENTORY | **snapshot** | Stock ledger valuation with low-stock flags |

Pharmacy and inventory are snapshots, not period reports. The medicine master carries a current quantity with no movement history, so a historical valuation cannot honestly be derived from it. (The Phase 11 inventory ledger *could* support one; it is not exposed yet.)

**No audit report.** The specification lists one, but no audit log table exists. A report over data that is not being recorded would show a convincing, empty, and misleading page. It becomes available once audit logging is built.

## Two changes this phase required

**`Billing.createdAt` is now mapped.** The `billings.created_at` column has existed since V10 but was never mapped on the entity, so revenue could not be reported over any period. The column already exists — **no migration was needed**.

**Revenue reaches the hospital through the patient.** `Billing` stores a raw `patientId` rather than an association and has no hospital of its own, so hospital scoping uses an explicit `JOIN Patient p ON p.id = b.patientId`. Worth knowing if billing is ever refactored to a proper relation.

## A bug the tests caught

`List.of()` **rejects null elements**. Report rows legitimately contain nulls — an unpriced medicine, a doctor with no recorded specialization — so the first such row would have thrown `NullPointerException` at runtime. Rows are now built through a null-tolerant `row(...)` helper that renders nulls as blanks.

## Safeguards

- Reporting periods are capped at 366 days, so an unbounded range cannot scan the whole table.
- An end date before the start date is rejected.
- The period defaults to the current month to date when omitted.
- The upper bound is exclusive (`to + 1 day`), so records created late on the end date are included.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/reports/{type}` | Report as JSON data |
| GET | `/api/v1/reports/{type}/export?format=PDF\|EXCEL` | Download the rendered document |

Both require `SUPER_ADMIN`, `HOSPITAL_ADMIN` or `ACCOUNTANT`. Query parameters: `hospitalId`, `from`, `to` (ISO dates).

Requesting `format=JSON` on the export endpoint is rejected rather than silently redirected — the data endpoint already serves that.

## Libraries

**Apache POI** for `.xlsx`, and **OpenPDF** for PDF. OpenPDF is a fork of iText 4 under LGPL/MPL; iText 5 and later are AGPL, which would oblige a hospital deploying this to publish their source or buy a commercial licence.
