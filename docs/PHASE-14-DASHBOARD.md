# Phase 14 — Dashboard & Analytics

Role-tailored operational overview with KPI cards and charts.

## Key decision: assembled per role, not filtered per role

Each role gets its own set of widgets rather than a filtered view of one large dashboard. A pharmacist has no use for consultation revenue and an accountant none for pending lab samples, so building per role means **no query runs whose result is then discarded** — a filtered design would compute a dozen aggregations and throw most away on every poll.

| Role | Sees |
|---|---|
| SUPER_ADMIN / HOSPITAL_ADMIN | Everything: appointments, patients, revenue, OPD, occupancy, lab backlog, low stock, 5 charts |
| ACCOUNTANT | Revenue today and month-to-date, pharmacy stock value, OPD volume, revenue trend, busiest doctors |
| DOCTOR | **Own** appointments today and month-to-date, lab backlog, inpatients, personal trend and status charts |
| RECEPTIONIST | Appointments, new patients, OPD, occupancy |
| NURSE | Occupancy by ward, lab backlog, OPD |
| PHARMACIST | Stock value, low-stock lines |
| LAB_TECHNICIAN | Lab backlog and lab orders by status |

A user holding several roles gets the highest-precedence one. The doctor dashboard is scoped by `doctorId` on **both** its figures — a test asserts the unscoped variant is never called, so a doctor cannot accidentally be shown hospital-wide numbers.

## Two spec items the data cannot support

The brief asks for **Available Beds** and **ICU Occupancy**, and for **Pharmacy Sales**. Neither can be computed honestly:

- There is **no bed or room master**. Occupancy is derivable from active admissions, but capacity is not recorded anywhere, so "available beds" and an occupancy *percentage* have no denominator.
- There is **no pharmacy sales table** — only a medicine master with a current quantity. Nothing records a dispensing event.

Rather than invent a plausible number, the dashboard reports **beds occupied** and **ICU beds occupied**, each carrying a `note` field that states capacity is not recorded. The caveat travels with the data to the UI instead of living only in documentation. Pharmacy is represented by stock value.

Both become straightforward once a bed master and a dispensing record exist.

## Key decision: Caffeine, not Redis

Dashboards run about a dozen aggregations each and are polled continuously by every open tab, so they are the one place caching clearly pays. The stack lists Redis; this uses Caffeine with a **60-second write TTL**.

An in-process cache adds no infrastructure to run or fail, and these values are cheap to recompute per instance. The trade-off is real and worth stating: each instance holds its own copy, so two instances can briefly differ by up to the TTL. When dashboards must be consistent across instances, swap the `CacheManager` bean for `RedisCacheManager` — nothing outside `CacheConfig` refers to Caffeine.

Because figures may lag, every response carries `generatedAt`.

**The cache key includes the role.** A key of `(hospitalId, doctorId)` alone would serve an administrator's cached figures to a pharmacist — a data-leak bug, not just a display one.

## A bug only a real database could catch

The trend charts group by calendar day. The first implementation used `CAST(createdAt AS date)` and `CAST(COUNT(a) AS BigDecimal)`; both failed at runtime with `SemanticException: Missing constructor` — `date` does not yield `LocalDate`, and `COUNT` yields `Long`.

Mocked service tests could never have caught this: they never execute the query. It was found by `DashboardQueryRepositoryTest`, which runs every aggregation against a real engine. Fixed by casting to `LocalDate` and giving `DailyValueRow` a `Long`-accepting constructor, keeping dialect-varying casts out of the query.

## Charts

Trends **zero-fill missing days**. The database returns no row for a day with no activity, and plotting that directly would draw a line that silently skips quiet days and overstates the trend. Each trend emits exactly one point per day for 14 days.

| Chart | Type |
|---|---|
| Revenue (last 14 days) | line |
| Appointments (last 14 days) | line |
| Appointments by status | pie |
| Occupied beds by ward | bar |
| Busiest doctors (top 5) | bar |
| Lab orders by status | pie |

## API

`GET /api/v1/dashboard?hospitalId=&doctorId=` — returns KPIs and charts for the caller's role. Every clinical and administrative role may call it; the response contents differ by role.

Widgets carry stable `key` fields so the frontend can place them without matching on display text.
