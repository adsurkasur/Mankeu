---
status: implemented-schema-11
last_verified: 2026-10-22
audience: human-and-ai
sensitivity: internal
evidence_basis:
  - owner-confirmed multi-business and multi-project direction
  - ../arina-agri/AUDIT_REVISI_MANAJEMEN_KEUANGAN.md
  - app/schemas/com.mankeu.data.AppDatabase/11.json
  - logs/DECISION_LOG.md (DEC-011 to DEC-019)
---

# Domain Model

## Design objective

Give non-accountants a fast `Uang Masuk` and `Uang Keluar` experience while keeping an exact, balanced, and auditable financial model underneath. The domain must work without agriculture-specific fields; agriculture is an optional template.

## Aggregate hierarchy

```text
Local Profile
└── Business (one or many)
    ├── Category (role: REVENUE, EXPENSE, CAPITAL_IN, DRAWING, ASSET)
    ├── Stock item shared by every unit
    └── Unit / project (zero or many)
        ├── Projection book  -> plan lines (budget_items)
        ├── Realization book -> cash events -> journal -> postings
        ├── Products -> cost components (recipe)
        └── Stock items held by this unit
```

- A **Business** is the accounting and reporting boundary selected by the user.
- A **Unit** (`ProjectEntity`, shown as "Unit Usaha") is an operational boundary: branch, field, season, machinery-service job, or another unit of work, with an optional plan period.
- A **Book** is either `PROJECTION` or `REALIZATION`. Realization holds recorded cash events; Projection holds the business plan (plan lines), and the unit's products feed both the plan and realization break-even.

### How this maps onto the web prototype (owner question, 2026-08-28)

The web app has **one** level, not two. `arina-agri` stores a `FinanceProject` — name, commodity,
land area and unit, season label, start and end dates, status — and every dataset, RAB and report
hangs directly off it. There is no business entity above it.

So: web **Proyek** ≈ Android **Unit Usaha** (`ProjectEntity`). Android's **Usaha**
(`BusinessEntity`) is an extra level the web does not have, added under D-005 because one owner can
run several separate books — a rice farm and a machinery-rental service should not share a profit
and loss statement. A single-farm user can create one Usaha and forget it exists; the level is
there for the user who needs it, not as a step everyone must climb.

Note that `isGeneral` on `ProjectEntity` no longer marks an auto-created `Umum` workspace — nothing
is created on the user's behalf since D-015.

## Core entities

| Entity | Essential fields | Invariants |
| --- | --- | --- |
| `Business` | id, name, base currency, status, created/updated time | Name is user-visible; archived businesses remain recoverable. |
| `Project` | id, business id, name, optional type/template, start/end period, status | Belongs to one business; template fields are optional. |
| `Book` | id, project id, mode, timestamps | Unique project + mode pair; exactly one projection and one realization book. |
| `Account` | compile-time account role | `LedgerAccount`: CASH, REVENUE, OPERATING_EXPENSE, OWNER_EQUITY, OWNER_DRAWING, EQUIPMENT_ASSET; user labels live in categories. |
| `Category` | id, business id, name, role, optional cost nature, counted in HPP | The role decides the cash type of a record (DEC-011 K-2); cost nature FIXED/VARIABLE feeds break-even. An expense category marked "Biaya produksi (sudah dihitung di HPP)" (F2-8; by default only Bahan Baku & Stok) is production spend: HPP of what is sold stands for it in profit. |
| `BudgetItem` (plan line) | Projection book id, category, amount, recurrence MONTHLY/ONCE, month, cost nature, useful life | Fixed costs, one-off costs and income, assets, planned capital (DEC-014). |
| `Product` | unit id, name, base unit, batch yield, target per month (in the main sale unit), first selling month | HPP of a sale unit = batch cost x content / batch yield, rounded half up once (DEC-028). |
| `ProductUnit` (sale unit) | product id, name, content (base units), price, order | The first is the main unit used by the plan and the sale form (DEC-028 §8). |
| `ProductRecipeLine` | product id, name, material (stock item) + quantity per batch, or a free amount per batch | A material line is priced at the material's price; an unpriced or removed material makes the HPP incomplete, never cheaper. |
| `ProductMovement` | product id, PRODUCTION (with batches) or ADJUSTMENT (a count), quantity in base units, date | Stock = these plus sales in date order; may go negative (spec #9). |
| `StockItem` / `StockMovement` | business, optional unit, levels; IN/OUT/ADJUSTMENT with quantity | Stock out never exceeds stock on hand; movement and level change in one transaction. |
| `FinancialEvent` | business/unit/book, type (CASH_INCOME, CASH_EXPENSE, OWNER_CAPITAL, OWNER_DRAWING, ASSET_PURCHASE_CASH), date, amount, description, category, optional reference/quantity/budget/product/import links | User-facing record; must produce a balanced journal. Corrected in place or deleted (DEC-019). |
| `Sale` / `SaleLine` | unit, optional customer, date, discount, named rows, payment links; a row may reference a product or have a null product id | Product rows snapshot their name, quantity, price and HPP, except that the HPP of traded goods is recalculated from their purchases, sales and stock counts whenever one of those changes (DEC-058); a free row snapshots its name/quantity/price, has HPP Rp0 known, and never changes product stock. The current Excel contract omits free rows and the app warns after export until PK-4.1 adds them. |
| `JournalEntry` | source event id (unique), date, description | Total postings must balance before writing. |
| `Posting` | journal id, account id, side, amount | Integer rupiah; debit total equals credit total. |
| `ImportBatch` | source hash, importer version, state COMMITTED/REVERSED (shown as dibatalkan), counts, applied plan period | Commit is atomic; undo is batch-addressable. |
| `ProvenanceRecord` | target record/field, source locator, rationale | Kept for history; the template importer writes none (DEC-012). |
| `ImportNotice` | severity, title, explanation, batch (null for SYSTEM notices) | Every import and every data cleanup leaves one. |

## Product, recipe and stock rules (DEC-028)

Derived values are never stored; the screens and the exporter read them from these rules (`ProductCosting`, `ProductStock`, `materialPrice`).

- **Product** has one base unit (the smallest thing stocked and costed, e.g. bungkus) and a batch yield in base units. **Sale units** (bungkus, dus of 40) each have a content in base units and a price; the first is the main unit.
- **Recipe line** is per batch: material quantity (priced at the material's current price) or a free amount (gas, wages). Batch cost is the sum of exact decimal line costs, rounded only for the displayed batch total; sale-unit cost uses the unrounded sum (DEC-038). HPP of a sale unit = batch cost x content / (batch yield minus batch loss) (base unit: content 1). PK-1.1 unitCost selects recipe, then provided last purchase for TRADED, then manual cost, otherwise unknown; an incomplete recipe remains unknown (DEC-036). **Rounding:** exactly one division per sale unit, half up to whole rupiah, with no rounded intermediate (Rp2.400.000 x 1 / 400 = Rp6.000; Rp2.400.000 x 40 / 400 = Rp240.000). Profit per unit = price - HPP. A line without a price or with a removed material makes the HPP incomplete (shown as such), never cheaper.
- **Material price is derived:** the unit price of the latest expense (date, then time recorded) linked to the material; else the price entered when the material was created. Deleting a purchase restores the previous price.
- **Material stock is derived (U-2, DEC-030 §3, superseding DEC-028 §3):** opening stock, then in date-then-time order: linked Realisasi purchases (+ quantity, in the material's unit), manual Tambah (+) and Pakai (−), production use (− recipe quantity x batches, stored per recipe line as `stock_movements` CONSUME rows that reference the production and are deleted with it), and Hitung ulang as a set point. It may be negative (recorded after the fact); the screen says "catat belanja atau hitung ulang stok". "Menipis" = a minimum above zero is set and the derived stock is at or below it.
- **Product movement** is PRODUCTION (batches x yield) or ADJUSTMENT (a stock count). **Product stock is derived:** movements and sales (quantity x sale-unit content) in date order, so editing or deleting a sale needs no mirrored write. Stock may be negative (sales from before the update, or no production recorded); the screen says so.
- The per-sale HPP snapshot is not stored in Fase 1 (moved to Fase 2); changing a material price therefore changes today's HPP, never a past sale's recorded cash.

## Implemented persistence (schema 13)

Room schema 13 implements businesses, units, books, categories, plan lines, cash events, journals, postings, products with sale units, recipe lines and movements, stock items and movements, import batches/notices/provenance, and the sync outbox. Repository transaction boundaries enforce:

- scope consistency across business, unit, book, and category;
- exact positive rupiah values;
- one projection and one realization book per unit;
- balanced posting insertion in the same database transaction as the source event;
- correction by editing in place (same id, rebuilt journal) or deleting (DEC-019);
- stock movement and stock level written together;
- report derivation from joined postings and cash-flow roles.

The schema history is in `docs/DATABASE_MIGRATIONS.md`.

### Correction rules (edit and delete, DEC-019)

Every rule lives in `FinanceRepository`, inside the same transaction as the write, and is covered by `LedgerIntegrityTest` (instrumented). "Balik Transaksi" (an inverse journal kept beside the original) was removed in schema 11: owners fix a record by editing it.

| Action | Allowed when | Effect |
| --- | --- | --- |
| Record an event | amount > 0; scope, book and category agree | Event + balanced journal |
| Edit an event (Ubah) | the same checks as recording | Same id, import batch and creation time; journal and postings rebuilt from the corrected values |
| Delete an event (Hapus) | always | Event, journal and postings removed by cascade |
| Erase all data (Hapus semua data) | the owner typed HAPUS | Every data table emptied in one transaction with change capture off; sync outbox and state cleared, new device id (DEC-020) |
| Undo an import batch | the batch is `COMMITTED` | Its events deleted (edited ones included), plan lines archived, products and stock it added removed, the plan period it set cleared if unchanged; the batch row stays, marked undone, and the same file may be imported again (D-076) |

## Money and quantity

- Stored money uses signed 64-bit integer rupiah (`Long` in Kotlin). Never store rupiah in `Float` or `Double`.
- Percentages, production quantities, and physical units use decimal types with an explicit scale and rounding policy.
- A rounding remainder is visible and attributable; it is never silently discarded to force reconciliation.
- Currency conversion is out of scope for the first implementation. Each business has one base currency, initially IDR.

## User entry and hidden balancing

The user normally chooses a familiar event, not debit and credit. The domain translates that event into balanced postings.

| User event | Simplified internal meaning |
| --- | --- |
| Cash sale / income received | Cash increases; revenue increases. |
| Expense paid | Expense increases; cash decreases. |
| Owner capital deposited | Cash increases; owner equity increases. |
| Owner drawing (prive) | Owner drawing increases; cash decreases. |
| Asset bought with cash | Equipment asset increases; cash decreases. |

The form shows only Uang Masuk and Uang Keluar; the chosen category's role picks the row (`CategoryRole.cashTypeFor`). There is no credit, loan, or interest event (DEC-011).

These mappings live in `LedgerPolicy.journalFor` and are covered by `LedgerPolicyTest`. A contributor may not “fix” a report by adding an unrelated synthetic transaction outside this event model.

## Projection, realization, and comparison

- Projection is the business plan: plan period, products with recipes and a first selling month, plan lines, planned capital. `PlanCalculator` derives the monthly averages, break-even (mix and per product), R/C, B/C, and capital need (deepest cumulative deficit before capital), and a cash schedule over the real months (DEC-014, DEC-016, DEC-017).
- Realization is the recorded cash. `ActualBepCalculator` compares this month's revenue with its break-even.
- `MonthlySummary` (U2, DEC-030 §2) is the one summary of a Realisasi month: sales, other income, HPP, other costs, profit (all from `ProfitCalculator.month`), operating money in and out, total actual cash in/out across operating/investing/financing roles (DEC-033), and cash, receivable and payable at month end. Catatan reconciles complete daily totals to totalCashInRupiah/totalCashOutRupiah; operating moneyInRupiah/moneyOutRupiah keep their existing meaning. Beranda, Laporan, the BEP card, Komparasi and the PDF/xlsx show it and compute nothing of their own.
- Comparison ("Uang masuk/keluar vs rencana") reads both and compares averages per month on a cash basis (Realisasi: the money in/out of every `MonthlySummary`). It is never called profit and does not own editable financial facts.

## Financing semantics

- Owner capital (Setoran Modal) and owner drawing (Ambil Pribadi) are financing cash flow, never operating revenue or expense.
- An asset purchase is investing cash flow; it enters break-even as straight-line depreciation over its useful life.
- There is no borrowing or interest in the model (DEC-011). An owner who records a loan as plain money in under a custom category is left alone.

## Derived reports

Reports are deterministic projections of canonical records:

- profit/loss of the Realisasi book is profit when sold (DEC-029 §4, F2-8): sale notes after discount plus income without a note, minus HPP of what was sold, every expense (cash or on credit, at purchase date) whose category is not counted in HPP, and depreciation; spend in HPP categories is shown as production spend with its difference from HPP; payments of notes and debts are neither income nor cost. Proyeksi profit derives from the plan or from revenue and expense postings;
- cash flow derives from cash-account postings grouped by period;
- cash flow separates operating, investing, and financing movements;
- break-even, R/C, B/C, and capital need are shown only when the plan has the products, targets, and costs they need.

Every displayed total must allow drill-down to contributing records. A mismatch is a first-class reconciliation result, not a formatting issue.

## Agriculture as an optional template

An agriculture template may supply crop, land area, season, production unit, common cost categories, and workbook aliases. A service business may instead supply equipment, service unit, and job metadata. Neither template changes the universal core entities or makes its fields mandatory elsewhere.
